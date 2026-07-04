package com.fhirbridge.service;

import com.fhirbridge.config.RedisCacheConfig;
import com.fhirbridge.entity.Gender;
import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.entity.Role;
import com.fhirbridge.entity.User;
import com.fhirbridge.fhir.PatientResponse;
import com.fhirbridge.fhir.PractitionerResponse;
import com.fhirbridge.mapper.BundleMapper;
import com.fhirbridge.mapper.PatientMapper;
import com.fhirbridge.mapper.PractitionerMapper;
import com.fhirbridge.repository.PatientAccessRepository;
import com.fhirbridge.repository.PatientRepository;
import com.fhirbridge.repository.PractitionerRepository;
import com.fhirbridge.repository.AuditLogRepository;
import com.fhirbridge.repository.UserRepository;
import com.fhirbridge.security.CustomUserDetails;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(classes = {
        RedisCacheConfig.class,
        PatientCacheService.class,
        PractitionerCacheService.class,
        PatientService.class,
        PractitionerService.class,
        AuthorizationService.class,
        AuditService.class,
        PatientMapper.class,
        PractitionerMapper.class,
        BundleMapper.class,
        PatientPractitionerCacheTest.TestCacheConfig.class
})
class PatientPractitionerCacheTest {

    @Autowired
    private PatientService patientService;

    @Autowired
    private PractitionerService practitionerService;

    @Autowired
    private PatientCacheService patientCacheService;

    @Autowired
    private PractitionerCacheService practitionerCacheService;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private PractitionerRepository practitionerRepository;

    @Autowired
    private PatientAccessRepository patientAccessRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void resetMocksAndCaches() {
        reset(patientRepository, practitionerRepository, patientAccessRepository, userRepository, auditLogRepository);
        clearCache("patients");
        clearCache("practitioners");
    }

    @Test
    void patientByIdUsesCacheAfterFirstLookupAndCanBeEvicted() {
        PatientEntity patient = patientEntity(10L);
        when(patientRepository.findById(10L)).thenReturn(Optional.of(patient));

        CustomUserDetails admin = userDetails(1L, Role.ADMIN);

        PatientResponse firstResponse = patientService.getPatientById(10L, admin);
        PatientResponse secondResponse = patientService.getPatientById(10L, admin);

        assertThat(firstResponse.getId()).isEqualTo("10");
        assertThat(secondResponse.getId()).isEqualTo("10");
        verify(patientRepository, times(1)).findById(10L);

        patientCacheService.evictPatientById(10L);
        PatientResponse afterEviction = patientService.getPatientById(10L, admin);

        assertThat(afterEviction.getId()).isEqualTo("10");
        verify(patientRepository, times(2)).findById(10L);
    }

    @Test
    void practitionerByIdUsesCacheAfterFirstLookupAndCanBeEvicted() {
        PractitionerEntity practitioner = practitionerEntity(20L);
        when(practitionerRepository.findById(20L)).thenReturn(Optional.of(practitioner));

        CustomUserDetails admin = userDetails(1L, Role.ADMIN);

        PractitionerResponse firstResponse = practitionerService.getPractitionerById(20L, admin);
        PractitionerResponse secondResponse = practitionerService.getPractitionerById(20L, admin);

        assertThat(firstResponse.getId()).isEqualTo("20");
        assertThat(secondResponse.getId()).isEqualTo("20");
        verify(practitionerRepository, times(1)).findById(20L);

        practitionerCacheService.evictPractitionerById(20L);
        PractitionerResponse afterEviction = practitionerService.getPractitionerById(20L, admin);

        assertThat(afterEviction.getId()).isEqualTo("20");
        verify(practitionerRepository, times(2)).findById(20L);
    }

    @Test
    void cachedPatientStillRequiresPatientLevelAuthorization() {
        PatientEntity patient = patientEntity(30L);
        when(patientRepository.findById(30L)).thenReturn(Optional.of(patient));

        patientService.getPatientById(30L, userDetails(1L, Role.ADMIN));
        clearInvocations(patientRepository, patientAccessRepository);

        when(patientAccessRepository.existsByUserIdAndPatientId(2L, 30L)).thenReturn(false);

        assertThatThrownBy(() -> patientService.getPatientById(30L, userDetails(2L, Role.CLINICIAN)))
                .isInstanceOf(AccessDeniedException.class);

        verify(patientRepository, never()).findById(30L);
        verify(patientAccessRepository).existsByUserIdAndPatientId(2L, 30L);
    }

    private void clearCache(String cacheName) {
        Cache cache = cacheManager.getCache(cacheName);
        if (cache != null) {
            cache.clear();
        }
    }

    private CustomUserDetails userDetails(Long id, Role role) {
        User user = new User(role.name().toLowerCase() + id + "@fhirbridge.demo", "encoded", role);
        user.setId(id);
        return new CustomUserDetails(user);
    }

    private PatientEntity patientEntity(Long id) {
        PatientEntity patient = new PatientEntity();
        patient.setId(id);
        patient.setIdentifier("P" + id);
        patient.setFirstName("Aarav");
        patient.setLastName("Sharma");
        patient.setGender(Gender.MALE);
        patient.setBirthDate(LocalDate.of(2002, 5, 14));
        patient.setPhone("9000000000");
        patient.setEmail("patient" + id + "@example.com");
        patient.setAddress("Hyderabad");
        return patient;
    }

    private PractitionerEntity practitionerEntity(Long id) {
        User user = new User("doctor" + id + "@fhirbridge.demo", "encoded", Role.CLINICIAN);
        user.setId(id + 1000);

        PractitionerEntity practitioner = new PractitionerEntity();
        practitioner.setId(id);
        practitioner.setUser(user);
        practitioner.setIdentifier("DR" + id);
        practitioner.setFirstName("Meera");
        practitioner.setLastName("Rao");
        practitioner.setSpecialization("Dermatology");
        practitioner.setLicenseNumber("LIC" + id);
        practitioner.setPhone("9000000001");
        practitioner.setEmail("doctor" + id + "@example.com");
        practitioner.setActive(true);
        return practitioner;
    }

    @Configuration
    static class TestCacheConfig {

        @Bean
        CacheManager cacheManager() {
            ConcurrentMapCacheManager cacheManager = new ConcurrentMapCacheManager("patients", "practitioners");
            cacheManager.setAllowNullValues(false);
            return cacheManager;
        }

        @Bean
        PatientRepository patientRepository() {
            return mock(PatientRepository.class);
        }

        @Bean
        PractitionerRepository practitionerRepository() {
            return mock(PractitionerRepository.class);
        }

        @Bean
        PatientAccessRepository patientAccessRepository() {
            return mock(PatientAccessRepository.class);
        }

        @Bean
        UserRepository userRepository() {
            return mock(UserRepository.class);
        }

        @Bean
        AuditLogRepository auditLogRepository() {
            return mock(AuditLogRepository.class);
        }
    }
}
