package org.sih.healthcare.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreatePatientRequest(
        @NotBlank @Size(max = 80) String externalId,
        @Size(max = 160) String fullName,
        @Min(0) @Max(130) Integer age,
        @Pattern(regexp = "FEMALE|MALE|OTHER", message = "sex must be FEMALE, MALE, or OTHER") String sex,
        @Size(max = 40) String phone,
        @Size(max = 80) String villageId) {
}
