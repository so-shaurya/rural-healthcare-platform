package org.sih.healthcare.dto; import jakarta.validation.constraints.NotEmpty; import java.util.Map; public record TriageRequest(@NotEmpty Map<String,Object> payload){}
