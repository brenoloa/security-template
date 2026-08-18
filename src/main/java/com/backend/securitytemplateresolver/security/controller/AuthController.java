package com.backend.securitytemplateresolver.security.controller;

import com.backend.securitytemplateresolver.security.annotation.UsuarioAutenticado;
import com.backend.securitytemplateresolver.security.dto.LoginRequest;
import com.backend.securitytemplateresolver.security.dto.RegisterRequest;
import com.backend.securitytemplateresolver.security.dto.TokenResponse;
import com.backend.securitytemplateresolver.security.dto.UsuarioStatusDto;
import com.backend.securitytemplateresolver.security.entity.Usuario;
import com.backend.securitytemplateresolver.security.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<UsuarioStatusDto> register(@Valid @RequestBody RegisterRequest request) {
        Usuario usuario = authService.registrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(UsuarioStatusDto.from(usuario));
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /** Decodes the caller's JWT (via {@link UsuarioAutenticado}) back into the Usuario entity. */
    @GetMapping("/status")
    public ResponseEntity<UsuarioStatusDto> status(@UsuarioAutenticado Usuario usuario) {
        return ResponseEntity.ok(UsuarioStatusDto.from(usuario));
    }
}
