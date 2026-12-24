package org.sih.healthcare.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "treatments")
public class Treatment extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "encounter_id", nullable = false)
    private Encounter encounter;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "clinician_user_id")
    private User clinician;
    @Column(nullable = false, columnDefinition = "text")
    private String notes;
    public void setEncounter(Encounter v){encounter=v;}public void setClinician(User v){clinician=v;}public void setNotes(String v){notes=v;} public Encounter getEncounter(){return encounter;} public User getClinician(){return clinician;} public String getNotes(){return notes;}
}
