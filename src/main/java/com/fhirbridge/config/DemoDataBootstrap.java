package com.fhirbridge.config;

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
import com.fhirbridge.repository.ConditionRepository;
import com.fhirbridge.repository.EncounterRepository;
import com.fhirbridge.repository.MedicationRequestRepository;
import com.fhirbridge.repository.ObservationRepository;
import com.fhirbridge.repository.PatientAccessRepository;
import com.fhirbridge.repository.PatientRepository;
import com.fhirbridge.repository.PractitionerRepository;
import com.fhirbridge.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Locale;

@Component
public class DemoDataBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataBootstrap.class);

    private static final String DEMO_CLINICIAN_EMAIL = "dr.meera.nair@fhirbridge.demo";
    private static final String DEMO_PRACTITIONER_IDENTIFIER = "PR-DEMO-001";
    private static final String SECOND_PATIENT_IDENTIFIER = "P-DEMO-002";
    private static final LocalDateTime COMPLETED_VISIT_START = LocalDateTime.of(2026, 8, 20, 10, 0);
    private static final LocalDateTime FOLLOW_UP_VISIT_START = LocalDateTime.of(2026, 9, 3, 11, 30);

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final PatientAccessRepository patientAccessRepository;
    private final PractitionerRepository practitionerRepository;
    private final AppointmentRepository appointmentRepository;
    private final EncounterRepository encounterRepository;
    private final ObservationRepository observationRepository;
    private final ConditionRepository conditionRepository;
    private final MedicationRequestRepository medicationRequestRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean enabled;
    private final String visitorEmail;
    private final String visitorPassword;
    private final String patientIdentifier;
    private final String patientFirstName;
    private final String patientLastName;
    private final Gender patientGender;
    private final LocalDate patientBirthDate;
    private final String patientPhone;
    private final String patientEmail;
    private final String patientAddress;

    public DemoDataBootstrap(
            UserRepository userRepository,
            PatientRepository patientRepository,
            PatientAccessRepository patientAccessRepository,
            PractitionerRepository practitionerRepository,
            AppointmentRepository appointmentRepository,
            EncounterRepository encounterRepository,
            ObservationRepository observationRepository,
            ConditionRepository conditionRepository,
            MedicationRequestRepository medicationRequestRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo-data.enabled:false}") boolean enabled,
            @Value("${app.demo-data.visitor-email:}") String visitorEmail,
            @Value("${app.demo-data.visitor-password:}") String visitorPassword,
            @Value("${app.demo-data.patient-identifier:P-DEMO-001}") String patientIdentifier,
            @Value("${app.demo-data.patient-first-name:Aarav}") String patientFirstName,
            @Value("${app.demo-data.patient-last-name:Sharma}") String patientLastName,
            @Value("${app.demo-data.patient-gender:MALE}") Gender patientGender,
            @Value("${app.demo-data.patient-birth-date:2002-05-14}") LocalDate patientBirthDate,
            @Value("${app.demo-data.patient-phone:9000000000}") String patientPhone,
            @Value("${app.demo-data.patient-email:aarav.demo@example.com}") String patientEmail,
            @Value("${app.demo-data.patient-address:Hyderabad}") String patientAddress
    ) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.patientAccessRepository = patientAccessRepository;
        this.practitionerRepository = practitionerRepository;
        this.appointmentRepository = appointmentRepository;
        this.encounterRepository = encounterRepository;
        this.observationRepository = observationRepository;
        this.conditionRepository = conditionRepository;
        this.medicationRequestRepository = medicationRequestRepository;
        this.passwordEncoder = passwordEncoder;
        this.enabled = enabled;
        this.visitorEmail = visitorEmail;
        this.visitorPassword = visitorPassword;
        this.patientIdentifier = patientIdentifier;
        this.patientFirstName = patientFirstName;
        this.patientLastName = patientLastName;
        this.patientGender = patientGender;
        this.patientBirthDate = patientBirthDate;
        this.patientPhone = patientPhone;
        this.patientEmail = patientEmail;
        this.patientAddress = patientAddress;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }

        if (!StringUtils.hasText(visitorEmail) || !StringUtils.hasText(visitorPassword)) {
            log.warn("Demo data bootstrap skipped because visitor email/password were not configured");
            return;
        }

        if (visitorPassword.length() < 8) {
            log.warn("Demo data bootstrap skipped because DEMO_VISITOR_PASSWORD is shorter than 8 characters");
            return;
        }

        User visitor = createOrLoadVisitor();
        if (visitor.getRole() != Role.INTEGRATION_CLIENT) {
            log.warn("Demo data bootstrap skipped patient access because {} is not an INTEGRATION_CLIENT", visitor.getEmail());
            return;
        }

        User demoClinician = createOrLoadDemoClinician();
        PractitionerEntity practitioner = createOrLoadDemoPractitioner(demoClinician);
        PatientEntity aarav = createOrLoadPrimaryDemoPatient();
        PatientEntity isha = createOrLoadSecondDemoPatient();

        grantPatientAccess(visitor, aarav);
        grantPatientAccess(visitor, isha);

        seedCompletedVisit(aarav, practitioner);
        seedUpcomingAppointment(isha, practitioner);

        log.info(
                "Demo visitor data ready for {} with fake Patients {}, {} and Practitioner/{}",
                visitor.getEmail(),
                aarav.getIdentifier(),
                isha.getIdentifier(),
                practitioner.getId()
        );
    }

    private User createOrLoadVisitor() {
        String normalizedEmail = visitorEmail.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseGet(() -> userRepository.save(new User(
                        normalizedEmail,
                        passwordEncoder.encode(visitorPassword),
                        Role.INTEGRATION_CLIENT
                )));
    }

    private User createOrLoadDemoClinician() {
        return userRepository.findByEmailIgnoreCase(DEMO_CLINICIAN_EMAIL)
                .orElseGet(() -> {
                    User clinician = new User(
                            DEMO_CLINICIAN_EMAIL,
                            passwordEncoder.encode("disabled-demo-clinician-account"),
                            Role.CLINICIAN
                    );
                    clinician.setEnabled(false);
                    return userRepository.save(clinician);
                });
    }

    private PractitionerEntity createOrLoadDemoPractitioner(User clinician) {
        return practitionerRepository.findByIdentifier(DEMO_PRACTITIONER_IDENTIFIER)
                .orElseGet(() -> {
                    PractitionerEntity practitioner = new PractitionerEntity();
                    practitioner.setUser(clinician);
                    practitioner.setIdentifier(DEMO_PRACTITIONER_IDENTIFIER);
                    practitioner.setFirstName("Meera");
                    practitioner.setLastName("Nair");
                    practitioner.setSpecialization("General Medicine");
                    practitioner.setLicenseNumber("LIC-DEMO-2026-001");
                    practitioner.setPhone("9000000100");
                    practitioner.setEmail(DEMO_CLINICIAN_EMAIL);
                    practitioner.setActive(true);
                    return practitionerRepository.save(practitioner);
                });
    }

    private PatientEntity createOrLoadPrimaryDemoPatient() {
        String normalizedIdentifier = patientIdentifier.trim();
        return patientRepository.findByIdentifier(normalizedIdentifier)
                .orElseGet(() -> {
                    PatientEntity patient = new PatientEntity();
                    patient.setIdentifier(normalizedIdentifier);
                    patient.setFirstName(patientFirstName.trim());
                    patient.setLastName(patientLastName.trim());
                    patient.setGender(patientGender);
                    patient.setBirthDate(patientBirthDate);
                    patient.setPhone(patientPhone);
                    patient.setEmail(patientEmail);
                    patient.setAddress(patientAddress);
                    return patientRepository.save(patient);
                });
    }

    private PatientEntity createOrLoadSecondDemoPatient() {
        return patientRepository.findByIdentifier(SECOND_PATIENT_IDENTIFIER)
                .orElseGet(() -> {
                    PatientEntity patient = new PatientEntity();
                    patient.setIdentifier(SECOND_PATIENT_IDENTIFIER);
                    patient.setFirstName("Isha");
                    patient.setLastName("Verma");
                    patient.setGender(Gender.FEMALE);
                    patient.setBirthDate(LocalDate.of(1998, 11, 22));
                    patient.setPhone("9000000002");
                    patient.setEmail("isha.demo@example.com");
                    patient.setAddress("Pune");
                    return patientRepository.save(patient);
                });
    }

    private void grantPatientAccess(User visitor, PatientEntity patient) {
        if (!patientAccessRepository.existsByUserIdAndPatientId(visitor.getId(), patient.getId())) {
            patientAccessRepository.save(new PatientAccess(visitor, patient));
        }
    }

    private void seedCompletedVisit(PatientEntity patient, PractitionerEntity practitioner) {
        AppointmentEntity appointment = createOrLoadAppointment(
                patient,
                practitioner,
                COMPLETED_VISIT_START,
                COMPLETED_VISIT_START.plusMinutes(30),
                AppointmentStatus.FULFILLED,
                "Fever and sore throat consultation"
        );

        EncounterEntity encounter = createOrLoadEncounter(
                "ENC-DEMO-001",
                patient,
                practitioner,
                appointment,
                EncounterStatus.FINISHED,
                COMPLETED_VISIT_START,
                COMPLETED_VISIT_START.plusMinutes(30),
                "Outpatient consultation"
        );

        createObservationIfMissing(encounter, "8310-5", "Body temperature", "37.20", "Cel");
        createObservationIfMissing(encounter, "8867-4", "Heart rate", "82", "/min");
        createObservationIfMissing(encounter, "29463-7", "Body weight", "68.00", "kg");
        createObservationIfMissing(encounter, "8480-6", "Systolic blood pressure", "118", "mmHg");
        createConditionIfMissing(encounter, "J06.9", "Acute upper respiratory infection");
        createMedicationRequestIfMissing(encounter);
    }

    private void seedUpcomingAppointment(PatientEntity patient, PractitionerEntity practitioner) {
        createOrLoadAppointment(
                patient,
                practitioner,
                FOLLOW_UP_VISIT_START,
                FOLLOW_UP_VISIT_START.plusMinutes(30),
                AppointmentStatus.BOOKED,
                "Annual wellness review"
        );
    }

    private AppointmentEntity createOrLoadAppointment(
            PatientEntity patient,
            PractitionerEntity practitioner,
            LocalDateTime startTime,
            LocalDateTime endTime,
            AppointmentStatus status,
            String reason
    ) {
        return appointmentRepository.findByPatientIdAndPractitionerIdAndStartTime(
                        patient.getId(),
                        practitioner.getId(),
                        startTime
                )
                .orElseGet(() -> {
                    AppointmentEntity appointment = new AppointmentEntity();
                    appointment.setPatient(patient);
                    appointment.setPractitioner(practitioner);
                    appointment.setStartTime(startTime);
                    appointment.setEndTime(endTime);
                    appointment.setStatus(status);
                    appointment.setReason(reason);
                    return appointmentRepository.save(appointment);
                });
    }

    private EncounterEntity createOrLoadEncounter(
            String identifier,
            PatientEntity patient,
            PractitionerEntity practitioner,
            AppointmentEntity appointment,
            EncounterStatus status,
            LocalDateTime startTime,
            LocalDateTime endTime,
            String encounterType
    ) {
        return encounterRepository.findByAppointmentId(appointment.getId())
                .orElseGet(() -> {
                    EncounterEntity encounter = new EncounterEntity();
                    encounter.setIdentifier(identifier);
                    encounter.setPatient(patient);
                    encounter.setPractitioner(practitioner);
                    encounter.setAppointment(appointment);
                    encounter.setStatus(status);
                    encounter.setStartTime(startTime);
                    encounter.setEndTime(endTime);
                    encounter.setEncounterType(encounterType);
                    return encounterRepository.save(encounter);
                });
    }

    private void createObservationIfMissing(
            EncounterEntity encounter,
            String code,
            String display,
            String value,
            String unit
    ) {
        if (observationRepository.existsByEncounterIdAndCode(encounter.getId(), code)) {
            return;
        }

        ObservationEntity observation = new ObservationEntity();
        observation.setPatient(encounter.getPatient());
        observation.setEncounter(encounter);
        observation.setPractitioner(encounter.getPractitioner());
        observation.setCode(code);
        observation.setDisplay(display);
        observation.setValue(new BigDecimal(value));
        observation.setUnit(unit);
        observation.setEffectiveDateTime(encounter.getStartTime().plusMinutes(10));
        observation.setStatus(ObservationStatus.FINAL);
        observationRepository.save(observation);
    }

    private void createConditionIfMissing(EncounterEntity encounter, String code, String display) {
        if (conditionRepository.existsByEncounterIdAndCode(encounter.getId(), code)) {
            return;
        }

        ConditionEntity condition = new ConditionEntity();
        condition.setPatient(encounter.getPatient());
        condition.setEncounter(encounter);
        condition.setPractitioner(encounter.getPractitioner());
        condition.setCode(code);
        condition.setDisplay(display);
        condition.setClinicalStatus(ClinicalStatus.RESOLVED);
        condition.setVerificationStatus(VerificationStatus.CONFIRMED);
        condition.setRecordedDate(encounter.getStartTime().plusMinutes(20));
        conditionRepository.save(condition);
    }

    private void createMedicationRequestIfMissing(EncounterEntity encounter) {
        String medication = "Paracetamol 500 mg oral tablet";
        if (medicationRequestRepository.existsByEncounterIdAndMedicationIgnoreCase(encounter.getId(), medication)) {
            return;
        }

        MedicationRequestEntity medicationRequest = new MedicationRequestEntity();
        medicationRequest.setPatient(encounter.getPatient());
        medicationRequest.setEncounter(encounter);
        medicationRequest.setPractitioner(encounter.getPractitioner());
        medicationRequest.setMedication(medication);
        medicationRequest.setDosage("1 tablet");
        medicationRequest.setFrequency("Every 8 hours");
        medicationRequest.setDuration("3 days");
        medicationRequest.setInstructions("Take after food if fever is present");
        medicationRequest.setStatus(MedicationRequestStatus.COMPLETED);
        medicationRequest.setAuthoredOn(encounter.getStartTime().plusMinutes(25));
        medicationRequestRepository.save(medicationRequest);
    }
}
