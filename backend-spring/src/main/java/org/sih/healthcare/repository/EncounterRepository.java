package org.sih.healthcare.repository;

import java.util.UUID;
import org.sih.healthcare.entity.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EncounterRepository extends JpaRepository<Encounter, UUID> {
    @EntityGraph(attributePaths = {"patient", "createdBy"})
    Page<Encounter> findByPatientFlowAndStatus(PatientFlow flow, CaseStatus status, Pageable pageable);
    @EntityGraph(attributePaths = {"patient", "createdBy"})
    Page<Encounter> findByPatientFlow(PatientFlow flow, Pageable pageable);
    @EntityGraph(attributePaths = {"patient", "createdBy"})
    Page<Encounter> findByStatus(CaseStatus status, Pageable pageable);
    @Override @EntityGraph(attributePaths = {"patient", "createdBy"})
    Page<Encounter> findAll(Pageable pageable);
    @Override @EntityGraph(attributePaths = {"patient", "createdBy"})
    java.util.Optional<Encounter> findById(UUID id);
    @Query(value = "select e from Encounter e join fetch e.patient join fetch e.createdBy where e.patientFlow = 'NORMAL' and e.status = 'TRIAGED' and exists (select c from ConditionResult c where c.encounter = e) and not exists (select d from DoctorReview d where d.encounter = e and d.reviewed = true)", countQuery = "select count(e) from Encounter e where e.patientFlow = 'NORMAL' and e.status = 'TRIAGED' and exists (select c from ConditionResult c where c.encounter = e) and not exists (select d from DoctorReview d where d.encounter = e and d.reviewed = true)")
    Page<Encounter> findAwaitingDoctorReview(Pageable pageable);
    @Query(value = "select e from Encounter e join fetch e.patient join fetch e.createdBy where e.patientFlow = 'NORMAL' and e.status = 'TRIAGED' and not exists (select c from ConditionResult c where c.encounter = e)", countQuery = "select count(e) from Encounter e where e.patientFlow = 'NORMAL' and e.status = 'TRIAGED' and not exists (select c from ConditionResult c where c.encounter = e)")
    Page<Encounter> findAwaitingCondition(Pageable pageable);
    @Query(value = "select e from Encounter e join fetch e.patient join fetch e.createdBy where e.patientFlow = 'NORMAL' and e.status = 'DOCTOR_REVIEWED' and exists (select d from DoctorReview d where d.encounter=e and d.reviewed=true and d.referralRequired=true) and not exists (select r from Referral r where r.encounter=e)", countQuery = "select count(e) from Encounter e where e.patientFlow = 'NORMAL' and e.status = 'DOCTOR_REVIEWED' and exists (select d from DoctorReview d where d.encounter=e and d.reviewed=true and d.referralRequired=true) and not exists (select r from Referral r where r.encounter=e)")
    Page<Encounter> findAwaitingReferral(Pageable pageable);
    long countByStatus(CaseStatus status);
    long countByPatientFlowAndStatus(PatientFlow flow, CaseStatus status);
}
