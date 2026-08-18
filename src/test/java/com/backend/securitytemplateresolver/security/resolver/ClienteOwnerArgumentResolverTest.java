package com.backend.securitytemplateresolver.security.resolver;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import com.backend.securitytemplateresolver.security.annotation.ClienteOwnerCheck;
import com.backend.securitytemplateresolver.security.entity.Cliente;
import com.backend.securitytemplateresolver.security.entity.RecursoTeste;
import com.backend.securitytemplateresolver.security.entity.Role;
import com.backend.securitytemplateresolver.security.entity.Usuario;
import com.backend.securitytemplateresolver.security.repository.UsuarioRepository;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.core.MethodParameter;
import org.springframework.security.access.AccessDeniedException;

/**
 * The {@code Repositories}/servlet-request plumbing inside the resolver is exercised
 * end-to-end via {@code RecursoTesteControllerIT}; here we unit test the pieces that
 * don't require a running MVC dispatch: the metadata matching and the pure ownership
 * comparison ({@code verificarPropriedade}) that is the actual IDOR check.
 */
class ClienteOwnerArgumentResolverTest {

    private final ClienteOwnerArgumentResolver resolver = new ClienteOwnerArgumentResolver(
            mock(ApplicationContext.class), mock(UsuarioRepository.class));

    private Cliente cliente(long id) {
        return Cliente.builder().id(id).denominacao("Cliente " + id).build();
    }

    private Usuario usuarioDoCliente(long clienteId) {
        return Usuario.builder().id(1L).login("u").senha("h").role(Role.WRITER).cliente(cliente(clienteId)).build();
    }

    private RecursoTeste recursoDoCliente(long clienteId) {
        return RecursoTeste.builder().id(1L).nome("recurso").cliente(cliente(clienteId)).build();
    }

    @Test
    void supportsParameterEhTrueApenasParaParametroAnotadoQuePossuiCliente() throws NoSuchMethodException {
        Method comAnotacao = Alvo.class.getDeclaredMethod("comAnotacao", RecursoTeste.class);
        assertThat(resolver.supportsParameter(new MethodParameter(comAnotacao, 0))).isTrue();

        Method semAnotacao = Alvo.class.getDeclaredMethod("semAnotacao", RecursoTeste.class);
        assertThat(resolver.supportsParameter(new MethodParameter(semAnotacao, 0))).isFalse();
    }

    @Test
    void naoLancaExcecaoQuandoEntidadeEUsuarioSaoDoMesmoCliente() {
        assertThatCode(() -> ClienteOwnerArgumentResolver.verificarPropriedade(recursoDoCliente(1L), usuarioDoCliente(1L)))
                .doesNotThrowAnyException();
    }

    @Test
    void lancaAccessDeniedQuandoEntidadeEhDeOutroCliente() {
        assertThatThrownBy(() -> ClienteOwnerArgumentResolver.verificarPropriedade(recursoDoCliente(1L), usuarioDoCliente(2L)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void lancaAccessDeniedQuandoEntidadeNaoTemCliente() {
        RecursoTeste semCliente = RecursoTeste.builder().id(1L).nome("recurso").cliente(null).build();

        assertThatThrownBy(() -> ClienteOwnerArgumentResolver.verificarPropriedade(semCliente, usuarioDoCliente(1L)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @SuppressWarnings("unused")
    private static final class Alvo {
        void comAnotacao(@ClienteOwnerCheck RecursoTeste recurso) {
        }

        void semAnotacao(RecursoTeste recurso) {
        }
    }
}
