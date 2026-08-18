package com.backend.securitytemplateresolver.security.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backend.securitytemplateresolver.security.entity.Cliente;
import com.backend.securitytemplateresolver.security.repository.ClienteRepository;
import tools.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * End-to-end tests for the 3 auth endpoints through the real security filter chain,
 * H2 database and {@code UsuarioAutenticadoArgumentResolver}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerIT {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private ClienteRepository clienteRepository;

    private Long clienteId;

    @BeforeEach
    void setUp() {
        Cliente cliente = clienteRepository.save(Cliente.builder().denominacao("Acme").build());
        clienteId = cliente.getId();
    }

    @Test
    void registraNovoUsuarioComSucesso() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson("breno", "senha123", "ADMIN", clienteId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.login").value("breno"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.clienteId").value(clienteId));
    }

    @Test
    void registraUsuarioComLoginDuplicadoRetornaConflito() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson("duplicado", "senha123", "ADMIN", clienteId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson("duplicado", "outrasenha", "GUEST", clienteId)))
                .andExpect(status().isConflict());
    }

    @Test
    void registraUsuarioComClienteInexistenteRetorna404() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson("semcliente", "senha123", "ADMIN", 999999L)))
                .andExpect(status().isNotFound());
    }

    @Test
    void loginComCredenciaisValidasRetornaToken() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson("login1", "senha123", "WRITER", clienteId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("login1", "senha123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"));
    }

    @Test
    void loginComSenhaInvalidaRetorna401() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson("login2", "senha123", "WRITER", clienteId)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("login2", "senhaErrada")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void statusSemTokenRetorna401() throws Exception {
        mockMvc.perform(get("/auth/status"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void statusComTokenValidoRetornaUsuarioDecodificadoDoToken() throws Exception {
        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registroJson("statususer", "senha123", "ADMIN", clienteId)))
                .andExpect(status().isCreated());

        String respostaLogin = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson("statususer", "senha123")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        String token = objectMapper.readTree(respostaLogin).get("token").asString();

        mockMvc.perform(get("/auth/status").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("statususer"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.clienteId").value(clienteId))
                .andExpect(jsonPath("$.clienteDenominacao").value("Acme"));
    }

    @Test
    void statusComTokenInvalidoRetorna401() throws Exception {
        mockMvc.perform(get("/auth/status").header("Authorization", "Bearer token-invalido"))
                .andExpect(status().isUnauthorized());
    }

    private String registroJson(String login, String senha, String role, Long clienteId) throws Exception {
        return objectMapper.writeValueAsString(
                Map.of("login", login, "senha", senha, "role", role, "clienteId", clienteId));
    }

    private String loginJson(String login, String senha) throws Exception {
        return objectMapper.writeValueAsString(Map.of("login", login, "senha", senha));
    }
}
