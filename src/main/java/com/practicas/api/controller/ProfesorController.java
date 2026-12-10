package com.practicas.api.controller;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.practicas.api.dto.request.ProfesorRequest;
import com.practicas.api.dto.response.ProfesorResponse;
import com.practicas.api.service.ProfesorService;

@RestController
@RequestMapping("/api/profesores")
public class ProfesorController {

    private final ProfesorService profesorService;

    public ProfesorController(ProfesorService profesorService) {
        this.profesorService = profesorService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ESTUDIANTE', 'PROFESOR')")
    public List<ProfesorResponse> listar() {
        return profesorService.listar();
    }

    @PostMapping
    @PreAuthorize("hasRole('PROFESOR')")
    public ResponseEntity<ProfesorResponse> registrar(@Valid @RequestBody ProfesorRequest request) {
        ProfesorResponse response = profesorService.registrar(request);
        return ResponseEntity.created(URI.create("/api/profesores/" + response.id())).body(response);
    }
}
