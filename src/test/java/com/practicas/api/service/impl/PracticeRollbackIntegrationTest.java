package com.practicas.api.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDate;

import com.practicas.api.dto.request.EmpresaRequest;
import com.practicas.api.dto.request.JefeDirectoRequest;
import com.practicas.api.dto.request.PracticaRequest;
import com.practicas.api.model.Rol;
import com.practicas.api.repository.EmpresaRepository;
import com.practicas.api.repository.EstudianteRepository;
import com.practicas.api.repository.PracticaRepository;
import com.practicas.api.repository.ProfesorRepository;
import com.practicas.api.security.UsuarioActual;
import com.practicas.api.service.PracticaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@Testcontainers
@ActiveProfiles("dev")
class PracticeRollbackIntegrationTest {

    private static final String TEST_JWT_SECRET = "fase6-test-key-for-hs256-1234567890";

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17")
            .withDatabaseName("practicas")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private PracticaService practicaService;

    @Autowired
    private EstudianteRepository estudianteRepository;

    @Autowired
    private ProfesorRepository profesorRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    @Qualifier("seeder")
    private CommandLineRunner seeder;

    @MockitoBean
    private PracticaRepository practicaRepository;

    @MockitoBean
    private UsuarioActual usuarioActual;

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        properties.add("spring.datasource.username", POSTGRES::getUsername);
        properties.add("spring.datasource.password", POSTGRES::getPassword);
        properties.add("app.jwt.secret", () -> TEST_JWT_SECRET);
        properties.add("SEED_PASSWORD", () -> "test-seed-password");
    }

    @Test
    void seederDevEsIdempotente() throws Exception {
        long estudiantes = estudianteRepository.count();
        long profesores = profesorRepository.count();

        seeder.run();

        assertTrue(estudianteRepository.existsByCorreo("estudiante@practicas.local"));
        assertTrue(profesorRepository.existsByCorreo("profesor@practicas.local"));
        assertEquals(estudiantes, estudianteRepository.count());
        assertEquals(profesores, profesorRepository.count());
    }

    @Test
    void unaFallaAlGuardarLaPracticaRevierteLaEmpresaNueva() {
        Long estudianteId = estudianteRepository.findByCorreo("estudiante@practicas.local").orElseThrow().getId();
        Long profesorId = profesorRepository.findByCorreo("profesor@practicas.local").orElseThrow().getId();
        when(usuarioActual.rol()).thenReturn(Rol.PROFESOR);
        when(practicaRepository.existsByEstudianteId(estudianteId)).thenReturn(false);
        when(practicaRepository.saveAndFlush(any()))
                .thenThrow(new IllegalStateException("Falla simulada al guardar la práctica"));

        assertThrows(IllegalStateException.class, () -> practicaService.crear(request(estudianteId, profesorId)));

        assertTrue(empresaRepository.findByRut("76.123.456-0").isEmpty());
    }

    private static PracticaRequest request(Long estudianteId, Long profesorId) {
        return new PracticaRequest(
                LocalDate.of(2027, 2, 15),
                LocalDate.of(2027, 6, 25),
                "Soporte técnico a usuarios y mantención de equipos.",
                new EmpresaRequest("761234560", "Empresa transaccional", "Av. Libertad 123", "+56412345678", "empresa@test.cl"),
                new JefeDirectoRequest("María Pérez", "+56987654321"),
                profesorId,
                estudianteId);
    }
}
