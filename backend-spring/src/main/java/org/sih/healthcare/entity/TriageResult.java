package org.sih.healthcare.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "triage_results")
public class TriageResult extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "encounter_id", nullable = false, unique = true)
    private Encounter encounter;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Criticality criticality;
    @Column(name = "input_json", nullable = false, columnDefinition = "text")
    private String inputJson;
    @Column(name = "result_json", nullable = false, columnDefinition = "text")
    private String resultJson;
    public void setEncounter(Encounter v){encounter=v;} public void setCriticality(Criticality v){criticality=v;} public void setInputJson(String v){inputJson=v;} public void setResultJson(String v){resultJson=v;}
    public Encounter getEncounter(){return encounter;} public Criticality getCriticality(){return criticality;} public String getInputJson(){return inputJson;} public String getResultJson(){return resultJson;}
}
