package com.backend.securitytemplateresolver.security.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a controller method parameter to be resolved automatically from the JWT of the
 * current request into the {@code Usuario} entity trying to access the endpoint.
 * Handled by {@code UsuarioAutenticadoArgumentResolver}.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface UsuarioAutenticado {
}
