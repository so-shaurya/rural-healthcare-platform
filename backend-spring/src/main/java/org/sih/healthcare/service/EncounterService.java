package org.sih.healthcare.service;
import java.time.Instant;
import java.util.UUID;
import org.sih.healthcare.dto.CreateEncounterRequest;
import org.sih.healthcare.dto.EncounterResponse;
import org.sih.healthcare.entity.CaseStatus;
import org.sih.healthcare.entity.Encounter;
import org.sih.healthcare.entity.Patient;
import org.sih.healthcare.entity.User;
import org.sih.healthcare.exception.EncounterNotFoundException;
import org.sih.healthcare.exception.ResourceNotFoundException;
import org.sih.healthcare.repository.EncounterRepository;
import org.sih.healthcare.repository.PatientRepository;
import org.sih.healthcare.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service public class EncounterService {
 private final EncounterRepository encounters; private final PatientRepository patients; private final UserRepository users;
 public EncounterService(EncounterRepository encounters, PatientRepository patients, UserRepository users) { this.encounters=encounters; this.patients=patients; this.users=users; }
 @Transactional public EncounterResponse create(String externalId, CreateEncounterRequest request, UUID creatorId) {
  Patient patient=patients.findByExternalId(externalId).orElseThrow(()->new ResourceNotFoundException("Patient not found"));
  User creator=users.findById(creatorId).orElseThrow(()->new ResourceNotFoundException("Authenticated user not found"));
  Encounter e=new Encounter(); e.setPatient(patient); e.setCreatedBy(creator); e.setPatientFlow(request.patientFlow()); e.setVillageId(request.villageId()!=null?request.villageId():patient.getVillageId()); e.setArrivalAt(Instant.now()); e.setStatus(CaseStatus.REGISTERED); return response(encounters.save(e)); }
 @Transactional(readOnly=true) public EncounterResponse get(UUID id) { return response(encounters.findById(id).orElseThrow(EncounterNotFoundException::new)); }
 private EncounterResponse response(Encounter e) { return new EncounterResponse(e.getId(),e.getPatient().getExternalId(),e.getPatientFlow(),e.getVillageId(),e.getArrivalAt(),e.getStatus(),e.getCreatedBy().getId(),e.getCreatedAt()); }
}
