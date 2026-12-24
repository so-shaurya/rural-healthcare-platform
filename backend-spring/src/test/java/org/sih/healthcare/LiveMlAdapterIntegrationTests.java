package org.sih.healthcare;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.sih.healthcare.config.MlProperties;
import org.sih.healthcare.ml.HttpReferralAdapter;
import org.sih.healthcare.ml.HttpTriageAdapter;

/** Opt-in live contract test; requires local wrappers at ports 8000 and 8002. */
@EnabledIfSystemProperty(named = "liveMl", matches = "true")
class LiveMlAdapterIntegrationTests {
    private final MlProperties properties = new MlProperties("http://127.0.0.1:8000", "http://127.0.0.1:8002", "", 2000, 60000);

    @Test
    void springAdaptersCallFrozenWrapperContracts() {
        var triage = new HttpTriageAdapter(properties).predict(Map.of(
                "AGE", 31, "SEX", 1, "TEMPF", 98.6, "PULSE", 82, "RESPR", 16,
                "BPSYS", 120, "BPDIAS", 80, "POPCT", 98, "PAINSCALE", 2, "TOTCHRON", 0));
        assertThat(triage.finalClass()).isIn("RED", "YELLOW", "GREEN");

        Map<String, Object> referral = new HttpReferralAdapter(properties).recommend(Map.of(
                "patient_id", "LIVE-TEST", "patient_flow", "NORMAL", "doctor_reviewed", true,
                "referral_required", true, "criticality", "RED", "suspected_condition", "Suspected heart attack",
                "patient_location", Map.of("village_id", "VIL001"), "arrival_datetime", "2026-08-26T14:00:00"), 3);
        assertThat(referral).containsKey("recommended_facility");
    }
}
