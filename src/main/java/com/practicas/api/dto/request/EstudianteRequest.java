package com.practicas.api.dto.request;

import com.practicas.api.model.Curso;
import com.practicas.api.validation.RutValido;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EstudianteRequest(
        @NotBlank @RutValido String rut,
        @NotBlank @Size(min = 2, max = 150) String nombreCompleto,
        @NotBlank @Size(max = 100) String carrera,
        @NotNull Curso curso,
        @NotBlank @Email @Size(max = 120) String correo,
        @NotBlank @Size(min = 8, max = 72) String password) {
}
