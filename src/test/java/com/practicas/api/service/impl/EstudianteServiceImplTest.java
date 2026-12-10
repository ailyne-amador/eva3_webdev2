package com.practicas.api.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import com.practicas.api.dto.request.EstudianteRequest;
import com.practicas.api.exception.ConflictoNegocioException;
import com.practicas.api.mapper.EstudianteMapperImpl;
import com.practicas.api.model.Curso;
import com.practicas.api.model.Estudiante;
import com.practicas.api.model.Rol;
import com.practicas.api.model.Usuario;
import com.practicas.api.repository.EstudianteRepository;
import com.practicas.api.repository.PracticaRepository;
import com.practicas.api.repository.UsuarioRepository;
import com.practicas.api.security.UsuarioActual;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class EstudianteServiceImplTest {

    @Mock
    private EstudianteRepository estudianteRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PracticaRepository practicaRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private UsuarioActual usuarioActual;

    private EstudianteServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new EstudianteServiceImpl(
                estudianteRepository,
                usuarioRepository,
                practicaRepository,
                new EstudianteMapperImpl(),
                passwordEncoder,
                usuarioActual);
    }

    @Test
    void registraUsuarioYPerfilConCorreoNormalizadoYPasswordEncriptada() {
        EstudianteRequest request = request();
        when(estudianteRepository.existsByRut("12.345.678-5")).thenReturn(false);
        when(estudianteRepository.existsByCorreo("camila@correo.cl")).thenReturn(false);
        when(usuarioRepository.existsByUsername("camila@correo.cl")).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn("bcrypt-hash");
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            usuario.setId(1L);
            return usuario;
        });
        when(estudianteRepository.saveAndFlush(any(Estudiante.class))).thenAnswer(invocation -> {
            Estudiante estudiante = invocation.getArgument(0);
            estudiante.setId(2L);
            return estudiante;
        });

        var response = service.registrar(request);

        assertEquals(2L, response.id());
        assertEquals("12.345.678-5", response.rut());
        assertEquals("camila@correo.cl", response.correo());
        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).saveAndFlush(usuarioCaptor.capture());
        assertEquals("camila@correo.cl", usuarioCaptor.getValue().getUsername());
        assertEquals("bcrypt-hash", usuarioCaptor.getValue().getPasswordHash());
        assertEquals(Rol.ESTUDIANTE, usuarioCaptor.getValue().getRol());
        ArgumentCaptor<Estudiante> estudianteCaptor = ArgumentCaptor.forClass(Estudiante.class);
        verify(estudianteRepository).saveAndFlush(estudianteCaptor.capture());
        assertEquals(usuarioCaptor.getValue(), estudianteCaptor.getValue().getUsuario());
    }

    @Test
    void rutDuplicadoProduceConflictoAntesDeCrearUsuario() {
        when(estudianteRepository.existsByRut("12.345.678-5")).thenReturn(true);

        assertThrows(ConflictoNegocioException.class, () -> service.registrar(request()));

        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void correoDeOtroPerfilProduceConflicto() {
        when(estudianteRepository.existsByRut("12.345.678-5")).thenReturn(false);
        when(estudianteRepository.existsByCorreo("camila@correo.cl")).thenReturn(false);
        when(usuarioRepository.existsByUsername("camila@correo.cl")).thenReturn(true);

        assertThrows(ConflictoNegocioException.class, () -> service.registrar(request()));

        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    void impideEliminarEstudianteConPractica() {
        Estudiante estudiante = estudianteConUsuario();
        when(estudianteRepository.findById(2L)).thenReturn(Optional.of(estudiante));
        when(practicaRepository.existsByEstudianteId(2L)).thenReturn(true);

        assertThrows(ConflictoNegocioException.class, () -> service.eliminar(2L));

        verify(estudianteRepository, never()).delete(any(Estudiante.class));
        verify(usuarioRepository, never()).delete(any(Usuario.class));
    }

    @Test
    void eliminaPerfilAntesQueUsuarioCuandoNoTienePractica() {
        Estudiante estudiante = estudianteConUsuario();
        when(estudianteRepository.findById(2L)).thenReturn(Optional.of(estudiante));
        when(practicaRepository.existsByEstudianteId(2L)).thenReturn(false);

        service.eliminar(2L);

        verify(estudianteRepository).delete(estudiante);
        verify(estudianteRepository).flush();
        verify(usuarioRepository).delete(estudiante.getUsuario());
        verify(usuarioRepository).flush();
    }

    private static EstudianteRequest request() {
        return new EstudianteRequest(
                "123456785", "Camila Rojas Soto", "Programación", Curso.CUARTO_A,
                "CAMILA@CORREO.CL", "ClaveSegura123");
    }

    private static Estudiante estudianteConUsuario() {
        Usuario usuario = Usuario.builder()
                .id(1L)
                .username("estudiante@correo.cl")
                .passwordHash("hash")
                .rol(Rol.ESTUDIANTE)
                .build();
        return Estudiante.builder()
                .id(2L)
                .rut("12.345.678-5")
                .nombreCompleto("Estudiante Demo")
                .carrera("Programación")
                .curso(Curso.CUARTO_A)
                .correo("estudiante@correo.cl")
                .usuario(usuario)
                .build();
    }
}
