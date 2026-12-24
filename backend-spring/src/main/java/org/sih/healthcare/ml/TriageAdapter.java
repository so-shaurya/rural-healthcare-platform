package org.sih.healthcare.ml;

/** Future service-layer boundary for the frozen triage engine. No ML logic exists in Java yet. */
public interface TriageAdapter { TriagePrediction predict(java.util.Map<String,Object> payload); }
