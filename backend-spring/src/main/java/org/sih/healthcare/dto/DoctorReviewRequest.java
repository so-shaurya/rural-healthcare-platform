package org.sih.healthcare.dto; import jakarta.validation.constraints.Size; public record DoctorReviewRequest(Boolean reviewed,Boolean referralRequired,@Size(max=10000) String notes){}
