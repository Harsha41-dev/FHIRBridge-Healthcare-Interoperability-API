package com.fhirbridge.service;

import com.fhirbridge.entity.PatientEntity;
import com.fhirbridge.exception.ResourceNotFoundException;
import com.fhirbridge.fhir.PatientResponse;
import com.fhirbridge.mapper.PatientMapper;
import com.fhirbridge.repository.PatientRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PatientCacheService {

    private final PatientRepository patientRepository;
    private final PatientMapper patientMapper;

    public PatientCacheService(PatientRepository patientRepository, PatientMapper patientMapper) {
        this.patientRepository = patientRepository;
        this.patientMapper = patientMapper;
    }

    @Cacheable(cacheNames = "patients", key = "#id")
    @Transactional(readOnly = true)
    public PatientResponse getPatientById(Long id) {
        PatientEntity patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));

        return patientMapper.toFhirResponse(patient);
    }

    @CacheEvict(cacheNames = "patients", key = "#id")
    public void evictPatientById(Long id) {
    }
}
