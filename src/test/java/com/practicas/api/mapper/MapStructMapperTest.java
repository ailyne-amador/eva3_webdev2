package com.practicas.api.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.practicas.api.dto.request.EmpresaRequest;
import com.practicas.api.dto.request.EstudianteRequest;
import com.practicas.api.dto.request.JefeDirectoRequest;
import com.practicas.api.dto.request.PracticaRequest;
import com.practicas.api.dto.request.PracticaUpdateRequest;
import com.practicas.api.dto.request.ProfesorRequest;
import com.practicas.api.model.Curso;
import com.practicas.api.model.Estudiante;
import com.practicas.api.model.Practica;
import com.practicas.api.model.Profesor;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class MapStructMapperTest {
    private final EstudianteMapper estudianteMapper = new EstudianteMapperImpl();
    private final EmpresaMapper empresaMapper = new EmpresaMapperImpl();
    private final ProfesorMapper profesorMapper = new ProfesorMapperImpl();
    private final PracticaMapper practicaMapper = new PracticaMapperImpl(
            estudianteMapper, empresaMapper, profesorMapper);

    @Test
    void mapsPracticeAndNormalizesRutsAndEmails() {
        EstudianteRequest estudianteRequest = new EstudianteRequest(
                "123456785", "Camila Rojas Soto", "Programación", Curso.CUARTO_B,
                "CAMILA@CORREO.CL", "ClaveSegura123");
        ProfesorRequest profesorRequest = new ProfesorRequest(
                "111111111", "Profesor Demo", "+56911111111",
                "PROFESOR@PRACTICAS.LOCAL", "ClaveSegura123");
        EmpresaRequest empresaRequest = new EmpresaRequest(
                "761234560", "Tecnologías del Sur SpA", "Av. Libertad 123, Concepción",
                "+56412345678", "CONTACTO@TECSUR.CL");
        JefeDirectoRequest jefeDirectoRequest = new JefeDirectoRequest("María Pérez", "+56987654321");
        PracticaRequest request = new PracticaRequest(
                LocalDate.of(2027, 2, 15),
                LocalDate.of(2027, 6, 25),
                "Soporte técnico y mantención de equipos",
                empresaRequest,
                jefeDirectoRequest,
                2L,
                null);

        Estudiante estudiante = estudianteMapper.toEntity(estudianteRequest);
        Profesor profesor = profesorMapper.toEntity(profesorRequest);
        Practica practica = practicaMapper.toEntity(request);

        assertEquals("12.345.678-5", estudiante.getRut());
        assertEquals("camila@correo.cl", estudiante.getCorreo());
        assertEquals("11.111.111-1", profesor.getRut());
        assertEquals("profesor@practicas.local", profesor.getCorreo());
        assertEquals("76.123.456-0", practica.getEmpresa().getRut());
        assertEquals("contacto@tecsur.cl", practica.getEmpresa().getCorreo());
        assertEquals("María Pérez", practica.getJefeDirecto().getNombre());

        practica.setId(5L);
        practica.setEstudiante(estudiante);
        practica.setProfesorSupervisor(profesor);
        practica.setVersion(2L);
        practica.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z"));
        practica.setUpdatedAt(Instant.parse("2026-01-02T00:00:00Z"));
        var response = practicaMapper.toResponse(practica);

        assertEquals("12.345.678-5", response.estudiante().rut());
        assertEquals("76.123.456-0", response.empresa().rut());
        assertEquals("11.111.111-1", response.profesorSupervisor().rut());
        assertEquals(2L, response.version());
        assertEquals(practica.getCreatedAt(), response.createdAt());

        PracticaUpdateRequest update = new PracticaUpdateRequest(
                request.fechaInicio(), request.fechaTermino(), request.descripcionActividades(),
                empresaRequest, jefeDirectoRequest, 3L, 1L);
        var empresaAnterior = practica.getEmpresa();
        practicaMapper.actualizar(update, practica);
        assertEquals(2L, practica.getVersion());
        assertSame(estudiante, practica.getEstudiante());
        assertSame(profesor, practica.getProfesorSupervisor());
        assertNotSame(empresaAnterior, practica.getEmpresa());
        assertEquals("76.123.456-0", practica.getEmpresa().getRut());
    }
}
