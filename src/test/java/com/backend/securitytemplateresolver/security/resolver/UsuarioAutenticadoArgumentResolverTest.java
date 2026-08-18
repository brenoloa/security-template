package com.backend.securitytemplateresolver.security.resolver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.backend.securitytemplateresolver.security.annotation.UsuarioAutenticado;
import com.backend.securitytemplateresolver.security.entity.Cliente;
import com.backend.securitytemplateresolver.security.entity.Role;
import com.backend.securitytemplateresolver.security.entity.Usuario;
import com.backend.securitytemplateresolver.security.repository.UsuarioRepository;
import java.lang.reflect.Method;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

class UsuarioAutenticadoArgumentResolverTest {

    private final UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
    private final UsuarioAutenticadoArgumentResolver resolver =
            new UsuarioAutenticadoArgumentResolver(usuarioRepository);

    @AfterEach
    void limpaContextoDeSeguranca() {
        SecurityContextHolder.clearContext();
    }

    private MethodParameter parametroAnotado() throws NoSuchMethodException {
        Method metodo = Alvo.class.getDeclaredMethod("comAnotacao", Usuario.class);
        return new MethodParameter(metodo, 0);
    }

    @Test
    void supportsParameterEhTrueApenasParaParametroAnotadoDoTipoUsuario() throws NoSuchMethodException {
        assertThat(resolver.supportsParameter(parametroAnotado())).isTrue();

        Method semAnotacao = Alvo.class.getDeclaredMethod("semAnotacao", Usuario.class);
        assertThat(resolver.supportsParameter(new MethodParameter(semAnotacao, 0))).isFalse();
    }

    @Test
    void resolveArgumentRetornaUsuarioCorrespondenteAoLoginAutenticado() throws Exception {
        Usuario usuario = Usuario.builder()
                .id(1L).login("breno").senha("hash").role(Role.ADMIN)
                .cliente(Cliente.builder().id(5L).denominacao("Acme").build())
                .build();
        when(usuarioRepository.findByLogin("breno")).thenReturn(Optional.of(usuario));
        autentica("breno", Role.ADMIN);

        Object resolvido = resolver.resolveArgument(parametroAnotado(), null, null, null);

        assertThat(resolvido).isSameAs(usuario);
    }

    @Test
    void resolveArgumentLancaExcecaoQuandoNaoAutenticado() {
        SecurityContextHolder.clearContext();

        assertThatThrownBy(() -> resolver.resolveArgument(parametroAnotado(), null, null, null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void resolveArgumentLancaExcecaoQuandoUsuarioAnonimo() {
        SecurityContextHolder.getContext().setAuthentication(
                new AnonymousAuthenticationToken("key", "anonymousUser",
                        java.util.List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));

        assertThatThrownBy(() -> resolver.resolveArgument(parametroAnotado(), null, null, null))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void resolveArgumentLancaExcecaoQuandoUsuarioAutenticadoNaoExisteMais() {
        when(usuarioRepository.findByLogin("fantasma")).thenReturn(Optional.empty());
        autentica("fantasma", Role.GUEST);

        assertThatThrownBy(() -> resolver.resolveArgument(parametroAnotado(), null, null, null))
                .isInstanceOf(AccessDeniedException.class);
    }

    private void autentica(String login, Role role) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                login, null, java.util.List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))));
    }

    @SuppressWarnings("unused")
    private static final class Alvo {
        void comAnotacao(@UsuarioAutenticado Usuario usuario) {
        }

        void semAnotacao(Usuario usuario) {
        }
    }
}
