package com.backend.securitytemplateresolver.security.entity;

/**
 * Marker contract for entities scoped to a {@link Cliente}. Implementing it is what
 * makes an entity eligible for the automatic IDOR ownership check performed by
 * {@code ClienteOwnerArgumentResolver}.
 */
public interface PossuiCliente {

    Cliente getCliente();
}
