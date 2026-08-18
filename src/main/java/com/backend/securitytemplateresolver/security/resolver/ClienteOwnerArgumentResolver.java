package com.backend.securitytemplateresolver.security.resolver;

import com.backend.securitytemplateresolver.security.annotation.ClienteOwnerCheck;
import com.backend.securitytemplateresolver.security.entity.PossuiCliente;
import com.backend.securitytemplateresolver.security.entity.Usuario;
import com.backend.securitytemplateresolver.security.repository.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.Optional;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.core.MethodParameter;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.support.Repositories;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.HandlerMapping;

/**
 * The IDOR-check resolver: loads a {@link PossuiCliente} entity by the id path
 * variable named in {@link ClienteOwnerCheck}, using whatever Spring Data repository
 * is registered for it, and rejects the request with 403 before the controller method
 * body runs unless the entity's {@code Cliente} matches the authenticated user's
 * {@code Cliente}. Endpoints opt in simply by annotating a parameter — no per-service
 * ownership-check utility method needed.
 */
@Component
public class ClienteOwnerArgumentResolver implements HandlerMethodArgumentResolver,
        ApplicationListener<ContextRefreshedEvent> {

    private final ApplicationContext applicationContext;
    private final UsuarioRepository usuarioRepository;
    private volatile Repositories repositories;

    public ClienteOwnerArgumentResolver(ApplicationContext applicationContext, UsuarioRepository usuarioRepository) {
        this.applicationContext = applicationContext;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        this.repositories = new Repositories(applicationContext);
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.hasParameterAnnotation(ClienteOwnerCheck.class)
                && PossuiCliente.class.isAssignableFrom(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(
            MethodParameter parameter,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest,
            WebDataBinderFactory binderFactory
    ) {
        ClienteOwnerCheck annotation = parameter.getParameterAnnotation(ClienteOwnerCheck.class);
        Class<?> entityType = parameter.getParameterType();

        String rawId = extractPathVariable(webRequest, annotation.idParam());
        if (rawId == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Path variable ausente: " + annotation.idParam());
        }

        PossuiCliente entidade = (PossuiCliente) loadEntity(entityType, rawId);
        verificarPropriedade(entidade, usuarioAutenticado());

        return entidade;
    }

    private String extractPathVariable(NativeWebRequest webRequest, String name) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        if (request == null) {
            return null;
        }

        @SuppressWarnings("unchecked")
        Map<String, String> pathVariables =
                (Map<String, String>) request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE);

        return pathVariables == null ? null : pathVariables.get(name);
    }

    private Object loadEntity(Class<?> entityType, String rawId) {
        Optional<Object> repositoryBean = repositories.getRepositoryFor(entityType);
        if (repositoryBean.isEmpty() || !(repositoryBean.get() instanceof CrudRepository<?, ?> crudRepository)) {
            throw new IllegalStateException("Nenhum repositório Spring Data encontrado para " + entityType.getSimpleName());
        }

        @SuppressWarnings("unchecked")
        CrudRepository<Object, Object> repository = (CrudRepository<Object, Object>) crudRepository;

        return repository.findById(convertId(rawId))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, entityType.getSimpleName() + " não encontrado: " + rawId));
    }

    /** Ids default to {@code Long} (as used by every entity in this template); falls back to the raw string otherwise. */
    private Object convertId(String rawId) {
        try {
            return Long.valueOf(rawId);
        } catch (NumberFormatException ex) {
            return rawId;
        }
    }

    private Usuario usuarioAutenticado() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException("Requisição não autenticada");
        }

        return usuarioRepository.findByLogin(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException(
                        "Usuário autenticado não encontrado: " + authentication.getName()));
    }

    /** Pure ownership check, package-private so it can be unit tested without the Servlet/repository machinery. */
    static void verificarPropriedade(PossuiCliente entidade, Usuario usuarioAutenticado) {
        Long clienteEntidade = entidade.getCliente() == null ? null : entidade.getCliente().getId();
        Long clienteUsuario = usuarioAutenticado.getCliente() == null ? null : usuarioAutenticado.getCliente().getId();

        if (clienteEntidade == null || !clienteEntidade.equals(clienteUsuario)) {
            throw new AccessDeniedException("Usuário não pertence ao mesmo cliente do recurso acessado");
        }
    }
}
