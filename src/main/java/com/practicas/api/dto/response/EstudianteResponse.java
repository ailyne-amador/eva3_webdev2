package com.practicas.api.dto.response;

import com.practicas.api.model.Curso;

public record EstudianteResponse(
        Long id,
        String rut,
        String nombreCompleto,
        String carrera,
        Curso curso,
        String correo) {
}
