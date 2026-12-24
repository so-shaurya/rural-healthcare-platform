package org.sih.healthcare.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.sih.healthcare.dto.SpecialCaseRequest;
import org.sih.healthcare.dto.SpecialCaseResponse;
import org.sih.healthcare.dto.SpecialQueueItemResponse;
import org.sih.healthcare.entity.CaseStatus;
import org.sih.healthcare.entity.Encounter;
import org.sih.healthcare.entity.PatientFlow;
import org.sih.healthcare.entity.SpecialCase;
import org.sih.healthcare.exception.EncounterNotFoundException;
import org.sih.healthcare.repository.EncounterRepository;
import org.sih.healthcare.repository.SpecialCaseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SpecialCaseService {
    private final EncounterRepository encounters;
    private final SpecialCaseRepository specialCases;

    public SpecialCaseService(EncounterRepository encounters, SpecialCaseRepository specialCases) {
        this.encounters = encounters;
        this.specialCases = specialCases;
    }

    @Transactional
    public SpecialCaseResponse classify(UUID encounterId, SpecialCaseRequest request) {
        Encounter encounter = encounters.findById(encounterId).orElseThrow(EncounterNotFoundException::new);
        if (encounter.getPatientFlow() != PatientFlow.SPECIAL) {
            throw new IllegalArgumentException("This endpoint is only for SPECIAL patients");
        }
        if (request.pregnant() && !"FEMALE".equals(encounter.getPatient().getSex())) {
            throw new IllegalArgumentException("Pregnancy priority categories require sex=FEMALE");
        }

        Priority priority = determinePriority(request);
        SpecialCase specialCase = specialCases.findByEncounterId(encounterId).orElseGet(SpecialCase::new);
        specialCase.setEncounter(encounter);
        specialCase.setPregnant(request.pregnant());
        specialCase.setHasOtherDisease(request.hasOtherDisease());
        specialCase.setPrivateDisease(request.privateDisease());
        specialCase.setDiseaseDetails(trim(request.diseaseDetails()));
        specialCase.setPrivateDiseaseDetails(trim(request.privateDiseaseDetails()));
        specialCase.setPriority(priority.value());
        specialCase.setPriorityLabel(priority.label());
        specialCase.setSpecialistRoute(priority.route());
        specialCase.setQueueStatus("WAITING");
        specialCases.save(specialCase);
        encounter.setStatus(CaseStatus.SPECIAL_QUEUED);
        return response(encounterId, specialCase);
    }

    @Transactional(readOnly = true)
    public Map<String, List<SpecialQueueItemResponse>> queue() {
        List<SpecialQueueItemResponse> queue = specialCases
                .findByQueueStatusOrderByPriorityAscEncounterArrivalAtAscCreatedAtAsc("WAITING")
                .stream().map(s -> new SpecialQueueItemResponse(s.getEncounter().getId(),
                        s.getEncounter().getPatient().getExternalId(), s.getEncounter().getPatient().getSex(),
                        s.getEncounter().getArrivalAt(), s.getPriority(), s.getPriorityLabel(),
                        s.getSpecialistRoute(), s.getQueueStatus())).toList();
        return Map.of("queue", queue);
    }

    private Priority determinePriority(SpecialCaseRequest request) {
        if (request.pregnant() && (request.hasOtherDisease() || request.privateDisease())) {
            return Priority.P1;
        }
        if (request.pregnant()) return Priority.P2;
        if (request.privateDisease()) return Priority.P3;
        throw new IllegalArgumentException("SPECIAL patient must match P1, P2, or P3 criteria");
    }

    private SpecialCaseResponse response(UUID encounterId, SpecialCase specialCase) {
        return new SpecialCaseResponse(encounterId, specialCase.getPriority(), specialCase.getPriorityLabel(),
                specialCase.getSpecialistRoute(), specialCase.getQueueStatus());
    }

    private String trim(String value) { return value == null ? "" : value.trim(); }

    private enum Priority {
        P1(1, "P1 — Pregnant + disease", "Gynaecologist/Obstetrician + relevant disease specialist"),
        P2(2, "P2 — Pregnant only", "Gynaecologist/Obstetrician"),
        P3(3, "P3 — Private/sensitive disease", "Appropriate private-disease specialist");
        private final int value;
        private final String label;
        private final String route;
        Priority(int value, String label, String route) { this.value = value; this.label = label; this.route = route; }
        int value() { return value; }
        String label() { return label; }
        String route() { return route; }
    }
}
