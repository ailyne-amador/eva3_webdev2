package com.practicas.api.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import com.practicas.api.dto.request.EmpresaRequest;
import com.practicas.api.dto.request.JefeDirectoRequest;
import com.practicas.api.dto.request.PracticaRequest;
import com.practicas.api.dto.request.PracticaUpdateRequest;
import com.practicas.api.exception.AccesoDenegadoException;
import com.practicas.api.exception.ConflictoNegocioException;
import com.practicas.api.exception.RecursoNoEncontradoException;
import com.practicas.api.exception.SolicitudInvalidaException;
import com.practicas.api.mapper.EmpresaMapperImpl;
import com.practicas.api.mapper.EstudianteMapperImpl;
import com.practicas.api.mapper.PracticaMapperImpl;
import com.practicas.api.mapper.ProfesorMapperImpl;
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
import com.practicas.api.security.UsuarioActual;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class PracticaServiceImplTest {

    @Mock
    private PracticaRepository practicaRepository;

    @Mock
    private EstudianteRepository estudianteRepository;

    @Mock
    private ProfesorRepository profesorRepository;

    @Mock
    private EmpresaRepository empresaRepository;

    @Mock
    private UsuarioActual usuarioActual;

    private PracticaServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new PracticaServiceImpl(
                practicaRepository,
                estudianteRepository,
                profesorRepository,
                empresaRepository,
                new PracticaMapperImpl(new EstudianteMapperImpl(), new EmpresaMapperImpl(), new ProfesorMapperImpl()),
                new EmpresaMapperImpl(),
                usuarioActual);
    }

    @Test
    void estudianteCreaParaSiMismoYNoSobrescribeEmpresaExistente() {
        Estudiante estudiante = estudiante(5L, 100L, "12.345.678-5", "estudiante@test.cl");
        Empresa empresa = empresa(1L, "76.123.456-0", "Empresa guardada");
        when(usuarioActual.rol()).thenReturn(Rol.ESTUDIANTE);
        when(usuarioActual.id()).thenReturn(100L);
        when(estudianteRepository.findByUsuarioId(100L)).thenReturn(Optional.of(estudiante));
        when(practicaRepository.existsByEstudianteId(5L)).thenReturn(false);
        when(profesorRepository.findById(2L)).thenReturn(Optional.of(profesor(2L)));
        when(empresaRepository.findByRut("76.123.456-0")).thenReturn(Optional.of(empresa));
        when(practicaRepository.saveAndFlush(any(Practica.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.crear(request(5L));

        assertEquals(5L, response.estudiante().id());
        assertEquals("76.123.456-0", response.empresa().rut());
        assertEquals("Empresa guardada", response.empresa().nombre());
        assertEquals("Empresa guardada", empresa.getNombre());
        verify(empresaRepository, never()).saveAndFlush(any(Empresa.class));
    }

    @Test
    void estudianteNoPuedeCrearPracticaParaOtro() {
        when(usuarioActual.rol()).thenReturn(Rol.ESTUDIANTE);
        when(usuarioActual.id()).thenReturn(100L);
        when(estudianteRepository.findByUsuarioId(100L))
                .thenReturn(Optional.of(estudiante(5L, 100L, "12.345.678-5", "estudiante@test.cl")));

        assertThrows(AccesoDenegadoException.class, () -> service.crear(request(6L)));

        verifyNoInteractions(practicaRepository, profesorRepository, empresaRepository);
    }

    @Test
    void profesorDebeIndicarEstudiante() {
        when(usuarioActual.rol()).thenReturn(Rol.PROFESOR);

        assertThrows(SolicitudInvalidaException.class, () -> service.crear(request(null)));

        verifyNoInteractions(estudianteRepository, practicaRepository, profesorRepository, empresaRepository);
    }

    @Test
    void estudianteInexistenteProduce404DeDominio() {
        when(usuarioActual.rol()).thenReturn(Rol.PROFESOR);
        when(estudianteRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.crear(request(5L)));

        verifyNoInteractions(practicaRepository, profesorRepository, empresaRepository);
    }

    @Test
    void supervisorInexistenteProduce404DeDominio() {
        when(usuarioActual.rol()).thenReturn(Rol.PROFESOR);
        when(estudianteRepository.findById(5L))
                .thenReturn(Optional.of(estudiante(5L, 100L, "12.345.678-5", "estudiante@test.cl")));
        when(practicaRepository.existsByEstudianteId(5L)).thenReturn(false);
        when(profesorRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class, () -> service.crear(request(5L)));

        verifyNoInteractions(empresaRepository);
        verify(practicaRepository, never()).saveAndFlush(any(Practica.class));
    }

    @Test
    void segundaPracticaDelEstudianteProduceConflicto() {
        when(usuarioActual.rol()).thenReturn(Rol.PROFESOR);
        when(estudianteRepository.findById(5L))
                .thenReturn(Optional.of(estudiante(5L, 100L, "12.345.678-5", "estudiante@test.cl")));
        when(practicaRepository.existsByEstudianteId(5L)).thenReturn(true);

        assertThrows(ConflictoNegocioException.class, () -> service.crear(request(5L)));

        verifyNoInteractions(empresaRepository);
        verify(practicaRepository, never()).saveAndFlush(any(Practica.class));
    }

    @Test
    void permiteSolapeParaEstudiantesDistintosEnLaMismaEmpresa() {
        Estudiante primero = estudiante(5L, 100L, "12.345.678-5", "uno@test.cl");
        Estudiante segundo = estudiante(6L, 101L, "11.111.111-1", "dos@test.cl");
        Empresa empresa = empresa(1L, "76.123.456-0", "Empresa guardada");
        when(usuarioActual.rol()).thenReturn(Rol.PROFESOR);
        when(estudianteRepository.findById(5L)).thenReturn(Optional.of(primero));
        when(estudianteRepository.findById(6L)).thenReturn(Optional.of(segundo));
        when(practicaRepository.existsByEstudianteId(5L)).thenReturn(false);
        when(practicaRepository.existsByEstudianteId(6L)).thenReturn(false);
        when(profesorRepository.findById(2L)).thenReturn(Optional.of(profesor(2L)));
        when(empresaRepository.findByRut("76.123.456-0")).thenReturn(Optional.of(empresa));
        when(practicaRepository.saveAndFlush(any(Practica.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var primera = service.crear(request(5L));
        var segunda = service.crear(request(6L));

        assertEquals(primera.fechaInicio(), segunda.fechaInicio());
        assertEquals(primera.fechaTermino(), segunda.fechaTermino());
        assertEquals(primera.empresa().id(), segunda.empresa().id());
        assertEquals("Empresa guardada", empresa.getNombre());
        verify(practicaRepository, times(2)).saveAndFlush(any(Practica.class));
    }

    @Test
    void rutDeEmpresaSeBuscaNormalizadoYSeCreaSiNoExiste() {
        when(usuarioActual.rol()).thenReturn(Rol.PROFESOR);
        when(estudianteRepository.findById(5L))
                .thenReturn(Optional.of(estudiante(5L, 100L, "12.345.678-5", "estudiante@test.cl")));
        when(practicaRepository.existsByEstudianteId(5L)).thenReturn(false);
        when(profesorRepository.findById(2L)).thenReturn(Optional.of(profesor(2L)));
        when(empresaRepository.findByRut("76.123.456-0")).thenReturn(Optional.empty());
        when(empresaRepository.saveAndFlush(any(Empresa.class))).thenAnswer(invocation -> {
            Empresa empresa = invocation.getArgument(0);
            empresa.setId(3L);
            return empresa;
        });
        when(practicaRepository.saveAndFlush(any(Practica.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.crear(request(5L));

        assertEquals(3L, response.empresa().id());
        verify(empresaRepository).findByRut("76.123.456-0");
    }

    @Test
    void violacionDeUnicidadConcurrenteSeTraduceAConflicto() {
        when(usuarioActual.rol()).thenReturn(Rol.PROFESOR);
        when(estudianteRepository.findById(5L))
                .thenReturn(Optional.of(estudiante(5L, 100L, "12.345.678-5", "estudiante@test.cl")));
        when(practicaRepository.existsByEstudianteId(5L)).thenReturn(false);
        when(profesorRepository.findById(2L)).thenReturn(Optional.of(profesor(2L)));
        when(empresaRepository.findByRut("76.123.456-0"))
                .thenReturn(Optional.of(empresa(1L, "76.123.456-0", "Empresa guardada")));
        when(practicaRepository.saveAndFlush(any(Practica.class)))
                .thenThrow(new DataIntegrityViolationException("unique"));

        assertThrows(ConflictoNegocioException.class, () -> service.crear(request(5L)));
    }

    @Test
    void estudianteNoVeUnaPracticaAjena() {
        Estudiante ajeno = estudiante(5L, 200L, "12.345.678-5", "ajeno@test.cl");
        Practica practica = practica(10L, ajeno, profesor(2L), empresa(1L, "76.123.456-0", "Empresa"), 1L);
        when(usuarioActual.rol()).thenReturn(Rol.ESTUDIANTE);
        when(usuarioActual.id()).thenReturn(100L);
        when(practicaRepository.findById(10L)).thenReturn(Optional.of(practica));

        assertThrows(RecursoNoEncontradoException.class, () -> service.buscarPorId(10L));
    }

    @Test
    void estudianteListaSoloSuPractica() {
        Estudiante estudiante = estudiante(5L, 100L, "12.345.678-5", "estudiante@test.cl");
        Practica practica = practica(10L, estudiante, profesor(2L), empresa(1L, "76.123.456-0", "Empresa"), 1L);
        when(usuarioActual.rol()).thenReturn(Rol.ESTUDIANTE);
        when(usuarioActual.id()).thenReturn(100L);
        when(estudianteRepository.findByUsuarioId(100L)).thenReturn(Optional.of(estudiante));
        when(practicaRepository.findByEstudianteId(5L)).thenReturn(Optional.of(practica));

        var response = service.listar();

        assertEquals(1, response.size());
        assertEquals(10L, response.getFirst().id());
        verify(practicaRepository, never()).findAll();
    }

    @Test
    void versionDesactualizadaProduceConflicto() {
        Practica practica = practica(10L, estudiante(5L, 100L, "12.345.678-5", "estudiante@test.cl"),
                profesor(2L), empresa(1L, "76.123.456-0", "Empresa"), 3L);
        when(usuarioActual.rol()).thenReturn(Rol.PROFESOR);
        when(practicaRepository.findById(10L)).thenReturn(Optional.of(practica));

        assertThrows(ConflictoNegocioException.class, () -> service.actualizar(10L, updateRequest(2L, 2L)));

        verify(practicaRepository, never()).saveAndFlush(any(Practica.class));
    }

    @Test
    void profesorPuedeActualizarDatosDeEmpresaAlEditarPractica() {
        Estudiante estudiante = estudiante(5L, 100L, "12.345.678-5", "estudiante@test.cl");
        Profesor profesorAnterior = profesor(2L);
        Profesor profesorNuevo = profesor(3L);
        Empresa empresa = empresa(1L, "76.123.456-0", "Nombre antiguo");
        Practica practica = practica(10L, estudiante, profesorAnterior, empresa, 3L);
        when(usuarioActual.rol()).thenReturn(Rol.PROFESOR);
        when(practicaRepository.findById(10L)).thenReturn(Optional.of(practica));
        when(profesorRepository.findById(3L)).thenReturn(Optional.of(profesorNuevo));
        when(empresaRepository.findByRut("76.123.456-0")).thenReturn(Optional.of(empresa));
        when(practicaRepository.saveAndFlush(any(Practica.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.actualizar(10L, updateRequest(3L, 3L));

        assertEquals("Nombre actualizado", response.empresa().nombre());
        assertEquals(1L, response.empresa().id());
        assertEquals(5L, response.estudiante().id());
        assertEquals(3L, response.profesorSupervisor().id());
    }

    private static PracticaRequest request(Long estudianteId) {
        return new PracticaRequest(
                LocalDate.of(2027, 2, 15),
                LocalDate.of(2027, 6, 25),
                "Soporte técnico a usuarios y mantención de equipos.",
                new EmpresaRequest("761234560", "Empresa solicitada", "Av. Libertad 123", "+56412345678", "contacto@test.cl"),
                new JefeDirectoRequest("María Pérez", "+56987654321"),
                2L,
                estudianteId);
    }

    private static PracticaUpdateRequest updateRequest(Long profesorId, Long version) {
        return new PracticaUpdateRequest(
                LocalDate.of(2027, 2, 15),
                LocalDate.of(2027, 6, 25),
                "Soporte técnico actualizado para usuarios y equipos.",
                new EmpresaRequest("761234560", "Nombre actualizado", "Dirección nueva", "+56412345678", "nuevo@test.cl"),
                new JefeDirectoRequest("Jefatura nueva", "+56987654321"),
                profesorId,
                version);
    }

    private static Estudiante estudiante(Long id, Long usuarioId, String rut, String correo) {
        Usuario usuario = Usuario.builder()
                .id(usuarioId)
                .username(correo)
                .passwordHash("hash")
                .rol(Rol.ESTUDIANTE)
                .build();
        return Estudiante.builder()
                .id(id)
                .rut(rut)
                .nombreCompleto("Estudiante de prueba")
                .carrera("Programación")
                .curso(Curso.CUARTO_A)
                .correo(correo)
                .usuario(usuario)
                .build();
    }

    private static Profesor profesor(Long id) {
        return Profesor.builder()
                .id(id)
                .rut(id == 2L ? "11.111.111-1" : "6.000.000-K")
                .nombreCompleto("Profesor de prueba")
                .telefono("+56911111111")
                .correo("profesor" + id + "@test.cl")
                .build();
    }

    private static Empresa empresa(Long id, String rut, String nombre) {
        return Empresa.builder()
                .id(id)
                .rut(rut)
                .nombre(nombre)
                .direccion("Calle de prueba 123")
                .telefono("+56911111111")
                .correo("empresa@test.cl")
                .build();
    }

    private static Practica practica(
            Long id, Estudiante estudiante, Profesor profesor, Empresa empresa, Long version) {
        Practica practica = Practica.builder()
                .id(id)
                .estudiante(estudiante)
                .empresa(empresa)
                .profesorSupervisor(profesor)
                .fechaInicio(LocalDate.of(2027, 2, 15))
                .fechaTermino(LocalDate.of(2027, 6, 25))
                .descripcionActividades("Actividades de prueba para la práctica.")
                .jefeDirecto(JefeDirecto.builder().nombre("Jefatura").telefono("+56911111111").build())
                .build();
        practica.setVersion(version);
        return practica;
    }
}
