package com.practicas.api.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import com.practicas.api.model.Rol;

@Component
public class UsuarioActual {

    public Long id() {
        return ((Number) token().getClaims().get("uid")).longValue();
    }

    public Rol rol() {
        return Rol.valueOf(token().getClaimAsString("rol"));
    }

    public String correo() {
        return token().getSubject();
    }

    private Jwt token() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            return jwtAuthentication.getToken();
        }
        throw new IllegalStateException("No hay un usuario autenticado.");
    }
}
