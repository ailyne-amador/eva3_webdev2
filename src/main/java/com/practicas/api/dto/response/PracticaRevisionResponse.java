package com.practicas.api.dto.response;

import java.time.Instant;

import org.springframework.data.history.RevisionMetadata.RevisionType;

public record PracticaRevisionResponse(
        Integer revision,
        Instant fecha,
        String usuario,
        RevisionType tipo,
        PracticaResponse datos) {
}
