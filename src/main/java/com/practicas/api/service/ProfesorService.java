package com.practicas.api.service;

import java.util.List;

import com.practicas.api.dto.request.ProfesorRequest;
import com.practicas.api.dto.response.ProfesorResponse;

public interface ProfesorService {

    ProfesorResponse registrar(ProfesorRequest request);

    ProfesorResponse buscarPorId(Long id);

    List<ProfesorResponse> listar();
}
