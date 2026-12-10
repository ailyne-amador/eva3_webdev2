package com.practicas.api.service;

import java.util.List;

import com.practicas.api.dto.request.EstudianteRequest;
import com.practicas.api.dto.request.EstudianteUpdateRequest;
import com.practicas.api.dto.response.EstudianteResponse;

public interface EstudianteService {

    EstudianteResponse registrar(EstudianteRequest request);

    EstudianteResponse actualizar(Long id, EstudianteUpdateRequest request);

    EstudianteResponse buscarPorId(Long id);

    EstudianteResponse buscarActual();

    List<EstudianteResponse> listar();

    void eliminar(Long id);
}
