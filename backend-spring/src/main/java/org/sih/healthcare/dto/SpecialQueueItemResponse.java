package org.sih.healthcare.dto;

import java.time.Instant;
import java.util.UUID;

public record SpecialQueueItemResponse(UUID encounterId, String patientExternalId, String sex,
                                       Instant arrivalAt, int priority, String priorityLabel,
                                       String specialistRoute, String queueStatus) { }
