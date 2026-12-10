package com.practicas.api.controller;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.practicas.api.dto.request.EstudianteRequest;
import com.practicas.api.dto.request.EstudianteUpdateRequest;
import com.practicas.api.dto.response.EstudianteResponse;
import com.practicas.api.service.EstudianteService;

@RestController
@RequestMapping("/api/estudiantes")
public class EstudianteController {

    private final EstudianteService estudianteService;

    public EstudianteController(EstudianteService estudianteService) {
        this.estudianteService = estudianteService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('ESTUDIANTE')")
    public EstudianteResponse buscarActual() {
        return estudianteService.buscarActual();
    }

    @PostMapping
    @PreAuthorize("hasRole('PROFESOR')")
    public ResponseEntity<EstudianteResponse> registrar(@Valid @RequestBody EstudianteRequest request) {
        EstudianteResponse response = estudianteService.registrar(request);
        return ResponseEntity.created(URI.create("/api/estudiantes/" + response.id())).body(response);
    }

    @GetMapping
    @PreAuthorize("hasRole('PROFESOR')")
    public List<EstudianteResponse> listar() {
        return estudianteService.listar();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('PROFESOR')")
    public EstudianteResponse buscarPorId(@PathVariable Long id) {
        return estudianteService.buscarPorId(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PROFESOR')")
    public EstudianteResponse actualizar(@PathVariable Long id, @Valid @RequestBody EstudianteUpdateRequest request) {
        return estudianteService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('PROFESOR')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        estudianteService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
