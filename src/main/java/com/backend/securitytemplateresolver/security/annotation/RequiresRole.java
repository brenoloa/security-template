package com.backend.securitytemplateresolver.security.annotation;

import com.backend.securitytemplateresolver.security.entity.Role;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Declares which {@link Role}s may call an endpoint. Can be placed on a controller
 * method (checked per-endpoint) or on the controller class (applies to every endpoint
 * in it unless the method carries its own annotation). Enforced automatically by
 * {@code RoleCheckInterceptor} before the handler method runs.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiresRole {

    Role[] value();
}
