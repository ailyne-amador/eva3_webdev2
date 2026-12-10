package com.practicas.api.service.impl;

import java.util.Locale;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.practicas.api.dto.request.LoginRequest;
import com.practicas.api.dto.response.LoginResponse;
import com.practicas.api.security.JwtService;
import com.practicas.api.security.UsuarioPrincipal;
import com.practicas.api.service.AuthService;

@Service
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthServiceImpl(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        String correo = request.correo().strip().toLowerCase(Locale.ROOT);
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(correo, request.password()));
        UsuarioPrincipal usuario = (UsuarioPrincipal) authentication.getPrincipal();
        return new LoginResponse(jwtService.generarToken(usuario), "Bearer", jwtService.expiracionEnSegundos(), usuario.rol());
    }
}
