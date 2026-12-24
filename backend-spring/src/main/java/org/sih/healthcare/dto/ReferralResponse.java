package org.sih.healthcare.dto;import java.util.*;public record ReferralResponse(UUID encounterId,Map<String,Object> mergedPayload,Map<String,Object> referralResult){}
