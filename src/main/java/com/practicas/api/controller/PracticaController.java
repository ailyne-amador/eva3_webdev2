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

import com.practicas.api.dto.request.PracticaRequest;
import com.practicas.api.dto.request.PracticaUpdateRequest;
import com.practicas.api.dto.response.PracticaResponse;
import com.practicas.api.dto.response.PracticaRevisionResponse;
import com.practicas.api.service.PracticaService;

@RestController
@RequestMapping("/api/practicas")
public class PracticaController {

    private final PracticaService practicaService;

    public PracticaController(PracticaService practicaService) {
        this.practicaService = practicaService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ESTUDIANTE', 'PROFESOR')")
    public ResponseEntity<PracticaResponse> crear(@Valid @RequestBody PracticaRequest request) {
        PracticaResponse response = practicaService.crear(request);
        return ResponseEntity.created(URI.create("/api/practicas/" + response.id())).body(response);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ESTUDIANTE', 'PROFESOR')")
    public List<PracticaResponse> listar() {
        return practicaService.listar();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ESTUDIANTE', 'PROFESOR')")
    public PracticaResponse buscarPorId(@PathVariable Long id) {
        return practicaService.buscarPorId(id);
    }

    @GetMapping("/{id}/historial")
    @PreAuthorize("hasRole('PROFESOR')")
    public List<PracticaRevisionResponse> historial(@PathVariable Long id) {
        return practicaService.historial(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PROFESOR')")
    public PracticaResponse actualizar(@PathVariable Long id, @Valid @RequestBody PracticaUpdateRequest request) {
        return practicaService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('PROFESOR')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        practicaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
