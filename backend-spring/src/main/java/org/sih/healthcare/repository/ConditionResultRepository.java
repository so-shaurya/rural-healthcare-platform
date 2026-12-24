package org.sih.healthcare.repository;
import java.util.*; import org.sih.healthcare.entity.ConditionResult; import org.springframework.data.jpa.repository.JpaRepository;
public interface ConditionResultRepository extends JpaRepository<ConditionResult,UUID>{ Optional<ConditionResult> findByEncounterId(UUID encounterId); }
