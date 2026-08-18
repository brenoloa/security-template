package com.backend.securitytemplateresolver.security.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a controller method parameter to be loaded automatically by id (from the path
 * variable named by {@link #idParam()}) and checked for IDOR: the loaded entity's
 * {@code Cliente} must match the authenticated user's {@code Cliente}, otherwise the
 * request is rejected with 403 before the handler method body ever runs.
 * <p>
 * The parameter type must implement {@code PossuiCliente} and have a Spring Data
 * repository registered for it. Handled by {@code ClienteOwnerArgumentResolver}.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface ClienteOwnerCheck {

    String idParam() default "id";
}
