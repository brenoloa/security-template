package com.backend.securitytemplateresolver.security.interceptor;

import com.backend.securitytemplateresolver.security.annotation.RequiresRole;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Enforces {@link RequiresRole}: reads the annotation off the handler method (falling
 * back to the controller class), and rejects the request with 403 before the handler
 * runs unless the authenticated user holds one of the required roles. This is the
 * single place role checks live — endpoints opt in just by adding the annotation.
 */
@Component
public class RoleCheckInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        RequiresRole requiresRole = handlerMethod.getMethodAnnotation(RequiresRole.class);
        if (requiresRole == null) {
            requiresRole = handlerMethod.getBeanType().getAnnotation(RequiresRole.class);
        }
        if (requiresRole == null) {
            return true;
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException("Requisição não autenticada");
        }

        Set<String> permitido = Set.of(requiresRole.value()).stream()
                .map(role -> "ROLE_" + role.name())
                .collect(Collectors.toSet());

        boolean autorizado = authentication.getAuthorities().stream()
                .anyMatch(authority -> permitido.contains(authority.getAuthority()));

        if (!autorizado) {
            throw new AccessDeniedException(
                    "Acesso negado: requer uma das roles " + Set.of(requiresRole.value()));
        }

        return true;
    }
}
