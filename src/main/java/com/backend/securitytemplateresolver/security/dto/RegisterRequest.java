package com.backend.securitytemplateresolver.security.dto;

import com.backend.securitytemplateresolver.security.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record RegisterRequest(
        @NotBlank String login,
        @NotBlank String senha,
        @NotNull Role role,
        @NotNull Long clienteId
) {
}
