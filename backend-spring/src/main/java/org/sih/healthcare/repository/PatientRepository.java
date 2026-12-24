package org.sih.healthcare.repository;

import java.util.Optional;
import java.util.UUID;
import org.sih.healthcare.entity.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatientRepository extends JpaRepository<Patient, UUID> {
    Optional<Patient> findByExternalId(String externalId);
    Page<Patient> findByExternalIdContainingIgnoreCaseOrFullNameContainingIgnoreCase(String externalId, String fullName, Pageable pageable);
}
