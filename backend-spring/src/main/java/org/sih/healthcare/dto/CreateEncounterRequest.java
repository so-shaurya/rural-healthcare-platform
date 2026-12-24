package org.sih.healthcare.dto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.sih.healthcare.entity.PatientFlow;
public record CreateEncounterRequest(@NotNull PatientFlow patientFlow, @Size(max = 80) String villageId) { }
