package com.practicas.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Embeddable
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PROTECTED)
@Builder
public class JefeDirecto {

    @Column(name = "jefe_nombre", nullable = false, length = 150)
    private String nombre;

    @Column(name = "jefe_telefono", nullable = false, length = 20)
    private String telefono;
}
