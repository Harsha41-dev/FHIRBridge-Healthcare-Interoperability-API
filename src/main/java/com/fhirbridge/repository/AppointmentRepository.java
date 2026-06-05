package com.fhirbridge.repository;

import com.fhirbridge.entity.AppointmentEntity;
import com.fhirbridge.entity.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<AppointmentEntity, Long> {

    @Query("""
            select case when count(a) > 0 then true else false end
            from AppointmentEntity a
            where a.practitioner.id = :practitionerId
              and a.status in :statuses
              and a.startTime < :requestedEnd
              and a.endTime > :requestedStart
            """)
    boolean existsOverlappingAppointment(
            @Param("practitionerId") Long practitionerId,
            @Param("requestedStart") LocalDateTime requestedStart,
            @Param("requestedEnd") LocalDateTime requestedEnd,
            @Param("statuses") Collection<AppointmentStatus> statuses
    );

    boolean existsByPractitionerIdAndStartTimeAndStatus(
            Long practitionerId,
            LocalDateTime startTime,
            AppointmentStatus status
    );

    Page<AppointmentEntity> findByPatientId(Long patientId, Pageable pageable);

    Page<AppointmentEntity> findByPractitionerId(Long practitionerId, Pageable pageable);

    Page<AppointmentEntity> findByPatientIdAndPractitionerId(Long patientId, Long practitionerId, Pageable pageable);

    Optional<AppointmentEntity> findByPatientIdAndPractitionerIdAndStartTime(
            Long patientId,
            Long practitionerId,
            LocalDateTime startTime
    );
}
