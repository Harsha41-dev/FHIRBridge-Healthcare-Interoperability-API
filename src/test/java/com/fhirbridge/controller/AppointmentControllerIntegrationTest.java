package com.fhirbridge.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.AppointmentStatus;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AppointmentControllerIntegrationTest {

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
    void adminCreatesValidAppointment() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        LocalDateTime start = futureStart(1);
        LocalDateTime end = start.plusMinutes(30);

        String responseBody = mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), practitioner.getId(), start, end)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.resourceType").value("Appointment"))
                .andExpect(jsonPath("$.status").value("booked"))
                .andExpect(jsonPath("$.description").value("Dermatology consultation"))
                .andExpect(jsonPath("$.participant[0].actor.reference").value("Patient/" + patient.getId()))
                .andExpect(jsonPath("$.participant[1].actor.reference").value("Practitioner/" + practitioner.getId()))
                .andReturn()
                .getResponse()
                .getContentAsString();

        JsonNode response = objectMapper.readTree(responseBody);
        assertThat(response.get("id").isTextual()).isTrue();
    }

    @Test
    void clinicianCreatesAppointmentForOwnPractitionerAndPermittedPatient() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005", true);
        patientAccessRepository.save(new PatientAccess(clinician, patient));
        LocalDateTime start = futureStart(1);

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), practitioner.getId(), start, start.plusMinutes(30))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.participant[1].actor.reference").value("Practitioner/" + practitioner.getId()));
    }

    @Test
    void clinicianCannotCreateAppointmentForAnotherPractitioner() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        User otherClinician = saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        savePractitioner(clinician, "PR1005", true);
        PractitionerEntity otherPractitioner = savePractitioner(otherClinician, "PR2005", true);
        patientAccessRepository.save(new PatientAccess(clinician, patient));
        LocalDateTime start = futureStart(1);

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), otherPractitioner.getId(), start, start.plusMinutes(30))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void clinicianWithoutPatientAccessCannotCreateAppointment() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005", true);
        LocalDateTime start = futureStart(1);

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(clinician))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), practitioner.getId(), start, start.plusMinutes(30))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void integrationClientWithPatientAccessCannotCreateAppointment() throws Exception {
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        patientAccessRepository.save(new PatientAccess(integrationClient, patient));
        LocalDateTime start = futureStart(1);

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(integrationClient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), practitioner.getId(), start, start.plusMinutes(30))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));

        assertThat(appointmentRepository.count()).isZero();
    }

    @Test
    void integrationClientWithoutPatientAccessCannotCreateAppointment() throws Exception {
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        LocalDateTime start = futureStart(1);

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(integrationClient))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), practitioner.getId(), start, start.plusMinutes(30))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void inactivePractitionerIsRejected() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity inactivePractitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", false);
        LocalDateTime start = futureStart(1);

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), inactivePractitioner.getId(), start, start.plusMinutes(30))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Practitioner is inactive"));
    }

    @Test
    void missingPatientReturns404() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        PractitionerEntity practitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        LocalDateTime start = futureStart(1);

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(999L, practitioner.getId(), start, start.plusMinutes(30))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Patient not found"));
    }

    @Test
    void missingPractitionerReturns404() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        PatientEntity patient = savePatient("P10010");
        LocalDateTime start = futureStart(1);

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), 999L, start, start.plusMinutes(30))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Practitioner not found"));
    }

    @Test
    void startEqualToEndReturns400() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        LocalDateTime start = futureStart(1);

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), practitioner.getId(), start, start)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Appointment start must be before end"));
    }

    @Test
    void pastStartReturns400() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        LocalDateTime start = LocalDateTime.now().minusDays(1);

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), practitioner.getId(), start, start.plusMinutes(30))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void overlappingAppointmentReturns409AndDoesNotPersistSecondAppointment() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        LocalDateTime start = futureStart(1);
        saveAppointment(patient, practitioner, start, start.plusMinutes(30));

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), practitioner.getId(), start.plusMinutes(15), start.plusMinutes(45))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Appointment overlaps with an existing booking"));

        assertThat(appointmentRepository.count()).isEqualTo(1);
    }

    @Test
    void adjacentAppointmentIsAllowed() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        LocalDateTime start = futureStart(1);
        saveAppointment(patient, practitioner, start, start.plusMinutes(30));

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), practitioner.getId(), start.plusMinutes(30), start.plusMinutes(60))))
                .andExpect(status().isCreated());

        assertThat(appointmentRepository.count()).isEqualTo(2);
    }

    @Test
    void cancelledAppointmentDoesNotBlockSamePractitionerSlot() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        LocalDateTime start = futureStart(1);
        saveAppointment(patient, practitioner, start, start.plusMinutes(30), AppointmentStatus.CANCELLED);

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), practitioner.getId(), start, start.plusMinutes(30))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("booked"));

        assertThat(appointmentRepository.count()).isEqualTo(2);
        assertThat(appointmentRepository.findAll())
                .extracting(AppointmentEntity::getStatus)
                .containsExactlyInAnyOrder(AppointmentStatus.CANCELLED, AppointmentStatus.BOOKED);
    }

    @Test
    void exactSamePractitionerStartReturns409() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        LocalDateTime start = futureStart(1);
        saveAppointment(patient, practitioner, start, start.plusMinutes(30));

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), practitioner.getId(), start, start.plusMinutes(30))))
                .andExpect(status().isConflict());
    }

    @Test
    void differentPractitionerSameTimeIsAllowed() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner1 = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        PractitionerEntity practitioner2 = savePractitioner(saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN), "PR2005", true);
        LocalDateTime start = futureStart(1);
        saveAppointment(patient, practitioner1, start, start.plusMinutes(30));

        mockMvc.perform(post("/fhir/Appointment")
                        .header("Authorization", bearerToken(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(patient.getId(), practitioner2.getId(), start, start.plusMinutes(30))))
                .andExpect(status().isCreated());

        assertThat(appointmentRepository.count()).isEqualTo(2);
    }

    @Test
    void unauthenticatedCreateReturns401() throws Exception {
        LocalDateTime start = futureStart(1);

        mockMvc.perform(post("/fhir/Appointment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(appointmentJson(1L, 1L, start, start.plusMinutes(30))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Authentication required"));
    }

    @Test
    void adminRetrievesAppointment() throws Exception {
        User admin = saveUser("admin@fhirbridge.demo", Role.ADMIN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        AppointmentEntity appointment = saveAppointment(patient, practitioner, futureStart(1), futureStart(1).plusMinutes(30));

        mockMvc.perform(get("/fhir/Appointment/{id}", appointment.getId())
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(String.valueOf(appointment.getId())))
                .andExpect(jsonPath("$.participant[0].actor.reference").value("Patient/" + patient.getId()));
    }

    @Test
    void clinicianRetrievesOwnAppointmentWithPatientAccess() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005", true);
        patientAccessRepository.save(new PatientAccess(clinician, patient));
        AppointmentEntity appointment = saveAppointment(patient, practitioner, futureStart(1), futureStart(1).plusMinutes(30));

        mockMvc.perform(get("/fhir/Appointment/{id}", appointment.getId())
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("booked"));
    }

    @Test
    void clinicianCannotRetrieveAnotherPractitionersAppointment() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        User otherClinician = saveUser("clinician2@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        savePractitioner(clinician, "PR1005", true);
        PractitionerEntity otherPractitioner = savePractitioner(otherClinician, "PR2005", true);
        patientAccessRepository.save(new PatientAccess(clinician, patient));
        AppointmentEntity appointment = saveAppointment(patient, otherPractitioner, futureStart(1), futureStart(1).plusMinutes(30));

        mockMvc.perform(get("/fhir/Appointment/{id}", appointment.getId())
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Access denied"));
    }

    @Test
    void integrationClientRetrievesAppointmentWithPatientAccess() throws Exception {
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        patientAccessRepository.save(new PatientAccess(integrationClient, patient));
        AppointmentEntity appointment = saveAppointment(patient, practitioner, futureStart(1), futureStart(1).plusMinutes(30));

        mockMvc.perform(get("/fhir/Appointment/{id}", appointment.getId())
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Appointment"));
    }

    @Test
    void patientListingReturnsAppointmentsForPermittedPatient() throws Exception {
        User integrationClient = saveUser("client1@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN), "PR1005", true);
        patientAccessRepository.save(new PatientAccess(integrationClient, patient));
        saveAppointment(patient, practitioner, futureStart(1), futureStart(1).plusMinutes(30));

        mockMvc.perform(get("/fhir/Appointment")
                        .param("patient", String.valueOf(patient.getId()))
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.type").value("searchset"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.participant[0].actor.reference").value("Patient/" + patient.getId()));
    }

    @Test
    void practitionerListingReturnsOwnAppointmentsForClinician() throws Exception {
        User clinician = saveUser("clinician1@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P10010");
        PractitionerEntity practitioner = savePractitioner(clinician, "PR1005", true);
        patientAccessRepository.save(new PatientAccess(clinician, patient));
        saveAppointment(patient, practitioner, futureStart(1), futureStart(1).plusMinutes(30));

        mockMvc.perform(get("/fhir/Appointment")
                        .param("practitioner", String.valueOf(practitioner.getId()))
                .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(1));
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

    private PractitionerEntity savePractitioner(User user, String identifier, boolean active) {
        PractitionerEntity practitioner = new PractitionerEntity();
        practitioner.setUser(user);
        practitioner.setIdentifier(identifier);
        practitioner.setFirstName("Ananya");
        practitioner.setLastName("Rao");
        practitioner.setSpecialization("Dermatology");
        practitioner.setLicenseNumber("LIC-2026-" + identifier.substring(2));
        practitioner.setPhone("9000000001");
        practitioner.setEmail("ananya.rao@example.com");
        practitioner.setActive(active);
        return practitionerRepository.save(practitioner);
    }

    private AppointmentEntity saveAppointment(
            PatientEntity patient,
            PractitionerEntity practitioner,
            LocalDateTime start,
            LocalDateTime end
    ) {
        return saveAppointment(patient, practitioner, start, end, AppointmentStatus.BOOKED);
    }

    private AppointmentEntity saveAppointment(
            PatientEntity patient,
            PractitionerEntity practitioner,
            LocalDateTime start,
            LocalDateTime end,
            AppointmentStatus status
    ) {
        AppointmentEntity appointment = new AppointmentEntity();
        appointment.setPatient(patient);
        appointment.setPractitioner(practitioner);
        appointment.setStartTime(start);
        appointment.setEndTime(end);
        appointment.setStatus(status);
        appointment.setReason("Dermatology consultation");
        return appointmentRepository.save(appointment);
    }

    private String bearerToken(User user) {
        return "Bearer " + jwtService.generateToken(new CustomUserDetails(user));
    }

    private LocalDateTime futureStart(int daysFromNow) {
        return LocalDateTime.now().plusDays(daysFromNow).withHour(10).withMinute(0).withSecond(0).withNano(0);
    }

    private String appointmentJson(
            Long patientId,
            Long practitionerId,
            LocalDateTime start,
            LocalDateTime end
    ) throws Exception {
        Map<String, Object> request = new HashMap<>();
        request.put("patientId", patientId);
        request.put("practitionerId", practitionerId);
        request.put("start", start.toString());
        request.put("end", end.toString());
        request.put("reason", "Dermatology consultation");
        return objectMapper.writeValueAsString(request);
    }
}
