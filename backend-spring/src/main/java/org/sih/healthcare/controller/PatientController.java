package org.sih.healthcare.controller;

import jakarta.validation.Valid;
import org.sih.healthcare.dto.CreatePatientRequest;
import org.sih.healthcare.dto.PatientResponse;
import org.sih.healthcare.service.PatientService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

@RestController
@RequestMapping("/api/v1/patients")
public class PatientController {
    private final PatientService patientService;

    public PatientController(PatientService patientService) { this.patientService = patientService; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PatientResponse create(@Valid @RequestBody CreatePatientRequest request) {
        return patientService.create(request);
    }

    @GetMapping("/{externalId}")
    public PatientResponse get(@PathVariable String externalId) { return patientService.get(externalId); }
}
