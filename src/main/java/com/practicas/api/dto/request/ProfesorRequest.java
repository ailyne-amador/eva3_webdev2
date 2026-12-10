package com.practicas.api.dto.request;

import com.practicas.api.validation.RutValido;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProfesorRequest(
        @NotBlank @RutValido String rut,
        @NotBlank @Size(min = 2, max = 150) String nombreCompleto,
        @NotBlank @Pattern(regexp = "^\\+?[0-9]{8,15}$") String telefono,
        @NotBlank @Email @Size(max = 120) String correo,
        @NotBlank @Size(min = 8, max = 72) String password,
        String codigoInvitacion) {
}
