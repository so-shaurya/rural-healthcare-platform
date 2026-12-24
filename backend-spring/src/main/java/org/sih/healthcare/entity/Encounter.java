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
@Table(name = "encounters")
public class Encounter extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_user_id", nullable = false)
    private User createdBy;
    @Enumerated(EnumType.STRING)
    @Column(name = "patient_flow", nullable = false, length = 20)
    private PatientFlow patientFlow;
    @Column(name = "village_id", length = 80)
    private String villageId;
    @Column(name = "arrival_at", nullable = false)
    private Instant arrivalAt;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CaseStatus status = CaseStatus.REGISTERED;
    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public PatientFlow getPatientFlow() { return patientFlow; }
    public void setPatientFlow(PatientFlow patientFlow) { this.patientFlow = patientFlow; }
    public String getVillageId() { return villageId; }
    public void setVillageId(String villageId) { this.villageId = villageId; }
    public Instant getArrivalAt() { return arrivalAt; }
    public void setArrivalAt(Instant arrivalAt) { this.arrivalAt = arrivalAt; }
    public CaseStatus getStatus() { return status; }
    public void setStatus(CaseStatus status) { this.status = status; }
}
