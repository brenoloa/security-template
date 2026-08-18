package com.backend.securitytemplateresolver.security.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backend.securitytemplateresolver.security.entity.Cliente;
import com.backend.securitytemplateresolver.security.entity.Role;
import com.backend.securitytemplateresolver.security.entity.Usuario;
import com.backend.securitytemplateresolver.security.jwt.JwtService;
import com.backend.securitytemplateresolver.security.repository.ClienteRepository;
import com.backend.securitytemplateresolver.security.repository.UsuarioRepository;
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
 * Exercises {@code RequiresRole} and {@code ClienteOwnerCheck} together against a
 * second, "generic" entity ({@code RecursoTeste}) to prove both cross-cutting checks
 * are enforced automatically for any cliente-scoped entity, not just {@code Usuario}.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RecursoTesteControllerIT {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private ClienteRepository clienteRepository;
    @Autowired
    private UsuarioRepository usuarioRepository;
    @Autowired
    private JwtService jwtService;

    private Cliente clienteA;
    private String tokenAdminClienteA;
    private String tokenGuestClienteA;
    private String tokenAdminClienteB;

    @BeforeEach
    void setUp() {
        clienteA = clienteRepository.save(Cliente.builder().denominacao("Cliente A").build());
        Cliente clienteB = clienteRepository.save(Cliente.builder().denominacao("Cliente B").build());

        Usuario adminA = usuarioRepository.save(
                Usuario.builder().login("admin-a").senha("hash").role(Role.ADMIN).cliente(clienteA).build());
        Usuario guestA = usuarioRepository.save(
                Usuario.builder().login("guest-a").senha("hash").role(Role.GUEST).cliente(clienteA).build());
        Usuario adminB = usuarioRepository.save(
                Usuario.builder().login("admin-b").senha("hash").role(Role.ADMIN).cliente(clienteB).build());

        tokenAdminClienteA = jwtService.generateToken(adminA);
        tokenGuestClienteA = jwtService.generateToken(guestA);
        tokenAdminClienteB = jwtService.generateToken(adminB);
    }

    @Test
    void criaRecursoComRoleAutorizada() throws Exception {
        mockMvc.perform(post("/recursos")
                        .header("Authorization", "Bearer " + tokenAdminClienteA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("nome", "Documento 1"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nome").value("Documento 1"))
                .andExpect(jsonPath("$.clienteId").value(clienteA.getId()));
    }

    @Test
    void criaRecursoComRoleNaoAutorizadaRetorna403() throws Exception {
        mockMvc.perform(post("/recursos")
                        .header("Authorization", "Bearer " + tokenGuestClienteA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("nome", "Documento 1"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void buscaRecursoDoMesmoClienteRetorna200() throws Exception {
        Long id = criaRecurso(tokenAdminClienteA, "Documento do cliente A");

        mockMvc.perform(get("/recursos/" + id).header("Authorization", "Bearer " + tokenGuestClienteA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.clienteId").value(clienteA.getId()));
    }

    @Test
    void buscaRecursoDeOutroClienteRetorna403PorIdor() throws Exception {
        Long id = criaRecurso(tokenAdminClienteA, "Documento do cliente A");

        mockMvc.perform(get("/recursos/" + id).header("Authorization", "Bearer " + tokenAdminClienteB))
                .andExpect(status().isForbidden());
    }

    @Test
    void buscaRecursoInexistenteRetorna404() throws Exception {
        mockMvc.perform(get("/recursos/999999").header("Authorization", "Bearer " + tokenAdminClienteA))
                .andExpect(status().isNotFound());
    }

    @Test
    void buscaRecursoSemTokenRetorna401() throws Exception {
        Long id = criaRecurso(tokenAdminClienteA, "Documento do cliente A");

        mockMvc.perform(get("/recursos/" + id))
                .andExpect(status().isUnauthorized());
    }

    private Long criaRecurso(String token, String nome) throws Exception {
        String resposta = mockMvc.perform(post("/recursos")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("nome", nome))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(resposta).get("id").asLong();
    }
}
