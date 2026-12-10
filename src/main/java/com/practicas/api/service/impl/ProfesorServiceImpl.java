package com.practicas.api.service.impl;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.practicas.api.dto.request.ProfesorRequest;
import com.practicas.api.dto.response.ProfesorResponse;
import com.practicas.api.exception.ConflictoNegocioException;
import com.practicas.api.exception.RecursoNoEncontradoException;
import com.practicas.api.mapper.ProfesorMapper;
import com.practicas.api.model.Profesor;
import com.practicas.api.model.Rol;
import com.practicas.api.model.Usuario;
import com.practicas.api.repository.ProfesorRepository;
import com.practicas.api.repository.UsuarioRepository;
import com.practicas.api.service.ProfesorService;

@Service
@Transactional(readOnly = true)
public class ProfesorServiceImpl implements ProfesorService {

    private final ProfesorRepository profesorRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProfesorMapper profesorMapper;
    private final PasswordEncoder passwordEncoder;

    public ProfesorServiceImpl(
            ProfesorRepository profesorRepository,
            UsuarioRepository usuarioRepository,
            ProfesorMapper profesorMapper,
            PasswordEncoder passwordEncoder) {
        this.profesorRepository = profesorRepository;
        this.usuarioRepository = usuarioRepository;
        this.profesorMapper = profesorMapper;
        this.passwordEncoder = passwordEncoder;
    }

    // Usuario y perfil se crean juntos para evitar registros huérfanos.
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ProfesorResponse registrar(ProfesorRequest request) {
        Profesor profesor = profesorMapper.toEntity(request);
        String correo = profesor.getCorreo();
        if (profesorRepository.existsByRut(profesor.getRut())
                || profesorRepository.existsByCorreo(correo)
                || usuarioRepository.existsByUsername(correo)) {
            throw new ConflictoNegocioException("El RUT o correo ya está registrado.");
        }

        try {
            Usuario usuario = usuarioRepository.saveAndFlush(Usuario.builder()
                    .username(correo)
                    .passwordHash(passwordEncoder.encode(request.password()))
                    .rol(Rol.PROFESOR)
                    .build());
            profesor.setUsuario(usuario);
            return profesorMapper.toResponse(profesorRepository.saveAndFlush(profesor));
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictoNegocioException("El RUT o correo ya está registrado.", exception);
        }
    }

    @Override
    public ProfesorResponse buscarPorId(Long id) {
        Profesor profesor = profesorRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Profesor no encontrado."));
        return profesorMapper.toResponse(profesor);
    }

    @Override
    public List<ProfesorResponse> listar() {
        return profesorRepository.findAll().stream().map(profesorMapper::toResponse).toList();
    }
}
