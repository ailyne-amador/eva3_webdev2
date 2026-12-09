package com.practicas.api.dto.response;

import java.time.Instant;
import java.time.LocalDate;

public record PracticaResponse(
        Long id,
        EstudianteResponse estudiante,
        LocalDate fechaInicio,
        LocalDate fechaTermino,
        String descripcionActividades,
        EmpresaResponse empresa,
        JefeDirectoResponse jefeDirecto,
        ProfesorResponse profesorSupervisor,
        Long version,
        Instant createdAt,
        Instant updatedAt) {
}
