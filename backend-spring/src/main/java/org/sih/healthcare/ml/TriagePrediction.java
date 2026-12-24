package org.sih.healthcare.ml;
import java.util.Map;
public record TriagePrediction(String finalClass, Map<String,Object> result) { }
