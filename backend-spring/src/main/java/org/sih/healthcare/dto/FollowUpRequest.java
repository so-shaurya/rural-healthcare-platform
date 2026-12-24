package org.sih.healthcare.dto;import org.sih.healthcare.entity.FollowUpStatus;public record FollowUpRequest(String outcome,String notes,FollowUpStatus status){}
