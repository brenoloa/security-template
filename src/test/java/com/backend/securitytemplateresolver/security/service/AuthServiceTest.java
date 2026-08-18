package com.backend.securitytemplateresolver.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.securitytemplateresolver.security.dto.LoginRequest;
import com.backend.securitytemplateresolver.security.dto.RegisterRequest;
import com.backend.securitytemplateresolver.security.dto.TokenResponse;
import com.backend.securitytemplateresolver.security.entity.Cliente;
import com.backend.securitytemplateresolver.security.entity.Role;
import com.backend.securitytemplateresolver.security.entity.Usuario;
import com.backend.securitytemplateresolver.security.jwt.JwtService;
import com.backend.securitytemplateresolver.security.repository.ClienteRepository;
import com.backend.securitytemplateresolver.security.repository.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private ClienteRepository clienteRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(usuarioRepository, clienteRepository, passwordEncoder, authenticationManager, jwtService);
    }

    @Test
    void registrarLancaConflitoQuandoLoginJaExiste() {
        when(usuarioRepository.existsByLogin("breno")).thenReturn(true);

        RegisterRequest request = new RegisterRequest("breno", "senha123", Role.WRITER, 1L);

        assertThatThrownBy(() -> authService.registrar(request))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("409");
    }

    @Test
    void registrarLancaNotFoundQuandoClienteNaoExiste() {
        when(usuarioRepository.existsByLogin("breno")).thenReturn(false);
        when(clienteRepository.findById(99L)).thenReturn(Optional.empty());

        RegisterRequest request = new RegisterRequest("breno", "senha123", Role.WRITER, 99L);

        assertThatThrownBy(() -> authService.registrar(request))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("404");
    }

    @Test
    void registrarSalvaUsuarioComSenhaCodificada() {
        Cliente cliente = Cliente.builder().id(1L).denominacao("Acme").build();
        when(usuarioRepository.existsByLogin("breno")).thenReturn(false);
        when(clienteRepository.findById(1L)).thenReturn(Optional.of(cliente));
        when(passwordEncoder.encode("senha123")).thenReturn("hash-codificado");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RegisterRequest request = new RegisterRequest("breno", "senha123", Role.WRITER, 1L);
        Usuario salvo = authService.registrar(request);

        assertThat(salvo.getLogin()).isEqualTo("breno");
        assertThat(salvo.getSenha()).isEqualTo("hash-codificado");
        assertThat(salvo.getRole()).isEqualTo(Role.WRITER);
        assertThat(salvo.getCliente()).isEqualTo(cliente);
        verify(usuarioRepository).save(any(Usuario.class));
    }

    @Test
    void loginLancaUnauthorizedQuandoCredenciaisInvalidas() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("inválido"));

        LoginRequest request = new LoginRequest("breno", "errada");

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("401");
    }

    @Test
    void loginRetornaTokenQuandoCredenciaisValidas() {
        Cliente cliente = Cliente.builder().id(1L).denominacao("Acme").build();
        Usuario usuario = Usuario.builder().id(1L).login("breno").senha("hash").role(Role.ADMIN).cliente(cliente).build();
        when(usuarioRepository.findByLogin("breno")).thenReturn(Optional.of(usuario));
        when(jwtService.generateToken(usuario)).thenReturn("token-gerado");

        TokenResponse resposta = authService.login(new LoginRequest("breno", "senha123"));

        assertThat(resposta.token()).isEqualTo("token-gerado");
        assertThat(resposta.tipo()).isEqualTo("Bearer");
    }
}
