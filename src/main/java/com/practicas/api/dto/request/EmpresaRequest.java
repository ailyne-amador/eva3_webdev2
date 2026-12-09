package com.practicas.api.dto.request;

import com.practicas.api.validation.RutValido;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EmpresaRequest(
        @NotBlank @RutValido String rut,
        @NotBlank @Size(max = 150) String nombre,
        @NotBlank @Size(max = 250) String direccion,
        @NotBlank @Pattern(regexp = "^\\+?[0-9]{8,15}$") String telefono,
        @NotBlank @Email @Size(max = 120) String correo) {
}
