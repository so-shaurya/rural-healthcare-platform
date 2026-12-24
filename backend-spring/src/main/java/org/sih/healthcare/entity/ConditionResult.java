package org.sih.healthcare.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "condition_results")
public class ConditionResult extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "encounter_id", nullable = false, unique = true)
    private Encounter encounter;
    @Column(nullable = false, columnDefinition = "text")
    private String symptoms;
    @Column(name = "suspected_condition", nullable = false, length = 160)
    private String suspectedCondition;
    @Column(name = "pipeline_mode", nullable = false, length = 80)
    private String pipelineMode;
    @Column(name = "result_json", columnDefinition = "text")
    private String resultJson;
    public Encounter getEncounter(){return encounter;} public String getSymptoms(){return symptoms;} public String getSuspectedCondition(){return suspectedCondition;} public String getPipelineMode(){return pipelineMode;} public String getResultJson(){return resultJson;}
    public void setEncounter(Encounter v){encounter=v;} public void setSymptoms(String v){symptoms=v;} public void setSuspectedCondition(String v){suspectedCondition=v;} public void setPipelineMode(String v){pipelineMode=v;} public void setResultJson(String v){resultJson=v;}
}
