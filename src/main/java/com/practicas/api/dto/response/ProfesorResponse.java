package com.practicas.api.dto.response;

public record ProfesorResponse(
        Long id,
        String rut,
        String nombreCompleto,
        String telefono,
        String correo) {
}
