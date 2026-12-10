package com.practicas.api.security;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final Duration expiracion;

    public JwtService(JwtEncoder jwtEncoder, @Value("${app.jwt.expiracion-minutos}") long expiracionMinutos) {
        if (expiracionMinutos <= 0) {
            throw new IllegalArgumentException("app.jwt.expiracion-minutos debe ser mayor a cero.");
        }
        this.jwtEncoder = jwtEncoder;
        this.expiracion = Duration.ofMinutes(expiracionMinutos);
    }

    public String generarToken(UsuarioPrincipal usuario) {
        Instant ahora = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(usuario.getUsername())
                .claim("uid", usuario.id())
                .claim("rol", usuario.rol().name())
                .issuedAt(ahora)
                .expiresAt(ahora.plus(expiracion))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long expiracionEnSegundos() {
        return expiracion.toSeconds();
    }
}
