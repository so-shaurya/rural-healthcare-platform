package org.sih.healthcare;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.sih.healthcare.dto.CreatePatientRequest;
import org.sih.healthcare.dto.PatientResponse;
import org.sih.healthcare.repository.PatientRepository;
import org.sih.healthcare.service.PatientService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class SihHealthcareApplicationTests {
    @Autowired
    private PatientService patientService;

    @Autowired
    private PatientRepository patientRepository;

    @Test
    void contextLoads() {
        assertThat(patientService).isNotNull();
    }

    @Test
    void createsAndReadsPatientThroughServiceAndRepository() {
        PatientResponse created = patientService.create(
                new CreatePatientRequest("TEST-PATIENT-001", "Test Patient", 30, "FEMALE", "9999999999", "VIL151"));

        assertThat(created.id()).isNotNull();
        assertThat(patientRepository.findByExternalId("TEST-PATIENT-001")).isPresent();
        assertThat(patientService.get("TEST-PATIENT-001").fullName()).isEqualTo("Test Patient");
    }
}
