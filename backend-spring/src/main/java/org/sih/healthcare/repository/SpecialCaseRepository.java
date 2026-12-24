package org.sih.healthcare.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.sih.healthcare.entity.SpecialCase;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpecialCaseRepository extends JpaRepository<SpecialCase, UUID> {
    Optional<SpecialCase> findByEncounterId(UUID encounterId);
    List<SpecialCase> findByQueueStatusOrderByPriorityAscEncounterArrivalAtAscCreatedAtAsc(String queueStatus);
    long countByQueueStatus(String queueStatus);
}
