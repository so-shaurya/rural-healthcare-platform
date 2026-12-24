package org.sih.healthcare.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "doctor_reviews")
public class DoctorReview extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "encounter_id", nullable = false, unique = true)
    private Encounter encounter;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewer_user_id")
    private User reviewer;
    @Column(nullable = false)
    private boolean reviewed;
    @Column(name = "referral_required", nullable = false)
    private boolean referralRequired;
    @Column(columnDefinition = "text")
    private String notes;
    @Column(name = "reviewed_at", nullable = false)
    private Instant reviewedAt;
    public Encounter getEncounter(){return encounter;} public boolean isReviewed(){return reviewed;} public boolean isReferralRequired(){return referralRequired;} public String getNotes(){return notes;} public User getReviewer(){return reviewer;} public Instant getReviewedAt(){return reviewedAt;}
    public void setEncounter(Encounter v){encounter=v;} public void setReviewer(User v){reviewer=v;} public void setReviewed(boolean v){reviewed=v;} public void setReferralRequired(boolean v){referralRequired=v;} public void setNotes(String v){notes=v;} public void setReviewedAt(Instant v){reviewedAt=v;}
}
