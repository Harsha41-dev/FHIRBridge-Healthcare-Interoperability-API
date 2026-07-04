package com.fhirbridge.controller;

import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.AppointmentStatus;
import com.fhirbridge.entity.ClinicalStatus;
import com.fhirbridge.entity.ConditionEntity;
import com.fhirbridge.entity.EncounterEntity;
import com.fhirbridge.entity.EncounterStatus;
import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.MedicationRequestEntity;
import com.fhirbridge.entity.MedicationRequestStatus;
import com.fhirbridge.entity.ObservationEntity;
import com.fhirbridge.entity.ObservationStatus;
import com.fhirbridge.entity.PatientAccess;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.entity.Role;
import com.fhirbridge.entity.User;
import com.fhirbridge.entity.VerificationStatus;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FhirSearchBundleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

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
    void patientSearchReturnsBundleForSupportedParametersAndNoMatches() throws Exception {
        User admin = saveUser("admin-search@fhirbridge.demo", Role.ADMIN);
        PatientEntity patient = savePatient("P10010", "Aarav", "Sharma", LocalDate.of(2002, 5, 14));

        mockMvc.perform(get("/fhir/Patient")
                        .param("name", "Aarav")
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.type").value("searchset"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.id").value(String.valueOf(patient.getId())))
                .andExpect(jsonPath("$.entry[0].resource.name[0].given[0]").value("Aarav"));

        mockMvc.perform(get("/fhir/Patient")
                        .param("identifier", "P10010")
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.identifier[0].value").value("P10010"));

        mockMvc.perform(get("/fhir/Patient")
                        .param("birthdate", "2002-05-14")
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.birthDate").value("2002-05-14"));

        mockMvc.perform(get("/fhir/Patient")
                        .param("name", "DoesNotExist")
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.entry.length()").value(0));
    }

    @Test
    void patientSearchDoesNotLeakUnauthorizedPatientsOrCounts() throws Exception {
        User clinician = saveUser("clinician-search@fhirbridge.demo", Role.CLINICIAN);
        User integrationClient = saveUser("client-search@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        User unpermittedClient = saveUser("client-no-search@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        PatientEntity permittedPatient = savePatient("P20010", "Aarav", "Sharma", LocalDate.of(2002, 5, 14));
        savePatient("P20011", "Aarav", "Verma", LocalDate.of(2002, 5, 14));
        patientAccessRepository.save(new PatientAccess(clinician, permittedPatient));
        patientAccessRepository.save(new PatientAccess(integrationClient, permittedPatient));

        mockMvc.perform(get("/fhir/Patient")
                        .param("name", "Aarav")
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.id").value(String.valueOf(permittedPatient.getId())));

        mockMvc.perform(get("/fhir/Patient")
                        .param("name", "Aarav")
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1));

        mockMvc.perform(get("/fhir/Patient")
                        .param("name", "Aarav")
                        .header("Authorization", bearerToken(unpermittedClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.entry.length()").value(0));

        mockMvc.perform(get("/fhir/Patient")
                        .param("name", "Aarav")
                        .param("identifier", "P20010")
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.issue[0].diagnostics").value("Use only one patient search parameter at a time"));
    }

    @Test
    void patientSearchPaginationUsesSpringPageMetadata() throws Exception {
        User admin = saveUser("admin-page@fhirbridge.demo", Role.ADMIN);
        savePatient("P30010", "Aarav", "Sharma", LocalDate.of(2002, 5, 14));
        savePatient("P30011", "Aarav", "Mehta", LocalDate.of(2003, 6, 20));

        mockMvc.perform(get("/fhir/Patient")
                        .param("name", "Aarav")
                        .param("page", "0")
                        .param("size", "1")
                        .header("Authorization", bearerToken(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.entry.length()").value(1));
    }

    @Test
    void practitionerSearchReturnsBundleAndSupportsSpecialization() throws Exception {
        User integrationClient = saveUser("client-practitioner-search@fhirbridge.demo", Role.INTEGRATION_CLIENT);
        User dermatologistUser = saveUser("clinician-derm@fhirbridge.demo", Role.CLINICIAN);
        User cardiologistUser = saveUser("clinician-cardio@fhirbridge.demo", Role.CLINICIAN);
        PractitionerEntity dermatologist = savePractitioner(
                dermatologistUser,
                "PR-BUNDLE-1",
                "Dermatology",
                true
        );
        savePractitioner(cardiologistUser, "PR-BUNDLE-2", "Cardiology", true);

        mockMvc.perform(get("/fhir/Practitioner")
                        .param("specialization", "Dermatology")
                        .header("Authorization", bearerToken(integrationClient)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.type").value("searchset"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.id").value(String.valueOf(dermatologist.getId())))
                .andExpect(jsonPath("$.entry[0].resource.resourceType").value("Practitioner"));
    }

    @Test
    void appointmentAndEncounterSearchReturnBundleWithoutBreakingAuthorization() throws Exception {
        User clinician = saveUser("clinician-appt-search@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P40010", "Aarav", "Sharma", LocalDate.of(2002, 5, 14));
        PractitionerEntity practitioner = savePractitioner(clinician, "PR-APPT-SEARCH", "Dermatology", true);
        patientAccessRepository.save(new PatientAccess(clinician, patient));
        AppointmentEntity appointment = saveAppointment(patient, practitioner, 1);
        EncounterEntity encounter = saveEncounter(patient, practitioner, appointment, EncounterStatus.IN_PROGRESS);

        mockMvc.perform(get("/fhir/Appointment")
                        .param("patient", String.valueOf(patient.getId()))
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.id").value(String.valueOf(appointment.getId())));

        mockMvc.perform(get("/fhir/Encounter")
                        .param("patient", String.valueOf(patient.getId()))
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.id").value(String.valueOf(encounter.getId())));
    }

    @Test
    void clinicalRecordSearchesReturnBundles() throws Exception {
        User clinician = saveUser("clinician-clinical-search@fhirbridge.demo", Role.CLINICIAN);
        PatientEntity patient = savePatient("P50010", "Aarav", "Sharma", LocalDate.of(2002, 5, 14));
        PractitionerEntity practitioner = savePractitioner(clinician, "PR-CLINICAL-SEARCH", "General Medicine", true);
        patientAccessRepository.save(new PatientAccess(clinician, patient));
        AppointmentEntity appointment = saveAppointment(patient, practitioner, 1);
        EncounterEntity encounter = saveEncounter(patient, practitioner, appointment, EncounterStatus.IN_PROGRESS);
        ObservationEntity observation = saveObservation(patient, practitioner, encounter);
        ConditionEntity condition = saveCondition(patient, practitioner, encounter);
        MedicationRequestEntity medicationRequest = saveMedicationRequest(patient, practitioner, encounter);

        mockMvc.perform(get("/fhir/Observation")
                        .param("patient", String.valueOf(patient.getId()))
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.id").value(String.valueOf(observation.getId())));

        mockMvc.perform(get("/fhir/Condition")
                        .param("patient", String.valueOf(patient.getId()))
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.id").value(String.valueOf(condition.getId())));

        mockMvc.perform(get("/fhir/MedicationRequest")
                        .param("patient", String.valueOf(patient.getId()))
                        .header("Authorization", bearerToken(clinician)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceType").value("Bundle"))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.entry[0].resource.id").value(String.valueOf(medicationRequest.getId())));
    }

    private User saveUser(String email, Role role) {
        User user = new User(
                email.trim().toLowerCase(Locale.ROOT),
                passwordEncoder.encode("StrongPass123"),
                role
        );
        return userRepository.save(user);
    }

    private PatientEntity savePatient(String identifier, String firstName, String lastName, LocalDate birthDate) {
        PatientEntity patient = new PatientEntity();
        patient.setIdentifier(identifier);
        patient.setFirstName(firstName);
        patient.setLastName(lastName);
        patient.setGender(Gender.MALE);
        patient.setBirthDate(birthDate);
        patient.setPhone("9000000000");
        patient.setEmail(identifier.toLowerCase(Locale.ROOT) + "@example.com");
        patient.setAddress("Hyderabad");
        return patientRepository.save(patient);
    }

    private PractitionerEntity savePractitioner(
            User user,
            String identifier,
            String specialization,
            boolean active
    ) {
        PractitionerEntity practitioner = new PractitionerEntity();
        practitioner.setUser(user);
        practitioner.setIdentifier(identifier);
        practitioner.setFirstName("Ananya");
        practitioner.setLastName("Rao");
        practitioner.setSpecialization(specialization);
        practitioner.setLicenseNumber("LIC-2026-" + identifier);
        practitioner.setPhone("9000000001");
        practitioner.setEmail(identifier.toLowerCase(Locale.ROOT) + "@example.com");
        practitioner.setActive(active);
        return practitionerRepository.save(practitioner);
    }

    private AppointmentEntity saveAppointment(PatientEntity patient, PractitionerEntity practitioner, int dayOffset) {
        AppointmentEntity appointment = new AppointmentEntity();
        appointment.setPatient(patient);
        appointment.setPractitioner(practitioner);
        appointment.setStartTime(LocalDateTime.now()
                .plusDays(dayOffset)
                .withHour(10)
                .withMinute(0)
                .withSecond(0)
                .withNano(0));
        appointment.setEndTime(appointment.getStartTime().plusMinutes(30));
        appointment.setStatus(AppointmentStatus.BOOKED);
        appointment.setReason("Consultation");
        return appointmentRepository.save(appointment);
    }

    private EncounterEntity saveEncounter(
            PatientEntity patient,
            PractitionerEntity practitioner,
            AppointmentEntity appointment,
            EncounterStatus status
    ) {
        EncounterEntity encounter = new EncounterEntity();
        encounter.setIdentifier("ENC-BUNDLE-" + appointment.getId());
        encounter.setPatient(patient);
        encounter.setPractitioner(practitioner);
        encounter.setAppointment(appointment);
        encounter.setStatus(status);
        encounter.setStartTime(LocalDateTime.now().minusMinutes(10));
        encounter.setEncounterType("OUTPATIENT");
        return encounterRepository.save(encounter);
    }

    private ObservationEntity saveObservation(
            PatientEntity patient,
            PractitionerEntity practitioner,
            EncounterEntity encounter
    ) {
        ObservationEntity observation = new ObservationEntity();
        observation.setPatient(patient);
        observation.setPractitioner(practitioner);
        observation.setEncounter(encounter);
        observation.setCode("body-temperature");
        observation.setDisplay("Body Temperature");
        observation.setValue(new BigDecimal("37.2"));
        observation.setUnit("C");
        observation.setStatus(ObservationStatus.FINAL);
        observation.setEffectiveDateTime(LocalDateTime.now());
        return observationRepository.save(observation);
    }

    private ConditionEntity saveCondition(
            PatientEntity patient,
            PractitionerEntity practitioner,
            EncounterEntity encounter
    ) {
        ConditionEntity condition = new ConditionEntity();
        condition.setPatient(patient);
        condition.setPractitioner(practitioner);
        condition.setEncounter(encounter);
        condition.setCode("J06.9");
        condition.setDisplay("Acute upper respiratory infection");
        condition.setClinicalStatus(ClinicalStatus.ACTIVE);
        condition.setVerificationStatus(VerificationStatus.CONFIRMED);
        condition.setRecordedDate(LocalDateTime.now());
        return conditionRepository.save(condition);
    }

    private MedicationRequestEntity saveMedicationRequest(
            PatientEntity patient,
            PractitionerEntity practitioner,
            EncounterEntity encounter
    ) {
        MedicationRequestEntity medicationRequest = new MedicationRequestEntity();
        medicationRequest.setPatient(patient);
        medicationRequest.setPractitioner(practitioner);
        medicationRequest.setEncounter(encounter);
        medicationRequest.setMedication("Cetirizine");
        medicationRequest.setDosage("10 mg");
        medicationRequest.setFrequency("Once daily");
        medicationRequest.setDuration("5 days");
        medicationRequest.setInstructions("Take after food");
        medicationRequest.setStatus(MedicationRequestStatus.ACTIVE);
        medicationRequest.setAuthoredOn(LocalDateTime.now());
        return medicationRequestRepository.save(medicationRequest);
    }

    private String bearerToken(User user) {
        return "Bearer " + jwtService.generateToken(new CustomUserDetails(user));
    }
}
