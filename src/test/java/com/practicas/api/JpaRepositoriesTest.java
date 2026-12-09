package com.practicas.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import com.practicas.api.model.BaseAuditEntity;
import com.practicas.api.model.Curso;
import com.practicas.api.model.Empresa;
import com.practicas.api.model.Estudiante;
import com.practicas.api.model.JefeDirecto;
import com.practicas.api.model.Practica;
import com.practicas.api.model.Profesor;
import com.practicas.api.model.Rol;
import com.practicas.api.model.Usuario;
import com.practicas.api.repository.EmpresaRepository;
import com.practicas.api.repository.EstudianteRepository;
import com.practicas.api.repository.PracticaRepository;
import com.practicas.api.repository.ProfesorRepository;
import com.practicas.api.repository.UsuarioRepository;

@DataJpaTest
@Testcontainers
class JpaRepositoriesTest {

    private static final Instant AUDIT_DATE = Instant.parse("2026-01-01T00:00:00Z");

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17")
            .withDatabaseName("practicas")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private EstudianteRepository estudianteRepository;

    @Autowired
    private PracticaRepository practicaRepository;

    @Autowired
    private ProfesorRepository profesorRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        properties.add("spring.datasource.username", POSTGRES::getUsername);
        properties.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Test
    void derivedQueriesFindRecordsAndFindAllLoadsToOneRelations() {
        Estudiante estudiante = guardarEstudiante("12.345.678-5", "estudiante@test.cl", "estudiante-user@test.cl");
        Profesor profesor = guardarProfesor("6.000.000-K", "profesor@test.cl", "profesor-user@test.cl");
        Empresa empresa = guardarEmpresa("76.123.456-0");

        assertTrue(usuarioRepository.existsByUsername("estudiante-user@test.cl"));
        assertEquals(estudiante.getUsuario().getId(), usuarioRepository.findByUsername("estudiante-user@test.cl").orElseThrow().getId());

        assertTrue(estudianteRepository.existsByRut(estudiante.getRut()));
        assertTrue(estudianteRepository.existsByCorreo(estudiante.getCorreo()));
        assertEquals(estudiante.getId(), estudianteRepository.findByRut(estudiante.getRut()).orElseThrow().getId());
        assertEquals(estudiante.getId(), estudianteRepository.findByCorreo(estudiante.getCorreo()).orElseThrow().getId());
        assertEquals(estudiante.getId(), estudianteRepository.findByUsuarioId(estudiante.getUsuario().getId()).orElseThrow().getId());

        assertTrue(profesorRepository.existsByRut(profesor.getRut()));
        assertTrue(profesorRepository.existsByCorreo(profesor.getCorreo()));
        assertEquals(profesor.getId(), profesorRepository.findByRut(profesor.getRut()).orElseThrow().getId());
        assertEquals(profesor.getId(), profesorRepository.findByCorreo(profesor.getCorreo()).orElseThrow().getId());
        assertEquals(profesor.getId(), profesorRepository.findByUsuarioId(profesor.getUsuario().getId()).orElseThrow().getId());

        assertTrue(empresaRepository.existsByRut(empresa.getRut()));
        assertEquals(empresa.getId(), empresaRepository.findByRut(empresa.getRut()).orElseThrow().getId());

        assertTrue(practicaRepository.findByEstudianteId(estudiante.getId()).isEmpty());
        Practica practica = guardarPractica(estudiante, empresa, profesor);
        assertTrue(practicaRepository.existsByEstudianteId(estudiante.getId()));
        assertEquals(practica.getId(), practicaRepository.findByEstudianteId(estudiante.getId()).orElseThrow().getId());

        entityManager.clear();
        Practica loaded = practicaRepository.findAll().get(0);
        var persistenceUnitUtil = entityManagerFactory.getPersistenceUnitUtil();
        assertTrue(persistenceUnitUtil.isLoaded(loaded, "estudiante"));
        assertTrue(persistenceUnitUtil.isLoaded(loaded, "empresa"));
        assertTrue(persistenceUnitUtil.isLoaded(loaded, "profesorSupervisor"));
    }

    @Test
    void enforcesUniqueStudentRut() {
        guardarEstudiante("12.345.678-5", "uno@test.cl", "uno-user@test.cl");
        assertThrows(DataIntegrityViolationException.class,
                () -> guardarEstudiante("12.345.678-5", "dos@test.cl", "dos-user@test.cl"));
    }

    @Test
    void enforcesUniqueStudentEmail() {
        guardarEstudiante("12.345.678-5", "alumno@test.cl", "uno-user@test.cl");
        assertThrows(DataIntegrityViolationException.class,
                () -> guardarEstudiante("11.111.111-1", "alumno@test.cl", "dos-user@test.cl"));
    }

    @Test
    void enforcesUniqueProfessorRut() {
        guardarProfesor("6.000.000-K", "uno@test.cl", "uno-user@test.cl");
        assertThrows(DataIntegrityViolationException.class,
                () -> guardarProfesor("6.000.000-K", "dos@test.cl", "dos-user@test.cl"));
    }

    @Test
    void enforcesUniqueProfessorEmail() {
        guardarProfesor("6.000.000-K", "docente@test.cl", "uno-user@test.cl");
        assertThrows(DataIntegrityViolationException.class,
                () -> guardarProfesor("11.111.111-1", "docente@test.cl", "dos-user@test.cl"));
    }

    @Test
    void enforcesUniqueCompanyRut() {
        guardarEmpresa("76.123.456-0");
        assertThrows(DataIntegrityViolationException.class, () -> guardarEmpresa("76.123.456-0"));
    }

    @Test
    void enforcesUniqueUsername() {
        guardarUsuario("usuario@test.cl", Rol.ESTUDIANTE);
        assertThrows(DataIntegrityViolationException.class,
                () -> guardarUsuario("usuario@test.cl", Rol.PROFESOR));
    }

    @Test
    void enforcesOnePracticePerStudent() {
        Estudiante estudiante = guardarEstudiante("12.345.678-5", "estudiante@test.cl", "estudiante-user@test.cl");
        Profesor profesor = guardarProfesor("6.000.000-K", "profesor@test.cl", "profesor-user@test.cl");
        Empresa empresa = guardarEmpresa("76.123.456-0");
        guardarPractica(estudiante, empresa, profesor);

        assertThrows(DataIntegrityViolationException.class,
                () -> guardarPractica(estudiante, empresa, profesor));
    }

    @Test
    void allowsOverlappingPracticesForDifferentStudentsAtSameCompany() {
        Estudiante primero = guardarEstudiante("12.345.678-5", "uno@test.cl", "uno-user@test.cl");
        Estudiante segundo = guardarEstudiante("11.111.111-1", "dos@test.cl", "dos-user@test.cl");
        Profesor profesor = guardarProfesor("6.000.000-K", "profesor@test.cl", "profesor-user@test.cl");
        Empresa empresa = guardarEmpresa("76.123.456-0");

        guardarPractica(primero, empresa, profesor);
        guardarPractica(segundo, empresa, profesor);

        assertEquals(2L, practicaRepository.count());
    }

    private Usuario guardarUsuario(String username, Rol rol) {
        return usuarioRepository.saveAndFlush(Usuario.builder()
                .username(username)
                .passwordHash("hash")
                .rol(rol)
                .build());
    }

    private Estudiante guardarEstudiante(String rut, String correo, String username) {
        Estudiante estudiante = Estudiante.builder()
                .rut(rut)
                .nombreCompleto("Estudiante de prueba")
                .carrera("Programación")
                .curso(Curso.CUARTO_A)
                .correo(correo)
                .usuario(guardarUsuario(username, Rol.ESTUDIANTE))
                .build();
        marcarAuditoria(estudiante);
        return estudianteRepository.saveAndFlush(estudiante);
    }

    private Profesor guardarProfesor(String rut, String correo, String username) {
        Profesor profesor = Profesor.builder()
                .rut(rut)
                .nombreCompleto("Profesor de prueba")
                .telefono("+56911111111")
                .correo(correo)
                .usuario(guardarUsuario(username, Rol.PROFESOR))
                .build();
        marcarAuditoria(profesor);
        return profesorRepository.saveAndFlush(profesor);
    }

    private Empresa guardarEmpresa(String rut) {
        Empresa empresa = Empresa.builder()
                .rut(rut)
                .nombre("Empresa de prueba")
                .direccion("Calle de prueba 123")
                .telefono("+56911111111")
                .correo("empresa@test.cl")
                .build();
        marcarAuditoria(empresa);
        return empresaRepository.saveAndFlush(empresa);
    }

    private Practica guardarPractica(Estudiante estudiante, Empresa empresa, Profesor profesor) {
        Practica practica = Practica.builder()
                .estudiante(estudiante)
                .empresa(empresa)
                .profesorSupervisor(profesor)
                .fechaInicio(LocalDate.of(2027, 2, 15))
                .fechaTermino(LocalDate.of(2027, 6, 25))
                .descripcionActividades("Actividades de prueba para la práctica.")
                .jefeDirecto(JefeDirecto.builder()
                        .nombre("Jefatura de prueba")
                        .telefono("+56911111111")
                        .build())
                .build();
        marcarAuditoria(practica);
        return practicaRepository.saveAndFlush(practica);
    }

    private static void marcarAuditoria(BaseAuditEntity entity) {
        entity.setCreatedAt(AUDIT_DATE);
        entity.setCreatedBy("test");
        entity.setUpdatedAt(AUDIT_DATE);
        entity.setUpdatedBy("test");
    }
}
