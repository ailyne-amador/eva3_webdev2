package com.practicas.api.dto.request;

import com.practicas.api.validation.RangoFechasValido;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

@RangoFechasValido
public record PracticaUpdateRequest(
        @NotNull LocalDate fechaInicio,
        @NotNull LocalDate fechaTermino,
        @NotBlank @Size(min = 10, max = 2000) String descripcionActividades,
        @NotNull @Valid EmpresaRequest empresa,
        @NotNull @Valid JefeDirectoRequest jefeDirecto,
        @NotNull Long profesorSupervisorId,
        @NotNull Long version) implements RangoFechas {
}
