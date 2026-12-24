package org.sih.healthcare.dto;

import java.util.UUID;

public record SpecialCaseResponse(UUID encounterId, int priority, String priorityLabel,
                                  String specialistRoute, String queueStatus) { }
