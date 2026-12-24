package org.sih.healthcare.dto;

import java.time.Instant;
import java.util.UUID;
import org.sih.healthcare.entity.Role;

public record CurrentUserResponse(UUID id, String name, String email, Role role, boolean enabled, Instant createdAt) { }
