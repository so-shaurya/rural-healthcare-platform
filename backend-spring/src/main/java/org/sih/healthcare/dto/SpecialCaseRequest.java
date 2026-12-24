package org.sih.healthcare.dto;

/** Canonical special-case inputs; priority is deliberately calculated server-side. */
public record SpecialCaseRequest(
        boolean pregnant,
        boolean hasOtherDisease,
        boolean privateDisease,
        String diseaseDetails,
        String privateDiseaseDetails) { }
