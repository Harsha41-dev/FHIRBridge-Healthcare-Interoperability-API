package com.fhirbridge.repository;

import com.fhirbridge.entity.PatientEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<PatientEntity, Long> {

    boolean existsByIdentifier(String identifier);

    Optional<PatientEntity> findByIdentifier(String identifier);

    Page<PatientEntity> findByIdentifier(String identifier, Pageable pageable);

    Page<PatientEntity> findByBirthDate(LocalDate birthDate, Pageable pageable);

    Page<PatientEntity> findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(
            String firstName,
            String lastName,
            Pageable pageable
    );

    @Query("""
            select p
            from PatientEntity p
            where exists (
                select 1
                from PatientAccess pa
                where pa.patient = p
                  and pa.user.id = :userId
            )
            """)
    Page<PatientEntity> findAuthorizedPatients(@Param("userId") Long userId, Pageable pageable);

    @Query("""
            select p
            from PatientEntity p
            where p.identifier = :identifier
              and exists (
                  select 1
                  from PatientAccess pa
                  where pa.patient = p
                    and pa.user.id = :userId
              )
            """)
    Page<PatientEntity> findAuthorizedByIdentifier(
            @Param("userId") Long userId,
            @Param("identifier") String identifier,
            Pageable pageable
    );

    @Query("""
            select p
            from PatientEntity p
            where p.birthDate = :birthDate
              and exists (
                  select 1
                  from PatientAccess pa
                  where pa.patient = p
                    and pa.user.id = :userId
              )
            """)
    Page<PatientEntity> findAuthorizedByBirthDate(
            @Param("userId") Long userId,
            @Param("birthDate") LocalDate birthDate,
            Pageable pageable
    );

    @Query("""
            select p
            from PatientEntity p
            where (
                lower(p.firstName) like lower(concat('%', :name, '%'))
                or lower(p.lastName) like lower(concat('%', :name, '%'))
            )
              and exists (
                  select 1
                  from PatientAccess pa
                  where pa.patient = p
                    and pa.user.id = :userId
              )
            """)
    Page<PatientEntity> findAuthorizedByName(
            @Param("userId") Long userId,
            @Param("name") String name,
            Pageable pageable
    );
}
