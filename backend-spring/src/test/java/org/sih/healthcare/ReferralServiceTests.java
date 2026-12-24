package org.sih.healthcare;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.sih.healthcare.dto.ConfirmReferralRequest;
import org.sih.healthcare.entity.*;
import org.sih.healthcare.exception.EncounterNotFoundException;
import org.sih.healthcare.ml.ReferralAdapter;
import org.sih.healthcare.repository.*;
import org.sih.healthcare.service.ReferralService;

class ReferralServiceTests {
    private EncounterRepository encounters = mock(EncounterRepository.class);
    private TriageResultRepository triage = mock(TriageResultRepository.class);
    private ConditionResultRepository conditions = mock(ConditionResultRepository.class);
    private DoctorReviewRepository reviews = mock(DoctorReviewRepository.class);
    private ReferralRepository referrals = mock(ReferralRepository.class);
    private ReferralAdapter adapter = mock(ReferralAdapter.class);
    private ReferralService service;
    private UUID encounterId;
    private Encounter encounter;

    @BeforeEach
    void setup() {
        service = new ReferralService(encounters, triage, conditions, reviews, referrals, adapter, new ObjectMapper());
        encounterId = UUID.randomUUID();
        Patient patient = new Patient(); patient.setExternalId("PAT-1");
        encounter = new Encounter(); encounter.setPatient(patient); encounter.setPatientFlow(PatientFlow.NORMAL);
        encounter.setVillageId("VIL151"); encounter.setArrivalAt(Instant.parse("2026-01-01T10:00:00Z"));
        when(encounters.findById(encounterId)).thenReturn(Optional.of(encounter));
    }

    @Test
    void ranksPersistentlyOnlyAfterCanonicalPrerequisitesAndTransitions() {
        TriageResult tr = new TriageResult(); tr.setCriticality(Criticality.YELLOW);
        ConditionResult condition = new ConditionResult(); condition.setSuspectedCondition("Fracture");
        DoctorReview review = new DoctorReview(); review.setReviewed(true); review.setReferralRequired(true);
        when(triage.findByEncounterId(encounterId)).thenReturn(Optional.of(tr));
        when(conditions.findByEncounterId(encounterId)).thenReturn(Optional.of(condition));
        when(reviews.findByEncounterId(encounterId)).thenReturn(Optional.of(review));
        when(referrals.findByEncounterId(encounterId)).thenReturn(Optional.empty());
        when(adapter.recommend(anyMap(), eq(3))).thenReturn(Map.of("recommended_facility", Map.of("facility_id", "F1", "facility_name", "Hospital")));

        service.rank(encounterId);

        verify(adapter).recommend(argThat(payload -> "YELLOW".equals(payload.get("criticality"))
                && "Fracture".equals(payload.get("suspected_condition"))), eq(3));
        verify(referrals).save(any(Referral.class));
        assertThat(encounter.getStatus()).isEqualTo(CaseStatus.REFERRAL_RANKED);
    }

    @Test
    void rejectsMissingPrerequisitesSpecialAndNonReferralReviewsBeforeCallingAdapter() {
        assertThatThrownBy(() -> service.rank(encounterId)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(adapter);
        encounter.setPatientFlow(PatientFlow.SPECIAL);
        assertThatThrownBy(() -> service.rank(encounterId)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(adapter);
        when(encounters.findById(encounterId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.rank(encounterId)).isInstanceOf(EncounterNotFoundException.class);
    }

    @Test
    void confirmationAllowsOnlyReturnedRecommendationOrAlternative() {
        Referral referral = new Referral(); referral.setStatus(ReferralStatus.RANKED);
        referral.setResultJson("{\"recommended_facility\":{\"facility_id\":\"F1\",\"facility_name\":\"Hospital\"},\"alternatives\":[{\"facility_id\":\"F2\",\"facility_name\":\"Clinic\"}]}");
        when(referrals.findByEncounterId(encounterId)).thenReturn(Optional.of(referral));

        Map<String, Object> response = service.confirm(encounterId, new ConfirmReferralRequest("F2"));
        assertThat(response.get("status")).isEqualTo("CONFIRMED");
        assertThat(referral.getStatus()).isEqualTo(ReferralStatus.CONFIRMED);
        assertThat(encounter.getStatus()).isEqualTo(CaseStatus.REFERRAL_CONFIRMED);

        referral.setStatus(ReferralStatus.RANKED);
        assertThatThrownBy(() -> service.confirm(encounterId, new ConfirmReferralRequest("ARBITRARY")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
