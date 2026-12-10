package com.practicas.api.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.practicas.api.dto.request.ProfesorRequest;
import com.practicas.api.exception.ConflictoNegocioException;
import com.practicas.api.mapper.ProfesorMapperImpl;
import com.practicas.api.model.Profesor;
import com.practicas.api.model.Rol;
import com.practicas.api.model.Usuario;
import com.practicas.api.repository.ProfesorRepository;
import com.practicas.api.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class ProfesorServiceImplTest {

    @Mock
    private ProfesorRepository profesorRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private ProfesorServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ProfesorServiceImpl(
                profesorRepository,
                usuarioRepository,
                new ProfesorMapperImpl(),
                passwordEncoder);
    }

    @Test
    void registraProfesorConRutCorreoYPasswordNormalizados() {
        ProfesorRequest request = request();
        when(profesorRepository.existsByRut("11.111.111-1")).thenReturn(false);
        when(profesorRepository.existsByCorreo("profesor@correo.cl")).thenReturn(false);
        when(usuarioRepository.existsByUsername("profesor@correo.cl")).thenReturn(false);
        when(passwordEncoder.encode(request.password())).thenReturn("bcrypt-hash");
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenAnswer(invocation -> {
            Usuario usuario = invocation.getArgument(0);
            usuario.setId(1L);
            return usuario;
        });
        when(profesorRepository.saveAndFlush(any(Profesor.class))).thenAnswer(invocation -> {
            Profesor profesor = invocation.getArgument(0);
            profesor.setId(2L);
            return profesor;
        });

        var response = service.registrar(request);

        assertEquals(2L, response.id());
        assertEquals("11.111.111-1", response.rut());
        assertEquals("profesor@correo.cl", response.correo());
        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).saveAndFlush(usuarioCaptor.capture());
        assertEquals("bcrypt-hash", usuarioCaptor.getValue().getPasswordHash());
        assertEquals(Rol.PROFESOR, usuarioCaptor.getValue().getRol());
        ArgumentCaptor<Profesor> profesorCaptor = ArgumentCaptor.forClass(Profesor.class);
        verify(profesorRepository).saveAndFlush(profesorCaptor.capture());
        assertEquals(usuarioCaptor.getValue(), profesorCaptor.getValue().getUsuario());
    }

    @Test
    void correoDeUsuarioExistenteProduceConflicto() {
        when(profesorRepository.existsByRut("11.111.111-1")).thenReturn(false);
        when(profesorRepository.existsByCorreo("profesor@correo.cl")).thenReturn(false);
        when(usuarioRepository.existsByUsername("profesor@correo.cl")).thenReturn(true);

        assertThrows(ConflictoNegocioException.class, () -> service.registrar(request()));

        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
        verify(passwordEncoder, never()).encode(any());
    }

    private static ProfesorRequest request() {
        return new ProfesorRequest(
                "111111111", "Profesor Demo", "+56911111111",
                "PROFESOR@CORREO.CL", "ClaveSegura123", null);
    }
}
