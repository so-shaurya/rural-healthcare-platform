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
@Table(name = "referrals")
public class Referral extends BaseEntity {
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "encounter_id", nullable = false, unique = true)
    private Encounter encounter;
    @Column(name = "payload_json", nullable = false, columnDefinition = "text")
    private String payloadJson;
    @Column(name = "result_json", nullable = false, columnDefinition = "text")
    private String resultJson;
    @Column(name = "selected_facility_id", length = 80)
    private String selectedFacilityId;
    @Column(name = "selected_facility_name", length = 200)
    private String selectedFacilityName;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReferralStatus status = ReferralStatus.RANKED;
    public void setEncounter(Encounter v){encounter=v;}public void setPayloadJson(String v){payloadJson=v;}public void setResultJson(String v){resultJson=v;}public void setSelectedFacilityId(String v){selectedFacilityId=v;}public void setSelectedFacilityName(String v){selectedFacilityName=v;}public void setStatus(ReferralStatus v){status=v;}public Encounter getEncounter(){return encounter;}public String getPayloadJson(){return payloadJson;}public String getResultJson(){return resultJson;}public String getSelectedFacilityId(){return selectedFacilityId;}public String getSelectedFacilityName(){return selectedFacilityName;}public ReferralStatus getStatus(){return status;}
}
