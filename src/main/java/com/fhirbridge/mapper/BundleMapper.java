package com.fhirbridge.mapper;

import com.fhirbridge.fhir.BundleEntry;
import com.fhirbridge.fhir.BundleResponse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BundleMapper {

    public <T> BundleResponse<T> toSearchset(Page<T> resources) {
        List<BundleEntry<T>> entries = resources.getContent()
                .stream()
                .map(BundleEntry::new)
                .toList();

        return new BundleResponse<>(
                resources.getTotalElements(),
                resources.getNumber(),
                resources.getSize(),
                resources.getTotalPages(),
                entries
        );
    }
}
