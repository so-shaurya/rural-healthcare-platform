package org.sih.healthcare.dto; import java.util.*; import org.sih.healthcare.entity.Criticality; public record TriageResponse(UUID encounterId,Criticality criticality,Map<String,Object> result){}
