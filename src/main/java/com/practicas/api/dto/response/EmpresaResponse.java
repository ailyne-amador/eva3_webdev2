package com.practicas.api.dto.response;

public record EmpresaResponse(
        Long id,
        String rut,
        String nombre,
        String direccion,
        String telefono,
        String correo) {
}
