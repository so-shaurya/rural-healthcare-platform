package org.sih.healthcare;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.sih.healthcare.repository.UserRepository;
import org.sih.healthcare.repository.EncounterRepository;
import org.sih.healthcare.repository.TriageResultRepository;
import org.sih.healthcare.repository.ConditionResultRepository;
import org.sih.healthcare.entity.TriageResult;
import org.sih.healthcare.entity.ConditionResult;
import org.sih.healthcare.entity.Criticality;
import org.sih.healthcare.entity.User;
import org.sih.healthcare.entity.Role;
import org.sih.healthcare.repository.TreatmentRepository;
import org.sih.healthcare.repository.FollowUpRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@SpringBootTest
@AutoConfigureMockMvc
class AuthenticationIntegrationTests {
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository users;
    @Autowired private EncounterRepository encounters;
    @Autowired private TriageResultRepository triageResults;
    @Autowired private ConditionResultRepository conditionResults;
    @Autowired private TreatmentRepository treatments;
    @Autowired private FollowUpRepository followUps;

    @Test
    void registersWithBcryptHashRejectsDuplicateAndReturnsJwt() throws Exception {
        String email = email("asha");
        MvcResult result = register(email, "ASHA", "very-secure-password").andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty()).andExpect(jsonPath("$.user.role").value("ASHA")).andReturn();
        assertThat(users.findByUsernameIgnoreCase(email)).get().extracting(user -> user.getPasswordHash())
                .isNotEqualTo("very-secure-password").asString().startsWith("$2");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json("Duplicate", email, "very-secure-password", "ASHA")))
                .andExpect(status().isBadRequest());
        assertThat(token(result)).isNotBlank();
    }

    @Test
    void registersDoctorAndRejectsPublicAdminRegistration() throws Exception {
        register(email("new-doctor"), "DOCTOR", "very-secure-password")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.user.role").value("DOCTOR"));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(json("Administrator", email("admin"), "very-secure-password", "ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginMeAndRealJwtFilterWork() throws Exception {
        String email = email("doctor"); register(email, "DOCTOR", "very-secure-password");
        MvcResult login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"very-secure-password\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.tokenType").value("Bearer")).andReturn();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token(login)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email)).andExpect(jsonPath("$.role").value("DOCTOR"));
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void patientEndpointsRejectAnonymousAllowAshaAndForbidDoctorCreation() throws Exception {
        mvc.perform(post("/api/v1/patients").contentType(MediaType.APPLICATION_JSON).content(patient("PAT-ANON"))).andExpect(status().isUnauthorized());
        String asha = email("patient-asha"); String ashaToken = token(register(asha, "ASHA", "very-secure-password").andReturn());
        mvc.perform(post("/api/v1/patients").header("Authorization", "Bearer " + ashaToken).contentType(MediaType.APPLICATION_JSON)
                        .content(patient("PAT-" + UUID.randomUUID())))
                .andExpect(status().isCreated());
        String doctor = email("patient-doctor"); String doctorToken = token(register(doctor, "DOCTOR", "very-secure-password").andReturn());
        mvc.perform(post("/api/v1/patients").header("Authorization", "Bearer " + doctorToken).contentType(MediaType.APPLICATION_JSON)
                        .content(patient("PAT-" + UUID.randomUUID())))
                .andExpect(status().isForbidden());
    }

    @Test
    void ashaCreatesEncounterFromJwtAndDoctorCanReadIt() throws Exception {
        String ashaToken = token(register(email("encounter-asha"), "ASHA", "very-secure-password").andReturn());
        String patientId = "PAT-" + UUID.randomUUID();
        mvc.perform(post("/api/v1/patients").header("Authorization", "Bearer " + ashaToken).contentType(MediaType.APPLICATION_JSON).content(patient(patientId))).andExpect(status().isCreated());
        MvcResult created = mvc.perform(post("/api/v1/patients/{id}/encounters", patientId).header("Authorization", "Bearer " + ashaToken).contentType(MediaType.APPLICATION_JSON).content("{\"patientFlow\":\"NORMAL\",\"villageId\":\"VIL151\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("REGISTERED")).andExpect(jsonPath("$.patientExternalId").value(patientId)).andReturn();
        String encounterId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asText();
        String doctorToken = token(register(email("encounter-doctor"), "DOCTOR", "very-secure-password").andReturn());
        mvc.perform(get("/api/v1/encounters/{id}", encounterId).header("Authorization", "Bearer " + doctorToken)).andExpect(status().isOk());
        mvc.perform(post("/api/v1/patients/{id}/encounters", patientId).header("Authorization", "Bearer " + doctorToken).contentType(MediaType.APPLICATION_JSON).content("{\"patientFlow\":\"NORMAL\"}")).andExpect(status().isForbidden());
    }

    @Test
    void conditionIsManualSeparateAndUpdatable() throws Exception {
        String ashaToken = token(register(email("condition-asha"), "ASHA", "very-secure-password").andReturn());
        String patientId = "PAT-" + UUID.randomUUID();
        mvc.perform(post("/api/v1/patients").header("Authorization", "Bearer " + ashaToken).contentType(MediaType.APPLICATION_JSON).content(patient(patientId))).andExpect(status().isCreated());
        String encounterId = objectMapper.readTree(mvc.perform(post("/api/v1/patients/{id}/encounters", patientId).header("Authorization", "Bearer " + ashaToken).contentType(MediaType.APPLICATION_JSON).content("{\"patientFlow\":\"NORMAL\"}")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
        mvc.perform(post("/api/condition/{id}", encounterId).header("Authorization", "Bearer " + ashaToken).contentType(MediaType.APPLICATION_JSON).content("{\"symptoms\":\"arm pain after fall\",\"suspectedCondition\":\"Fracture\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pipelineMode").value("validated_manual_output")).andExpect(jsonPath("$.suspectedCondition").value("Fracture"));
        mvc.perform(post("/api/condition/{id}", encounterId).header("Authorization", "Bearer " + ashaToken).contentType(MediaType.APPLICATION_JSON).content("{\"symptoms\":\"updated symptoms\",\"suspectedCondition\":\"Fracture\"}"))
                .andExpect(status().isOk());
        String doctorToken=token(register(email("condition-doctor"),"DOCTOR","very-secure-password").andReturn());
        mvc.perform(get("/api/condition/{id}",encounterId).header("Authorization","Bearer "+doctorToken)).andExpect(status().isOk()).andExpect(jsonPath("$.symptoms").value("updated symptoms"));
        mvc.perform(post("/api/condition/{id}",encounterId).header("Authorization","Bearer "+doctorToken).contentType(MediaType.APPLICATION_JSON).content("{\"symptoms\":\"x\",\"suspectedCondition\":\"Fracture\"}")).andExpect(status().isForbidden());
        mvc.perform(post("/api/condition/{id}",encounterId).contentType(MediaType.APPLICATION_JSON).content("{\"symptoms\":\"x\",\"suspectedCondition\":\"Fracture\"}")).andExpect(status().isUnauthorized());
    }

    @Test
    void doctorReviewUsesJwtDoctorAndTransitionsEncounter() throws Exception {
        String ashaToken=token(register(email("review-asha"),"ASHA","very-secure-password").andReturn());String patientId="PAT-"+UUID.randomUUID();
        mvc.perform(post("/api/v1/patients").header("Authorization","Bearer "+ashaToken).contentType(MediaType.APPLICATION_JSON).content(patient(patientId))).andExpect(status().isCreated());
        String encounterId=objectMapper.readTree(mvc.perform(post("/api/v1/patients/{id}/encounters",patientId).header("Authorization","Bearer "+ashaToken).contentType(MediaType.APPLICATION_JSON).content("{\"patientFlow\":\"NORMAL\"}")).andReturn().getResponse().getContentAsString()).get("id").asText();
        var encounter=encounters.findById(UUID.fromString(encounterId)).orElseThrow();TriageResult t=new TriageResult();t.setEncounter(encounter);t.setCriticality(Criticality.YELLOW);t.setInputJson("{}");t.setResultJson("{}");triageResults.save(t);ConditionResult c=new ConditionResult();c.setEncounter(encounter);c.setSymptoms("pain");c.setSuspectedCondition("Fracture");c.setPipelineMode("validated_manual_output");conditionResults.save(c);
        String doctorToken=token(register(email("review-doctor"),"DOCTOR","very-secure-password").andReturn());
        mvc.perform(post("/api/doctor-review/{id}",encounterId).header("Authorization","Bearer "+doctorToken).contentType(MediaType.APPLICATION_JSON).content("{\"reviewed\":true,\"referralRequired\":true,\"notes\":\"refer\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.reviewed").value(true)).andExpect(jsonPath("$.referralRequired").value(true));
        assertThat(encounters.findById(UUID.fromString(encounterId)).orElseThrow().getStatus().name()).isEqualTo("DOCTOR_REVIEWED");
        mvc.perform(post("/api/doctor-review/{id}",encounterId).header("Authorization","Bearer "+ashaToken).contentType(MediaType.APPLICATION_JSON).content("{} ")).andExpect(status().isForbidden());
        mvc.perform(post("/api/doctor-review/{id}",encounterId).contentType(MediaType.APPLICATION_JSON).content("{} ")).andExpect(status().isUnauthorized());
    }

    @Test
    void doctorRecordsTreatmentAndMultipleFollowUpsIncludingClosureForNormalAndSpecialFlows() throws Exception {
        String ashaToken = token(register(email("care-asha"), "ASHA", "very-secure-password").andReturn());
        String doctorToken = token(register(email("care-doctor"), "DOCTOR", "very-secure-password").andReturn());
        String normal = createEncounter(ashaToken, "NORMAL");
        String special = createEncounter(ashaToken, "SPECIAL");

        mvc.perform(post("/api/treatment/{id}", normal).header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\"treatment note\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("IN_TREATMENT"));
        assertThat(treatments.count()).isGreaterThanOrEqualTo(1);
        assertThat(encounters.findById(UUID.fromString(normal)).orElseThrow().getStatus().name()).isEqualTo("IN_TREATMENT");

        mvc.perform(post("/api/followup/{id}", normal).header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"improving\",\"notes\":\"first\",\"status\":\"OPEN\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("OPEN"));
        mvc.perform(post("/api/followup/{id}", normal).header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"resolved\",\"status\":\"COMPLETED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMPLETED"));
        mvc.perform(post("/api/followup/{id}", normal).header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"outcome\":\"closed\",\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
        assertThat(followUps.count()).isGreaterThanOrEqualTo(3);
        assertThat(encounters.findById(UUID.fromString(normal)).orElseThrow().getStatus().name()).isEqualTo("CLOSED");

        mvc.perform(post("/api/treatment/{id}", special).header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\"special treatment\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/followup/{id}", special).header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk());
        assertThat(encounters.findById(UUID.fromString(special)).orElseThrow().getStatus().name()).isEqualTo("CLOSED");
    }

    @Test
    void careEndpointsEnforceSecurityValidationAndEncounterExistence() throws Exception {
        String ashaToken = token(register(email("care-forbidden"), "ASHA", "very-secure-password").andReturn());
        String doctorToken = token(register(email("care-valid"), "DOCTOR", "very-secure-password").andReturn());
        String encounter = createEncounter(ashaToken, "NORMAL");
        mvc.perform(post("/api/treatment/{id}", encounter).contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\"x\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/treatment/{id}", encounter).header("Authorization", "Bearer " + ashaToken).contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\"x\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/treatment/{id}", encounter).header("Authorization", "Bearer " + doctorToken).contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\" \"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/followup/{id}", UUID.randomUUID()).header("Authorization", "Bearer " + doctorToken).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void specialCasesUseCanonicalP1P2P3PrioritiesQueueAndSharedCare() throws Exception {
        String ashaToken = token(register(email("special-asha"), "ASHA", "very-secure-password").andReturn());
        String doctorToken = token(register(email("special-doctor"), "DOCTOR", "very-secure-password").andReturn());
        String p1 = createEncounter(ashaToken, "SPECIAL");
        String p2 = createEncounter(ashaToken, "SPECIAL");
        String p3 = createEncounter(ashaToken, "SPECIAL");

        mvc.perform(post("/api/special/{id}", p1).header("Authorization", "Bearer " + ashaToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pregnant\":true,\"hasOtherDisease\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.priority").value(1));
        mvc.perform(post("/api/special/{id}", p2).header("Authorization", "Bearer " + ashaToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pregnant\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.priority").value(2));
        mvc.perform(post("/api/special/{id}", p3).header("Authorization", "Bearer " + ashaToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"privateDisease\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.priority").value(3));
        JsonNode queue = objectMapper.readTree(mvc.perform(get("/api/special-queue").header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("queue");
        assertThat(priorityFor(queue, p1)).isEqualTo(1);
        assertThat(priorityFor(queue, p2)).isEqualTo(2);
        assertThat(priorityFor(queue, p3)).isEqualTo(3);
        assertThat(queuePosition(queue, p1)).isLessThan(queuePosition(queue, p2));
        assertThat(queuePosition(queue, p2)).isLessThan(queuePosition(queue, p3));
        assertThat(encounters.findById(UUID.fromString(p1)).orElseThrow().getStatus().name()).isEqualTo("SPECIAL_QUEUED");

        mvc.perform(post("/api/referral/{id}", p1).header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/treatment/{id}", p1).header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"notes\":\"special treatment\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/followup/{id}", p1).header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk());
        assertThat(encounters.findById(UUID.fromString(p1)).orElseThrow().getStatus().name()).isEqualTo("CLOSED");
    }

    @Test
    void specialClassificationEnforcesFlowSexAndSecurity() throws Exception {
        String ashaToken = token(register(email("special-guard-asha"), "ASHA", "very-secure-password").andReturn());
        String doctorToken = token(register(email("special-guard-doctor"), "DOCTOR", "very-secure-password").andReturn());
        String normal = createEncounter(ashaToken, "NORMAL");
        mvc.perform(post("/api/special/{id}", normal).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/special/{id}", normal).header("Authorization", "Bearer " + doctorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/special/{id}", normal).header("Authorization", "Bearer " + ashaToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void queryWorklistsAggregateAndAdminUserManagementAreProtected() throws Exception {
        String ashaToken = token(register(email("query-asha"), "ASHA", "very-secure-password").andReturn());
        String encounter = createEncounter(ashaToken, "NORMAL");
        mvc.perform(get("/api/v1/patients").header("Authorization", "Bearer " + ashaToken).param("search", "PAT-"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray());
        mvc.perform(get("/api/v1/encounters").header("Authorization", "Bearer " + ashaToken).param("flow", "NORMAL"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray());
        mvc.perform(get("/api/v1/worklists/triage").header("Authorization", "Bearer " + ashaToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray());
        mvc.perform(get("/api/v1/worklists/doctor-review").header("Authorization", "Bearer " + ashaToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/encounters/{id}/detail", encounter).header("Authorization", "Bearer " + ashaToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.encounter.id").value(encounter));
        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + ashaToken)).andExpect(status().isForbidden());

        User admin = new User(); admin.setUsername(email("admin-query")); admin.setDisplayName("Admin Query"); admin.setPasswordHash(new BCryptPasswordEncoder().encode("very-secure-password")); admin.setRole(Role.ADMIN); admin.setActive(true); users.save(admin);
        MvcResult login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"" + admin.getUsername() + "\",\"password\":\"very-secure-password\"}"))
                .andExpect(status().isOk()).andReturn();
        String adminToken = token(login);
        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + adminToken)).andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray());
        mvc.perform(patch("/api/admin/users/{id}", admin.getId()).header("Authorization", "Bearer " + adminToken).contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"ADMIN\",\"enabled\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ADMIN"));
    }

    private String createEncounter(String ashaToken, String flow) throws Exception {
        String patientId = "PAT-" + UUID.randomUUID();
        mvc.perform(post("/api/v1/patients").header("Authorization", "Bearer " + ashaToken).contentType(MediaType.APPLICATION_JSON).content(patient(patientId))).andExpect(status().isCreated());
        return objectMapper.readTree(mvc.perform(post("/api/v1/patients/{id}/encounters", patientId).header("Authorization", "Bearer " + ashaToken).contentType(MediaType.APPLICATION_JSON).content("{\"patientFlow\":\"" + flow + "\"}")).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();
    }

    private int priorityFor(JsonNode queue, String encounterId) {
        for (JsonNode item : queue) if (encounterId.equals(item.get("encounterId").asText())) return item.get("priority").asInt();
        throw new AssertionError("Special encounter missing from queue: " + encounterId);
    }

    private int queuePosition(JsonNode queue, String encounterId) {
        for (int i = 0; i < queue.size(); i++) if (encounterId.equals(queue.get(i).get("encounterId").asText())) return i;
        throw new AssertionError("Special encounter missing from queue: " + encounterId);
    }

    private org.springframework.test.web.servlet.ResultActions register(String email, String role, String password) throws Exception {
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(json("Test User", email, password, role)));
    }
    private String token(MvcResult result) throws Exception { return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText(); }
    private String email(String prefix) { return prefix + "-" + UUID.randomUUID() + "@example.org"; }
    private String json(String name, String email, String password, String role) { return "{\"name\":\"" + name + "\",\"email\":\"" + email + "\",\"password\":\"" + password + "\",\"role\":\"" + role + "\"}"; }
    private String patient(String externalId) { return "{\"externalId\":\"" + externalId + "\",\"fullName\":\"Test Patient\",\"age\":30,\"sex\":\"FEMALE\",\"villageId\":\"VIL151\"}"; }
}
