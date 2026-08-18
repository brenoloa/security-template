package com.backend.securitytemplateresolver.security.jwt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.backend.securitytemplateresolver.security.entity.Cliente;
import com.backend.securitytemplateresolver.security.entity.Role;
import com.backend.securitytemplateresolver.security.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "PUcx3UeKa30WNhGECE+2dg6OXzwNEuYuKsgkiwFNsOQ=";

    private final JwtService jwtService = new JwtService(SECRET, 60_000L);

    private Usuario usuario() {
        Cliente cliente = Cliente.builder().id(10L).denominacao("Acme").build();
        return Usuario.builder().id(1L).login("breno").senha("hash").role(Role.ADMIN).cliente(cliente).build();
    }

    @Test
    void geraTokenComClaimsDecodificaveis() {
        String token = jwtService.generateToken(usuario());

        Claims claims = jwtService.parseClaims(token);

        assertThat(jwtService.getLogin(claims)).isEqualTo("breno");
        assertThat(jwtService.getRole(claims)).isEqualTo(Role.ADMIN);
        assertThat(jwtService.getClienteId(claims)).isEqualTo(10L);
    }

    @Test
    void tokenExpiradoLancaExcecaoAoDecodificar() {
        JwtService jwtServiceExpirado = new JwtService(SECRET, -1_000L);

        String token = jwtServiceExpirado.generateToken(usuario());

        assertThatThrownBy(() -> jwtServiceExpirado.parseClaims(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void tokenAdulteradoLancaExcecaoAoDecodificar() {
        String token = jwtService.generateToken(usuario());
        String tokenAdulterado = token.substring(0, token.length() - 2) + "xx";

        assertThatThrownBy(() -> jwtService.parseClaims(tokenAdulterado))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void tokenAssinadoComOutraChaveNaoEhAceito() {
        JwtService outraChave = new JwtService("8IJSCiopttl+GRsnfn3/byOhbCOnnzOUkmjh5bhFTus=", 60_000L);
        String token = outraChave.generateToken(usuario());

        assertThatThrownBy(() -> jwtService.parseClaims(token))
                .isInstanceOf(JwtException.class);
    }
}
