package org.sih.healthcare.dto;

import java.time.Instant;
import java.util.UUID;

public record PatientResponse(UUID id, String externalId, String fullName, Integer age, String sex,
                              String phone, String villageId, Instant createdAt, Instant updatedAt) {
}
