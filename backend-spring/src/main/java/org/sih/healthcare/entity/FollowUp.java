package org.sih.healthcare.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "followups")
public class FollowUp extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "encounter_id", nullable = false)
    private Encounter encounter;
    private Instant scheduledFor;
    @Column(columnDefinition = "text")
    private String outcome;
    @Column(columnDefinition = "text")
    private String notes;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FollowUpStatus status = FollowUpStatus.OPEN;
    public void setEncounter(Encounter v){encounter=v;}public void setScheduledFor(Instant v){scheduledFor=v;}public void setOutcome(String v){outcome=v;}public void setNotes(String v){notes=v;}public void setStatus(FollowUpStatus v){status=v;} public Encounter getEncounter(){return encounter;} public Instant getScheduledFor(){return scheduledFor;} public String getOutcome(){return outcome;} public String getNotes(){return notes;} public FollowUpStatus getStatus(){return status;}
}
