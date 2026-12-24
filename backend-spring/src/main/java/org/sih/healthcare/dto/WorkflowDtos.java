package org.sih.healthcare.dto;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.sih.healthcare.entity.*;

/** Read-only API models; JPA entities never leave the service layer. */
public final class WorkflowDtos {
    private WorkflowDtos() { }
    public record TriageResultResponse(UUID id, UUID encounterId, Criticality criticality, JsonNode input, JsonNode result, Instant createdAt) { }
    public record DoctorReviewDetailResponse(UUID id, UUID encounterId, boolean reviewed, boolean referralRequired, UUID reviewerUserId, String reviewerName, String notes, Instant reviewedAt) { }
    public record ReferralDetailResponse(UUID id, UUID encounterId, ReferralStatus status, JsonNode payload, JsonNode result, String selectedFacilityId, String selectedFacilityName, Instant createdAt) { }
    public record TreatmentResponse(UUID id, UUID encounterId, UUID clinicianUserId, String clinicianName, String notes, Instant createdAt) { }
    public record FollowUpResponse(UUID id, UUID encounterId, Instant scheduledFor, String outcome, String notes, FollowUpStatus status, Instant createdAt) { }
    public record SpecialCaseDetailResponse(UUID id, UUID encounterId, boolean pregnant, boolean hasOtherDisease, boolean privateDisease, String diseaseDetails, String privateDiseaseDetails, int priority, String priorityLabel, String specialistRoute, String queueStatus, Instant createdAt) { }
    public record EncounterDetailResponse(EncounterResponse encounter, PatientResponse patient, TriageResultResponse triage, ConditionResponse condition, DoctorReviewDetailResponse doctorReview, ReferralDetailResponse referral, SpecialCaseDetailResponse specialCase, List<TreatmentResponse> treatments, List<FollowUpResponse> followUps) { }
    public record DashboardSummaryResponse(String role, long patients, long encounters, long registered, long awaitingTriage, long awaitingCondition, long awaitingDoctorReview, long awaitingReferral, long specialQueue, long activeTreatment, long closed) { }
    public record UserAdminResponse(UUID id, String name, String email, Role role, boolean enabled, Instant createdAt, Instant updatedAt) { }
}
