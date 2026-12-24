package org.sih.healthcare.dto;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.Size;
public record ConditionRequest(@NotBlank @Size(max=10000) String symptoms, @NotBlank @Size(max=160) String suspectedCondition){}
