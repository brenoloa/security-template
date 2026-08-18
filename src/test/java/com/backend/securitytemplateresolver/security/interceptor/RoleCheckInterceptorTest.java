package com.backend.securitytemplateresolver.security.interceptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.backend.securitytemplateresolver.security.annotation.RequiresRole;
import com.backend.securitytemplateresolver.security.entity.Role;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.method.HandlerMethod;

class RoleCheckInterceptorTest {

    private final RoleCheckInterceptor interceptor = new RoleCheckInterceptor();

    @AfterEach
    void limpaContextoDeSeguranca() {
        SecurityContextHolder.clearContext();
    }

    private HandlerMethod handlerMethod(String nomeMetodo) throws NoSuchMethodException {
        Method metodo = Controller.class.getDeclaredMethod(nomeMetodo);
        return new HandlerMethod(new Controller(), metodo);
    }

    private void autentica(Role... roles) {
        List<SimpleGrantedAuthority> authorities = java.util.Arrays.stream(roles)
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.name()))
                .toList();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("user", null, authorities));
    }

    @Test
    void permiteQuandoEndpointNaoTemAnotacao() throws Exception {
        boolean resultado = interceptor.preHandle(null, null, handlerMethod("semRestricao"));

        assertThat(resultado).isTrue();
    }

    @Test
    void permiteQuandoUsuarioPossuiRoleExigidaNoMetodo() throws Exception {
        autentica(Role.ADMIN);

        boolean resultado = interceptor.preHandle(null, null, handlerMethod("apenasAdmin"));

        assertThat(resultado).isTrue();
    }

    @Test
    void bloqueiaQuandoUsuarioNaoPossuiRoleExigidaNoMetodo() throws Exception {
        autentica(Role.GUEST);

        assertThatThrownBy(() -> interceptor.preHandle(null, null, handlerMethod("apenasAdmin")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void bloqueiaQuandoNaoAutenticado() throws Exception {
        assertThatThrownBy(() -> interceptor.preHandle(null, null, handlerMethod("apenasAdmin")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void bloqueiaQuandoAutenticacaoEhAnonima() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new AnonymousAuthenticationToken("key", "anonymousUser",
                        List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));

        assertThatThrownBy(() -> interceptor.preHandle(null, null, handlerMethod("apenasAdmin")))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void aceitaQualquerUmaDasRolesDeclaradas() throws Exception {
        autentica(Role.WRITER);

        boolean resultado = interceptor.preHandle(null, null, handlerMethod("adminOuWriter"));

        assertThat(resultado).isTrue();
    }

    @Test
    void ignoraHandlersQueNaoSaoHandlerMethod() {
        boolean resultado = interceptor.preHandle(null, null, new Object());

        assertThat(resultado).isTrue();
    }

    @SuppressWarnings("unused")
    private static final class Controller {
        void semRestricao() {
        }

        @RequiresRole(Role.ADMIN)
        void apenasAdmin() {
        }

        @RequiresRole({Role.ADMIN, Role.WRITER})
        void adminOuWriter() {
        }
    }
}
