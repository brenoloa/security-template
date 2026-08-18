package com.backend.securitytemplateresolver.security.dto;

import com.backend.securitytemplateresolver.security.entity.RecursoTeste;

public record RecursoTesteDto(
        Long id,
        String nome,
        Long clienteId
) {
    public static RecursoTesteDto from(RecursoTeste recurso) {
        return new RecursoTesteDto(recurso.getId(), recurso.getNome(), recurso.getCliente().getId());
    }
}
