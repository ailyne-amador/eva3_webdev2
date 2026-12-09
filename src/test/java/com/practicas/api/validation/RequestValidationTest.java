package com.practicas.api.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.practicas.api.dto.request.EmpresaRequest;
import com.practicas.api.dto.request.EstudianteRequest;
import com.practicas.api.dto.request.JefeDirectoRequest;
import com.practicas.api.dto.request.PracticaRequest;
import com.practicas.api.model.Curso;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class RequestValidationTest {
    @Test
    void validatesRutAndPracticeDateRange() {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            EstudianteRequest invalidRut = new EstudianteRequest(
                    "12.345.678-9", "Camila Rojas Soto", "Programación", Curso.CUARTO_A,
                    "camila@correo.cl", "ClaveSegura123");
            EstudianteRequest validRut = new EstudianteRequest(
                    "123456785", "Camila Rojas Soto", "Programación", Curso.CUARTO_A,
                    "camila@correo.cl", "ClaveSegura123");

            assertTrue(validator.validate(invalidRut).stream()
                    .anyMatch(error -> error.getPropertyPath().toString().equals("rut")));
            assertTrue(validator.validate(validRut).isEmpty());

            PracticaRequest invalidRange = practica(LocalDate.of(2027, 2, 15), LocalDate.of(2027, 2, 15));
            PracticaRequest validRange = practica(LocalDate.of(2027, 2, 15), LocalDate.of(2027, 6, 25));
            assertFalse(validator.validate(invalidRange).isEmpty());
            assertTrue(validator.validate(validRange).isEmpty());
        }
    }

    private PracticaRequest practica(LocalDate inicio, LocalDate termino) {
        return new PracticaRequest(
                inicio,
                termino,
                "Soporte técnico y mantención de equipos",
                new EmpresaRequest("761234560", "Tecnologías del Sur", "Av. Libertad 123",
                        "+56412345678", "contacto@tecsur.cl"),
                new JefeDirectoRequest("María Pérez", "+56987654321"),
                2L,
                null);
    }
}
