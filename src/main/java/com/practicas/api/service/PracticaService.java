package com.practicas.api.service;

import java.util.List;

import com.practicas.api.dto.request.PracticaRequest;
import com.practicas.api.dto.request.PracticaUpdateRequest;
import com.practicas.api.dto.response.PracticaResponse;
import com.practicas.api.dto.response.PracticaRevisionResponse;

public interface PracticaService {

    PracticaResponse crear(PracticaRequest request);

    List<PracticaResponse> listar();

    PracticaResponse buscarPorId(Long id);

    List<PracticaRevisionResponse> historial(Long id);

    PracticaResponse actualizar(Long id, PracticaUpdateRequest request);

    void eliminar(Long id);
}
