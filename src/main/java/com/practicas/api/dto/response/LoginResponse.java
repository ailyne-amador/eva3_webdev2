package com.practicas.api.dto.response;

import com.practicas.api.model.Rol;

public record LoginResponse(String token, String tipo, long expiraEnSegundos, Rol rol) {
}
