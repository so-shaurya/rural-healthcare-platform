package org.sih.healthcare.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.sih.healthcare.entity.Role;

public record RegisterRequest(
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(min = 12, max = 128) String password,
        @NotNull Role role) { }
