package com.practicas.api.validation;

import com.practicas.api.dto.request.RangoFechas;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RangoFechasValidoValidator implements ConstraintValidator<RangoFechasValido, RangoFechas> {
    @Override
    public boolean isValid(RangoFechas value, ConstraintValidatorContext context) {
        return value == null
                || value.fechaInicio() == null
                || value.fechaTermino() == null
                || value.fechaTermino().isAfter(value.fechaInicio());
    }
}
