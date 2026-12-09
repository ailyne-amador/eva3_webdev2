package com.practicas.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record JefeDirectoRequest(
        @NotBlank @Size(max = 150) String nombre,
        @NotBlank @Pattern(regexp = "^\\+?[0-9]{8,15}$") String telefono) {
}
