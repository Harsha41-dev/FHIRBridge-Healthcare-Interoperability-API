package com.fhirbridge.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.AppointmentStatus;
import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.EncounterStatus;
import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.PatientAccess;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.entity.Role;
import com.fhirbridge.entity.User;
import com.fhirbridge.repository.AppointmentRepository;
import com.fhirbridge.repository.AuditLogRepository;
import com.fhirbridge.repository.ConditionRepository;
import com.fhirbridge.repository.EncounterRepository;
import com.fhirbridge.repository.IdempotencyKeyRepository;
import com.fhirbridge.repository.MedicationRequestRepository;
import com.fhirbridge.repository.ObservationRepository;
import com.fhirbridge.repository.PatientAccessRepository;
import com.fhirbridge.repository.PatientRepository;
import com.fhirbridge.repository.PractitionerRepository;
import com.fhirbridge.repository.UserRepository;
import com.fhirbridge.security.CustomUserDetails;
import com.fhirbridge.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EncounterControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private PractitionerRepository practitionerRepository;

    @Autowired
    private PatientAccessRepository patientAccessRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private EncounterRepository encounterRepository;

    @Autowired
    private ObservationRepository observationRepository;

    @Autowired
    private ConditionRepository conditionRepository;

    @Autowired
    private MedicationRequestRepository medicationRequestRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private IdempotencyKeyRepository idempotencyKeyRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void cleanDatabase() {
        auditLogRepository.deleteAll();
        idempotencyKeyRepository.deleteAll();
        medicationRequestRepository.deleteAll();
        conditionRepository.deleteAll();
        observationRepository.deleteAll();
        encounterRepository.deleteAll();
        appointmentRepository.deleteAll();
        patientAccessRepository.deleteAll();
        patientRepository.deleteAll();
        practitionerRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void clinicianCreatesEncounterForOwnBookedAppointment() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED);
        patientAccessRepository.save(new PatientAccess(clinician, patient));

        String responseBody = mockMvc.perform(post("/fhir/Encounter")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(encounterJson("ENC10025", appointment.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resourceType").value("Encounter"))
                .andExpect(jsonPath("$.identifier[0].value").value("ENC10025"))
                .andExpect(jsonPath("$.status").value("in-progress"))
                .andExpect(jsonPath("$.class.display").value("OUTPATIENT"))
                .andExpect(jsonPath("$.subject.reference").value("Patient/" + patient.getId()))
                .andExpect(jsonPath("$.participant[0].individual.reference").value("Practitioner/" + practitioner.getId()))
                .andExpect(jsonPath("$.appointment[0].reference").value("Appointment/" + appointment.getId()))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode response = objectMapper.readTree(responseBody);
        assertThat(response.get("id").isTextual()).isTrue();
        assertThat(response.get("period").get("start").isTextual()).isTrue();
        assertThat(response.get("period").has("end")).isTrue();

        EncounterEntity savedEncounter = encounterRepository.findByAppointmentId(appointment.getId()).orElseThrow();
        assertThat(savedEncounter.getPatient().getId()).isEqualTo(patient.getId());
        assertThat(savedEncounter.getPractitioner().getId()).isEqualTo(practitioner.getId());
        assertThat(savedEncounter.getStatus()).isEqualTo(EncounterStatus.IN_PROGRESS);
        assertThat(savedEncounter.getStartTime()).isNotNull();
    }

    @Test
    void wrongClinicianCannotCreateEncounter() throws Exception {
        User owningClinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        User wrongClinician = saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(owningClinician, "PR1005");
        savePractitioner(wrongClinician, "PR2005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED);
        patientAccessRepository.save(new PatientAccess(wrongClinician, patient));

        mockMvc.perform(post("/fhir/Encounter")
                        .header("Authorization", bearerToken(wrongClinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(encounterJson("ENC10025", appointment.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void clinicianWithoutPatientAccessCannotCreateEncounter() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED);

        mockMvc.perform(post("/fhir/Encounter")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(encounterJson("ENC10025", appointment.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void adminCannotCreateEncounter() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED);

        mockMvc.perform(post("/fhir/Encounter")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(encounterJson("ENC10025", appointment.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void integrationClientCannotCreateEncounter() throws Exception {
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED);
        patientAccessRepository.save(new PatientAccess(integrationClient, patient));

        mockMvc.perform(post("/fhir/Encounter")
                        .header("Authorization", bearerToken(integrationClient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(encounterJson("ENC10025", appointment.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void nonBookedAppointmentIsRejected() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.CANCELLED);
        patientAccessRepository.save(new PatientAccess(clinician, patient));

        mockMvc.perform(post("/fhir/Encounter")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(encounterJson("ENC10025", appointment.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Encounter can only be created from a BOOKED appointment"));
    }

    @Test
    void proposedAppointmentIsRejected() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.PROPOSED);
        patientAccessRepository.save(new PatientAccess(clinician, patient));

        mockMvc.perform(post("/fhir/Encounter")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(encounterJson("ENC10025", appointment.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void fulfilledAppointmentIsRejected() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.FULFILLED);
        patientAccessRepository.save(new PatientAccess(clinician, patient));

        mockMvc.perform(post("/fhir/Encounter")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(encounterJson("ENC10025", appointment.getId())))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingAppointmentReturns404() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        savePractitioner(clinician, "PR1005");

        mockMvc.perform(post("/fhir/Encounter")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(encounterJson("ENC10025", 999L)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Appointment not found"));
    }

    @Test
    void duplicateEncounterForAppointmentReturns409() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED);
        patientAccessRepository.save(new PatientAccess(clinician, patient));
        saveEncounter("ENC10025", patient, practitioner, appointment, EncounterStatus.IN_PROGRESS);

        mockMvc.perform(post("/fhir/Encounter")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(encounterJson("ENC20025", appointment.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Encounter already exists for this appointment"));
    }

    @Test
    void duplicateEncounterIdentifierReturns409() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment1 = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED);
        AppointmentEntity appointment2 = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED, 2);
        patientAccessRepository.save(new PatientAccess(clinician, patient));
        saveEncounter("ENC10025", patient, practitioner, appointment1, EncounterStatus.IN_PROGRESS);

        mockMvc.perform(post("/fhir/Encounter")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(encounterJson("ENC10025", appointment2.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Encounter identifier already exists"));
    }

    @Test
    void clinicianGetsOwnEncounter() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED);
        patientAccessRepository.save(new PatientAccess(clinician, patient));
        EncounterEntity encounter = saveEncounter("ENC10025", patient, practitioner, appointment, EncounterStatus.IN_PROGRESS);

        mockMvc.perform(get("/fhir/Encounter/{id}", encounter.getId())
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(String.valueOf(encounter.getId())))
                .andExpect(jsonPath("$.subject.reference").value("Patient/" + patient.getId()));
    }

    @Test
    void unrelatedClinicianCannotGetEncounter() throws Exception {
        User owningClinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        User unrelatedClinician = saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(owningClinician, "PR1005");
        savePractitioner(unrelatedClinician, "PR2005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED);
        patientAccessRepository.save(new PatientAccess(unrelatedClinician, patient));
        EncounterEntity encounter = saveEncounter("ENC10025", patient, practitioner, appointment, EncounterStatus.IN_PROGRESS);

        mockMvc.perform(get("/fhir/Encounter/{id}", encounter.getId())
                        .header("Authorization", bearerToken(unrelatedClinician)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void integrationClientWithPatientAccessGetsEncounter() throws Exception {
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED);
        patientAccessRepository.save(new PatientAccess(integrationClient, patient));
        EncounterEntity encounter = saveEncounter("ENC10025", patient, practitioner, appointment, EncounterStatus.IN_PROGRESS);

        mockMvc.perform(get("/fhir/Encounter/{id}", encounter.getId())
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Encounter"));
    }

    @Test
    void integrationClientWithoutPatientAccessCannotGetEncounter() throws Exception {
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED);
        EncounterEntity encounter = saveEncounter("ENC10025", patient, practitioner, appointment, EncounterStatus.IN_PROGRESS);

        mockMvc.perform(get("/fhir/Encounter/{id}", encounter.getId())
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void patientEncounterListingRespectsClinicianOwnership() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        User otherClinician = saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        PractitionerEntity otherPractitioner = savePractitioner(otherClinician, "PR2005");
        patientAccessRepository.save(new PatientAccess(clinician, patient));
        saveEncounter("ENC10025", patient, practitioner, saveAppointment(patient, practitioner, AppointmentStatus.BOOKED), EncounterStatus.IN_PROGRESS);
        saveEncounter("ENC20025", patient, otherPractitioner, saveAppointment(patient, otherPractitioner, AppointmentStatus.BOOKED), EncounterStatus.IN_PROGRESS);

        mockMvc.perform(get("/fhir/Encounter")
                        .param("patient", String.valueOf(patient.getId()))
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.type").value("searchset"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.identifier[0].value").value("ENC10025"));
    }

    @Test
    void integrationClientPatientListingUsesPatientAccess() throws Exception {
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        patientAccessRepository.save(new PatientAccess(integrationClient, patient));
        saveEncounter("ENC10025", patient, practitioner, saveAppointment(patient, practitioner, AppointmentStatus.BOOKED), EncounterStatus.IN_PROGRESS);

        mockMvc.perform(get("/fhir/Encounter")
                        .param("patient", String.valueOf(patient.getId()))
                .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void finishInProgressEncounterMarksEncounterAndAppointmentCompleted() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED);
        patientAccessRepository.save(new PatientAccess(clinician, patient));
        EncounterEntity encounter = saveEncounter("ENC10025", patient, practitioner, appointment, EncounterStatus.IN_PROGRESS);

        mockMvc.perform(put("/fhir/Encounter/{id}/finish", encounter.getId())
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("finished"))
                .andExpect(jsonPath("$.period.end").exists());

        EncounterEntity finishedEncounter = encounterRepository.findById(encounter.getId()).orElseThrow();
        AppointmentEntity fulfilledAppointment = appointmentRepository.findById(appointment.getId()).orElseThrow();
        assertThat(finishedEncounter.getStatus()).isEqualTo(EncounterStatus.FINISHED);
        assertThat(finishedEncounter.getEndTime()).isNotNull();
        assertThat(fulfilledAppointment.getStatus()).isEqualTo(AppointmentStatus.FULFILLED);
    }

    @Test
    void wrongClinicianCannotFinishAndAppointmentRemainsBooked() throws Exception {
        User owningClinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        User wrongClinician = saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(owningClinician, "PR1005");
        savePractitioner(wrongClinician, "PR2005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.BOOKED);
        patientAccessRepository.save(new PatientAccess(wrongClinician, patient));
        EncounterEntity encounter = saveEncounter("ENC10025", patient, practitioner, appointment, EncounterStatus.IN_PROGRESS);

        mockMvc.perform(put("/fhir/Encounter/{id}/finish", encounter.getId())
                        .header("Authorization", bearerToken(wrongClinician)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));

        assertThat(appointmentRepository.findById(appointment.getId()).orElseThrow().getStatus())
                .isEqualTo(AppointmentStatus.BOOKED);
        EncounterEntity unchangedEncounter = encounterRepository.findById(encounter.getId()).orElseThrow();
        assertThat(unchangedEncounter.getStatus()).isEqualTo(EncounterStatus.IN_PROGRESS);
        assertThat(unchangedEncounter.getEndTime()).isNull();
    }

    @Test
    void finishingAlreadyFinishedEncounterIsRejected() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005");
        AppointmentEntity appointment = saveAppointment(patient, practitioner, AppointmentStatus.FULFILLED);
        patientAccessRepository.save(new PatientAccess(clinician, patient));
        EncounterEntity encounter = saveEncounter("ENC10025", patient, practitioner, appointment, EncounterStatus.FINISHED);

        mockMvc.perform(put("/fhir/Encounter/{id}/finish", encounter.getId())
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Only an IN_PROGRESS encounter can be finished"));
    }

    private User saveUser(String email, Role role) {
        User user = new User(
                email.trim().toLowerCase(Locale.ROOT),
                passwordEncoder.encode("StrongPass123"),
                role
        );
        return userRepository.save(user);
    }

    private PatientEntity savePatient(String identifier) {
        PatientEntity patient = new PatientEntity();
        patient.setIdentifier(identifier);
        patient.setFirstName("Aarav");
        patient.setLastName("Sharma");
        patient.setGender(Gender.MALE);
        patient.setBirthDate(LocalDate.of(2002, 5, 14));
        patient.setPhone("9000000000");
        patient.setEmail("aarav@example.com");
        patient.setAddress("Hyderabad");
        return patientRepository.save(patient);
    }

    private PractitionerEntity savePractitioner(User user, String identifier) {
        PractitionerEntity practitioner = new PractitionerEntity();
        practitioner.setUser(user);
        practitioner.setIdentifier(identifier);
        practitioner.setFirstName("Ananya");
        practitioner.setLastName("Rao");
        practitioner.setSpecialization("Dermatology");
        practitioner.setLicenseNumber("LIC-2026-" + identifier.substring(2));
        practitioner.setPhone("9000000001");
        practitioner.setEmail("ananya.rao@example.com");
        practitioner.setActive(true);
        return practitionerRepository.save(practitioner);
    }

    private AppointmentEntity saveAppointment(
            PatientEntity patient,
            PractitionerEntity practitioner,
            AppointmentStatus status
    ) {
        return saveAppointment(patient, practitioner, status, 1);
    }

    private AppointmentEntity saveAppointment(
            PatientEntity patient,
            PractitionerEntity practitioner,
            AppointmentStatus status,
            int dayOffset
    ) {
        AppointmentEntity appointment = new AppointmentEntity();
        appointment.setPatient(patient);
        appointment.setPractitioner(practitioner);
        appointment.setStartTime(LocalDateTime.now().plusDays(dayOffset).withHour(10).withMinute(0).withSecond(0).withNano(0));
        appointment.setEndTime(appointment.getStartTime().plusMinutes(30));
        appointment.setStatus(status);
        appointment.setReason("Dermatology consultation");
        return appointmentRepository.save(appointment);
    }

    private EncounterEntity saveEncounter(
            String identifier,
            PatientEntity patient,
            PractitionerEntity practitioner,
            AppointmentEntity appointment,
            EncounterStatus status
    ) {
        EncounterEntity encounter = new EncounterEntity();
        encounter.setIdentifier(identifier);
        encounter.setPatient(patient);
        encounter.setPractitioner(practitioner);
        encounter.setAppointment(appointment);
        encounter.setStatus(status);
        encounter.setStartTime(LocalDateTime.now().minusMinutes(10));
        encounter.setEncounterType("OUTPATIENT");
        if (status == EncounterStatus.FINISHED) {
            encounter.setEndTime(LocalDateTime.now());
        }
        return encounterRepository.save(encounter);
    }

    private String bearerToken(User user) {
        return "Bearer " + jwtService.generateToken(new CustomUserDetails(user));
    }

    private String encounterJson(String identifier, Long appointmentId) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("identifier", identifier);
        request.put("appointmentId", appointmentId);
        request.put("encounterType", "OUTPATIENT");
        return objectMapper.writeValueAsString(request);
    }
}
