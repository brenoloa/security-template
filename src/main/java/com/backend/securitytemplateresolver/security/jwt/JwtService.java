package com.backend.securitytemplateresolver.security.jwt;

import com.backend.securitytemplateresolver.security.entity.Role;
import com.backend.securitytemplateresolver.security.entity.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Issues and parses the JWTs that carry a {@link Usuario}'s identity, role and
 * cliente. This is the "encode" side of the resolver flow: {@code
 * UsuarioAutenticadoArgumentResolver} and {@code JwtAuthenticationFilter} decode what
 * this class produces back into the entity trying to access the endpoint.
 */
@Component
public class JwtService {

    private static final String CLAIM_ROLE = "role";
    private static final String CLAIM_CLIENTE_ID = "clienteId";

    private final SecretKey key;
    private final long expirationMs;

    public JwtService(
            @Value("${security.jwt.secret}") String secret,
            @Value("${security.jwt.expiration-ms}") long expirationMs
    ) {
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.expirationMs = expirationMs;
    }

    public String generateToken(Usuario usuario) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(usuario.getLogin())
                .claim(CLAIM_ROLE, usuario.getRole().name())
                .claim(CLAIM_CLIENTE_ID, usuario.getCliente().getId())
                .issuedAt(now)
                .expiration(expiration)
                .signWith(key)
                .compact();
    }

    public Claims parseClaims(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String getLogin(Claims claims) {
        return claims.getSubject();
    }

    public Role getRole(Claims claims) {
        return Role.valueOf(claims.get(CLAIM_ROLE, String.class));
    }

    public Long getClienteId(Claims claims) {
        return claims.get(CLAIM_CLIENTE_ID, Number.class).longValue();
    }
}
