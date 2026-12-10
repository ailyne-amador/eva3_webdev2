package com.practicas.api.controller;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.practicas.api.dto.request.EstudianteRequest;
import com.practicas.api.dto.request.LoginRequest;
import com.practicas.api.dto.request.ProfesorRequest;
import com.practicas.api.dto.response.EstudianteResponse;
import com.practicas.api.dto.response.LoginResponse;
import com.practicas.api.dto.response.ProfesorResponse;
import com.practicas.api.exception.AccesoDenegadoException;
import com.practicas.api.service.AuthService;
import com.practicas.api.service.EstudianteService;
import com.practicas.api.service.ProfesorService;
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final EstudianteService estudianteService;
    private final ProfesorService profesorService;
    private final String codigoProfesor;

    public AuthController(
            AuthService authService,
            EstudianteService estudianteService,
            ProfesorService profesorService,
            @Value("${app.registro.codigo-profesor}") String codigoProfesor) {
        this.authService = authService;
        this.estudianteService = estudianteService;
        this.profesorService = profesorService;
        this.codigoProfesor = codigoProfesor;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/registro/estudiante")
    public ResponseEntity<EstudianteResponse> registrarEstudiante(@Valid @RequestBody EstudianteRequest request) {
        EstudianteResponse response = estudianteService.registrar(request);
        return ResponseEntity.created(URI.create("/api/estudiantes/" + response.id())).body(response);
    }

    @PostMapping("/registro/profesor")
    public ResponseEntity<ProfesorResponse> registrarProfesor(@Valid @RequestBody ProfesorRequest request) {
        validarCodigoInvitacion(request.codigoInvitacion());
        ProfesorResponse response = profesorService.registrar(request);
        return ResponseEntity.created(URI.create("/api/profesores/" + response.id())).body(response);
    }

    private void validarCodigoInvitacion(String codigo) {
        if (!codigoProfesor.isBlank()
                && (codigo == null || !MessageDigest.isEqual(
                        codigoProfesor.getBytes(StandardCharsets.UTF_8),
                        codigo.getBytes(StandardCharsets.UTF_8)))) {
            throw new AccesoDenegadoException("Código de invitación inválido.");
        }
    }

}
