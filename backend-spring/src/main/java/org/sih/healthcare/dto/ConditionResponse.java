package org.sih.healthcare.dto;
import java.util.UUID; public record ConditionResponse(UUID encounterId,String symptoms,String suspectedCondition,String pipelineMode,String note){}
