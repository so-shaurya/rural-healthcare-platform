package org.sih.healthcare.controller;
import jakarta.validation.Valid;
import java.util.UUID;
import org.sih.healthcare.dto.CreateEncounterRequest;
import org.sih.healthcare.dto.EncounterResponse;
import org.sih.healthcare.security.AuthenticatedUser;
import org.sih.healthcare.service.EncounterService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1") public class EncounterController {
 private final EncounterService service; public EncounterController(EncounterService service) { this.service=service; }
 @PostMapping("/patients/{externalId}/encounters") @ResponseStatus(HttpStatus.CREATED)
 public EncounterResponse create(@PathVariable String externalId,@Valid @RequestBody CreateEncounterRequest request, Authentication auth) { return service.create(externalId,request,((AuthenticatedUser)auth.getPrincipal()).id()); }
 @GetMapping("/encounters/{id}") public EncounterResponse get(@PathVariable UUID id) { return service.get(id); }
}
