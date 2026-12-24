package org.sih.healthcare.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "special_cases")
public class SpecialCase extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "encounter_id", nullable = false, unique = true)
    private Encounter encounter;
    @Column(name = "is_pregnant", nullable = false)
    private boolean pregnant;
    @Column(name = "has_other_disease", nullable = false)
    private boolean hasOtherDisease;
    @Column(name = "private_disease", nullable = false)
    private boolean privateDisease;
    @Column(name = "disease_details", columnDefinition = "text")
    private String diseaseDetails;
    @Column(name = "private_disease_details", columnDefinition = "text")
    private String privateDiseaseDetails;
    @Column(nullable = false)
    private int priority;
    @Column(name = "priority_label", nullable = false, length = 80)
    private String priorityLabel;
    @Column(name = "specialist_route", nullable = false, length = 240)
    private String specialistRoute;
    @Column(name = "queue_status", nullable = false, length = 40)
    private String queueStatus;
    public Encounter getEncounter() { return encounter; }
    public boolean isPregnant() { return pregnant; }
    public boolean isHasOtherDisease() { return hasOtherDisease; }
    public boolean isPrivateDisease() { return privateDisease; }
    public String getDiseaseDetails() { return diseaseDetails; }
    public String getPrivateDiseaseDetails() { return privateDiseaseDetails; }
    public int getPriority() { return priority; }
    public String getPriorityLabel() { return priorityLabel; }
    public String getSpecialistRoute() { return specialistRoute; }
    public String getQueueStatus() { return queueStatus; }
    public void setEncounter(Encounter encounter) { this.encounter = encounter; }
    public void setPregnant(boolean pregnant) { this.pregnant = pregnant; }
    public void setHasOtherDisease(boolean hasOtherDisease) { this.hasOtherDisease = hasOtherDisease; }
    public void setPrivateDisease(boolean privateDisease) { this.privateDisease = privateDisease; }
    public void setDiseaseDetails(String diseaseDetails) { this.diseaseDetails = diseaseDetails; }
    public void setPrivateDiseaseDetails(String privateDiseaseDetails) { this.privateDiseaseDetails = privateDiseaseDetails; }
    public void setPriority(int priority) { this.priority = priority; }
    public void setPriorityLabel(String priorityLabel) { this.priorityLabel = priorityLabel; }
    public void setSpecialistRoute(String specialistRoute) { this.specialistRoute = specialistRoute; }
    public void setQueueStatus(String queueStatus) { this.queueStatus = queueStatus; }
}
