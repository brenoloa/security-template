package com.backend.securitytemplateresolver.security.controller;

import com.backend.securitytemplateresolver.security.annotation.ClienteOwnerCheck;
import com.backend.securitytemplateresolver.security.annotation.RequiresRole;
import com.backend.securitytemplateresolver.security.annotation.UsuarioAutenticado;
import com.backend.securitytemplateresolver.security.dto.CriarRecursoTesteRequest;
import com.backend.securitytemplateresolver.security.dto.RecursoTesteDto;
import com.backend.securitytemplateresolver.security.entity.RecursoTeste;
import com.backend.securitytemplateresolver.security.entity.Role;
import com.backend.securitytemplateresolver.security.entity.Usuario;
import com.backend.securitytemplateresolver.security.repository.RecursoTesteRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Demo controller for {@link RecursoTeste}, showing {@link RequiresRole} and
 * {@link ClienteOwnerCheck} used together: the role check happens in {@code
 * RoleCheckInterceptor} before dispatch, and the IDOR ownership check happens as the
 * {@code recurso} parameter itself is resolved from the {@code {id}} path variable.
 */
@RestController
@RequestMapping("/recursos")
public class RecursoTesteController {

    private final RecursoTesteRepository recursoTesteRepository;

    public RecursoTesteController(RecursoTesteRepository recursoTesteRepository) {
        this.recursoTesteRepository = recursoTesteRepository;
    }

    @PostMapping
    @RequiresRole({Role.ADMIN, Role.WRITER})
    public ResponseEntity<RecursoTesteDto> criar(
            @UsuarioAutenticado Usuario usuario,
            @Valid @RequestBody CriarRecursoTesteRequest request
    ) {
        RecursoTeste recurso = RecursoTeste.builder()
                .nome(request.nome())
                .cliente(usuario.getCliente())
                .build();

        recurso = recursoTesteRepository.save(recurso);
        return ResponseEntity.status(HttpStatus.CREATED).body(RecursoTesteDto.from(recurso));
    }

    @GetMapping("/{id}")
    @RequiresRole({Role.ADMIN, Role.WRITER, Role.GUEST})
    public ResponseEntity<RecursoTesteDto> buscar(
            @PathVariable Long id,
            @ClienteOwnerCheck RecursoTeste recurso
    ) {
        return ResponseEntity.ok(RecursoTesteDto.from(recurso));
    }
}
