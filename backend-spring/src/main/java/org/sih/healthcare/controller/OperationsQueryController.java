package org.sih.healthcare.controller;
import java.util.*;
import org.sih.healthcare.dto.*;
import org.sih.healthcare.dto.WorkflowDtos.*;
import org.sih.healthcare.entity.*;
import org.sih.healthcare.service.OperationsQueryService;
import org.sih.healthcare.security.AuthenticatedUser;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1") public class OperationsQueryController {
 private final OperationsQueryService service; public OperationsQueryController(OperationsQueryService service){this.service=service;}
 @GetMapping("/patients") public PageResponse<PatientResponse> patients(@RequestParam(required=false) String search,@PageableDefault(size=20,sort="createdAt",direction=Sort.Direction.DESC) Pageable pageable){return service.patients(search,pageable);}
 @GetMapping("/encounters") public PageResponse<EncounterResponse> encounters(@RequestParam(required=false) PatientFlow flow,@RequestParam(required=false) CaseStatus status,@PageableDefault(size=20,sort="arrivalAt",direction=Sort.Direction.DESC) Pageable pageable){return service.encounters(flow,status,pageable);}
 @GetMapping("/encounters/{id}/detail") public EncounterDetailResponse detail(@PathVariable UUID id){return service.detail(id);}
 @GetMapping("/worklists/triage") public PageResponse<EncounterResponse> triage(@PageableDefault(size=20,sort="arrivalAt") Pageable pageable){return service.awaitingTriage(pageable);}
 @GetMapping("/worklists/condition") public PageResponse<EncounterResponse> condition(@PageableDefault(size=20,sort="arrivalAt") Pageable pageable){return service.awaitingCondition(pageable);}
 @GetMapping("/worklists/doctor-review") public PageResponse<EncounterResponse> review(@PageableDefault(size=20,sort="arrivalAt") Pageable pageable){return service.awaitingDoctorReview(pageable);}
 @GetMapping("/worklists/referral") public PageResponse<EncounterResponse> referral(@PageableDefault(size=20,sort="arrivalAt") Pageable pageable){return service.awaitingReferral(pageable);}
 @GetMapping("/encounters/{id}/triage-result") public TriageResultResponse triageResult(@PathVariable UUID id){return service.triage(id);}
 @GetMapping("/encounters/{id}/doctor-review") public DoctorReviewDetailResponse doctorReview(@PathVariable UUID id){return service.review(id);}
 @GetMapping("/encounters/{id}/referral") public ReferralDetailResponse referralDetail(@PathVariable UUID id){return service.referral(id);}
 @GetMapping("/encounters/{id}/treatments") public List<TreatmentResponse> treatments(@PathVariable UUID id){return service.treatments(id);}
 @GetMapping("/encounters/{id}/followups") public List<FollowUpResponse> followUps(@PathVariable UUID id){return service.followUps(id);}
 @GetMapping("/dashboard") public DashboardSummaryResponse dashboard(Authentication authentication){AuthenticatedUser user=(AuthenticatedUser)authentication.getPrincipal(); return service.dashboard(user.getAuthorities().iterator().next().getAuthority().replace("ROLE_", ""));}
}
