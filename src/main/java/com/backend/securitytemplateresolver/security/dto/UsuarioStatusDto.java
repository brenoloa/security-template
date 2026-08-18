package com.backend.securitytemplateresolver.security.dto;

import com.backend.securitytemplateresolver.security.entity.Role;
import com.backend.securitytemplateresolver.security.entity.Usuario;

/**
 * Shape returned by {@code GET /auth/status}: the claims carried by the JWT, resolved
 * back into the {@link Usuario} entity trying to access the endpoint.
 */
public record UsuarioStatusDto(
        Long id,
        String login,
        Role role,
        Long clienteId,
        String clienteDenominacao
) {
    public static UsuarioStatusDto from(Usuario usuario) {
        return new UsuarioStatusDto(
                usuario.getId(),
                usuario.getLogin(),
                usuario.getRole(),
                usuario.getCliente().getId(),
                usuario.getCliente().getDenominacao()
        );
    }
}
