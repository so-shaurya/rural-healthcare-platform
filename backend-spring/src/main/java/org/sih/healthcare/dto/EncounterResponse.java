package org.sih.healthcare.dto;
import java.time.Instant;
import java.util.UUID;
import org.sih.healthcare.entity.CaseStatus;
import org.sih.healthcare.entity.PatientFlow;
public record EncounterResponse(UUID id, String patientExternalId, PatientFlow patientFlow, String villageId, Instant arrivalAt, CaseStatus status, UUID createdByUserId, Instant createdAt) { }
