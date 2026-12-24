package org.sih.healthcare.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.UUID;
import org.sih.healthcare.dto.*;
import org.sih.healthcare.dto.WorkflowDtos.*;
import org.sih.healthcare.entity.*;
import org.sih.healthcare.exception.EncounterNotFoundException;
import org.sih.healthcare.exception.ResourceNotFoundException;
import org.sih.healthcare.repository.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class OperationsQueryService {
    private final PatientRepository patients; private final EncounterRepository encounters; private final TriageResultRepository triage;
    private final ConditionResultRepository conditions; private final DoctorReviewRepository reviews; private final ReferralRepository referrals;
    private final SpecialCaseRepository specialCases; private final TreatmentRepository treatments; private final FollowUpRepository followUps;
    private final ObjectMapper json;
    public OperationsQueryService(PatientRepository patients, EncounterRepository encounters, TriageResultRepository triage, ConditionResultRepository conditions, DoctorReviewRepository reviews, ReferralRepository referrals, SpecialCaseRepository specialCases, TreatmentRepository treatments, FollowUpRepository followUps, ObjectMapper json) { this.patients=patients;this.encounters=encounters;this.triage=triage;this.conditions=conditions;this.reviews=reviews;this.referrals=referrals;this.specialCases=specialCases;this.treatments=treatments;this.followUps=followUps;this.json=json; }

    public PageResponse<PatientResponse> patients(String search, Pageable pageable) { Page<Patient> page = (search == null || search.isBlank()) ? patients.findAll(pageable) : patients.findByExternalIdContainingIgnoreCaseOrFullNameContainingIgnoreCase(search.trim(), search.trim(), pageable); return PageResponse.from(page.map(this::patient)); }
    public PageResponse<EncounterResponse> encounters(PatientFlow flow, CaseStatus status, Pageable pageable) { Page<Encounter> page = flow != null && status != null ? encounters.findByPatientFlowAndStatus(flow,status,pageable) : flow != null ? encounters.findByPatientFlow(flow,pageable) : status != null ? encounters.findByStatus(status,pageable) : encounters.findAll(pageable); return PageResponse.from(page.map(this::encounter)); }
    public PageResponse<EncounterResponse> awaitingTriage(Pageable pageable) { return PageResponse.from(encounters.findByPatientFlowAndStatus(PatientFlow.NORMAL, CaseStatus.REGISTERED, pageable).map(this::encounter)); }
    public PageResponse<EncounterResponse> awaitingCondition(Pageable pageable) { return PageResponse.from(encounters.findAwaitingCondition(pageable).map(this::encounter)); }
    public PageResponse<EncounterResponse> awaitingDoctorReview(Pageable pageable) { return PageResponse.from(encounters.findAwaitingDoctorReview(pageable).map(this::encounter)); }
    public PageResponse<EncounterResponse> awaitingReferral(Pageable pageable) { return PageResponse.from(encounters.findAwaitingReferral(pageable).map(this::encounter)); }
    public EncounterDetailResponse detail(UUID id) { Encounter e=encounters.findById(id).orElseThrow(EncounterNotFoundException::new); return new EncounterDetailResponse(encounter(e), patient(e.getPatient()), triage.findByEncounterId(id).map(this::triage).orElse(null), conditions.findByEncounterId(id).map(c->new ConditionResponse(id,c.getSymptoms(),c.getSuspectedCondition(),c.getPipelineMode(),c.getResultJson())).orElse(null), reviews.findByEncounterId(id).map(this::review).orElse(null), referrals.findByEncounterId(id).map(this::referral).orElse(null), specialCases.findByEncounterId(id).map(this::special).orElse(null), treatments.findByEncounterIdOrderByCreatedAtAsc(id).stream().map(this::treatment).toList(), followUps.findByEncounterIdOrderByCreatedAtAsc(id).stream().map(this::followUp).toList()); }
    public TriageResultResponse triage(UUID id) { return triage.findByEncounterId(id).map(this::triage).orElseThrow(()->new ResourceNotFoundException("Triage result not found")); }
    public DoctorReviewDetailResponse review(UUID id) { return reviews.findByEncounterId(id).map(this::review).orElseThrow(()->new ResourceNotFoundException("Doctor review not found")); }
    public ReferralDetailResponse referral(UUID id) { return referrals.findByEncounterId(id).map(this::referral).orElseThrow(()->new ResourceNotFoundException("Referral not found")); }
    public List<TreatmentResponse> treatments(UUID id) { requireEncounter(id); return treatments.findByEncounterIdOrderByCreatedAtAsc(id).stream().map(this::treatment).toList(); }
    public List<FollowUpResponse> followUps(UUID id) { requireEncounter(id); return followUps.findByEncounterIdOrderByCreatedAtAsc(id).stream().map(this::followUp).toList(); }
    public DashboardSummaryResponse dashboard(String role) { long normalRegistered=encounters.countByPatientFlowAndStatus(PatientFlow.NORMAL,CaseStatus.REGISTERED); return new DashboardSummaryResponse(role, patients.count(), encounters.count(), normalRegistered, normalRegistered, countPage(encounters.findAwaitingCondition(PageRequest.of(0,1))), countPage(encounters.findAwaitingDoctorReview(PageRequest.of(0,1))), countPage(encounters.findAwaitingReferral(PageRequest.of(0,1))), specialCases.countByQueueStatus("WAITING"), encounters.countByStatus(CaseStatus.IN_TREATMENT), encounters.countByStatus(CaseStatus.CLOSED)); }
    private long countPage(Page<?> page){return page.getTotalElements();}
    private void requireEncounter(UUID id){if(!encounters.existsById(id))throw new EncounterNotFoundException();}
    private PatientResponse patient(Patient p){return new PatientResponse(p.getId(),p.getExternalId(),p.getFullName(),p.getAge(),p.getSex(),p.getPhone(),p.getVillageId(),p.getCreatedAt(),p.getUpdatedAt());}
    private EncounterResponse encounter(Encounter e){return new EncounterResponse(e.getId(),e.getPatient().getExternalId(),e.getPatientFlow(),e.getVillageId(),e.getArrivalAt(),e.getStatus(),e.getCreatedBy().getId(),e.getCreatedAt());}
    private TriageResultResponse triage(TriageResult t){return new TriageResultResponse(t.getId(),t.getEncounter().getId(),t.getCriticality(),parse(t.getInputJson()),parse(t.getResultJson()),t.getCreatedAt());}
    private DoctorReviewDetailResponse review(DoctorReview d){return new DoctorReviewDetailResponse(d.getId(),d.getEncounter().getId(),d.isReviewed(),d.isReferralRequired(),d.getReviewer()==null?null:d.getReviewer().getId(),d.getReviewer()==null?null:d.getReviewer().getDisplayName(),d.getNotes(),d.getReviewedAt());}
    private ReferralDetailResponse referral(Referral r){return new ReferralDetailResponse(r.getId(),r.getEncounter().getId(),r.getStatus(),parse(r.getPayloadJson()),parse(r.getResultJson()),r.getSelectedFacilityId(),r.getSelectedFacilityName(),r.getCreatedAt());}
    private SpecialCaseDetailResponse special(SpecialCase s){return new SpecialCaseDetailResponse(s.getId(),s.getEncounter().getId(),s.isPregnant(),s.isHasOtherDisease(),s.isPrivateDisease(),s.getDiseaseDetails(),s.getPrivateDiseaseDetails(),s.getPriority(),s.getPriorityLabel(),s.getSpecialistRoute(),s.getQueueStatus(),s.getCreatedAt());}
    private TreatmentResponse treatment(Treatment t){return new TreatmentResponse(t.getId(),t.getEncounter().getId(),t.getClinician()==null?null:t.getClinician().getId(),t.getClinician()==null?null:t.getClinician().getDisplayName(),t.getNotes(),t.getCreatedAt());}
    private FollowUpResponse followUp(FollowUp f){return new FollowUpResponse(f.getId(),f.getEncounter().getId(),f.getScheduledFor(),f.getOutcome(),f.getNotes(),f.getStatus(),f.getCreatedAt());}
    private JsonNode parse(String value){try{return value==null?null:json.readTree(value);}catch(Exception e){throw new IllegalStateException("Stored clinical JSON is invalid",e);}}
}
