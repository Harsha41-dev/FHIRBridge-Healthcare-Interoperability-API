package com.fhirbridge.service;

import com.fhirbridge.entity.PractitionerEntity;
import com.fhirbridge.exception.ResourceNotFoundException;
import com.fhirbridge.fhir.PractitionerResponse;
import com.fhirbridge.mapper.PractitionerMapper;
import com.fhirbridge.repository.PractitionerRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PractitionerCacheService {

    private final PractitionerRepository practitionerRepository;
    private final PractitionerMapper practitionerMapper;

    public PractitionerCacheService(
            PractitionerRepository practitionerRepository,
            PractitionerMapper practitionerMapper
    ) {
        this.practitionerRepository = practitionerRepository;
        this.practitionerMapper = practitionerMapper;
    }

    @Cacheable(cacheNames = "practitioners", key = "#id")
    @Transactional(readOnly = true)
    public PractitionerResponse getPractitionerById(Long id) {
        PractitionerEntity practitioner = practitionerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Practitioner not found"));

        return practitionerMapper.toFhirResponse(practitioner);
    }

    @CacheEvict(cacheNames = "practitioners", key = "#id")
    public void evictPractitionerById(Long id) {
    }
}
