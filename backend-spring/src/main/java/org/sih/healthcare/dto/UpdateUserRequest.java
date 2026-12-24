package org.sih.healthcare.dto;
import jakarta.validation.constraints.NotNull;
import org.sih.healthcare.entity.Role;
public record UpdateUserRequest(@NotNull Role role, @NotNull Boolean enabled) { }
