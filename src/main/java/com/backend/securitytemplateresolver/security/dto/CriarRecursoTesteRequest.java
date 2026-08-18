package com.backend.securitytemplateresolver.security.dto;

import jakarta.validation.constraints.NotBlank;

public record CriarRecursoTesteRequest(
        @NotBlank String nome
) {
}
