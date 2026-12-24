package org.sih.healthcare.controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.sih.healthcare.dto.SpecialCaseRequest;
import org.sih.healthcare.dto.SpecialCaseResponse;
import org.sih.healthcare.dto.SpecialQueueItemResponse;
import org.sih.healthcare.service.SpecialCaseService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SpecialCaseController {
    private final SpecialCaseService service;
    public SpecialCaseController(SpecialCaseService service) { this.service = service; }
    @PostMapping("/api/special/{encounterId}")
    public SpecialCaseResponse classify(@PathVariable UUID encounterId, @RequestBody SpecialCaseRequest request) {
        return service.classify(encounterId, request);
    }
    @GetMapping("/api/special-queue")
    public Map<String, List<SpecialQueueItemResponse>> queue() { return service.queue(); }
}
