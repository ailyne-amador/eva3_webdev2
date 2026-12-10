package com.practicas.api.service;

import java.util.List;

import com.practicas.api.dto.request.PracticaRequest;
import com.practicas.api.dto.request.PracticaUpdateRequest;
import com.practicas.api.dto.response.PracticaResponse;

public interface PracticaService {

    PracticaResponse crear(PracticaRequest request);

    List<PracticaResponse> listar();

    PracticaResponse buscarPorId(Long id);

    PracticaResponse actualizar(Long id, PracticaUpdateRequest request);

    void eliminar(Long id);
}
