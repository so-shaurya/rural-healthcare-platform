package org.sih.healthcare.ml;

/** Future service-layer boundary for the frozen referral engine. No ranking logic exists in Java yet. */
public interface ReferralAdapter { java.util.Map<String,Object> recommend(java.util.Map<String,Object> payload, int topK); }
