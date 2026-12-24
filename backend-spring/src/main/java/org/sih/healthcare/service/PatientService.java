package org.sih.healthcare.service;

import org.sih.healthcare.dto.CreatePatientRequest;
import org.sih.healthcare.dto.PatientResponse;
import org.sih.healthcare.entity.Patient;
import org.sih.healthcare.exception.ResourceNotFoundException;
import org.sih.healthcare.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PatientService {
    private final PatientRepository patientRepository;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    @Transactional
    public PatientResponse create(CreatePatientRequest request) {
        if (patientRepository.findByExternalId(request.externalId()).isPresent()) {
            throw new IllegalArgumentException("A patient with this externalId already exists");
        }
        Patient patient = new Patient();
        patient.setExternalId(request.externalId());
        patient.setFullName(request.fullName());
        patient.setAge(request.age());
        patient.setSex(request.sex());
        patient.setPhone(request.phone());
        patient.setVillageId(request.villageId());
        return toResponse(patientRepository.save(patient));
    }

    @Transactional(readOnly = true)
    public PatientResponse get(String externalId) {
        Patient patient = patientRepository.findByExternalId(externalId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found"));
        return toResponse(patient);
    }

    private PatientResponse toResponse(Patient patient) {
        return new PatientResponse(patient.getId(), patient.getExternalId(), patient.getFullName(), patient.getAge(),
                patient.getSex(), patient.getPhone(), patient.getVillageId(), patient.getCreatedAt(), patient.getUpdatedAt());
    }
}
