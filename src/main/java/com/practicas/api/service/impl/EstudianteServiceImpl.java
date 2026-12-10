package com.practicas.api.service.impl;

import java.util.List;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.practicas.api.dto.request.EstudianteRequest;
import com.practicas.api.dto.request.EstudianteUpdateRequest;
import com.practicas.api.dto.response.EstudianteResponse;
import com.practicas.api.exception.ConflictoNegocioException;
import com.practicas.api.exception.RecursoNoEncontradoException;
import com.practicas.api.mapper.EstudianteMapper;
import com.practicas.api.model.Estudiante;
import com.practicas.api.model.Rol;
import com.practicas.api.model.Usuario;
import com.practicas.api.repository.EstudianteRepository;
import com.practicas.api.repository.PracticaRepository;
import com.practicas.api.repository.UsuarioRepository;
import com.practicas.api.security.UsuarioActual;
import com.practicas.api.service.EstudianteService;
import com.practicas.api.util.RutUtil;

@Service
@Transactional(readOnly = true)
public class EstudianteServiceImpl implements EstudianteService {

    private final EstudianteRepository estudianteRepository;
    private final UsuarioRepository usuarioRepository;
    private final PracticaRepository practicaRepository;
    private final EstudianteMapper estudianteMapper;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioActual usuarioActual;

    public EstudianteServiceImpl(
            EstudianteRepository estudianteRepository,
            UsuarioRepository usuarioRepository,
            PracticaRepository practicaRepository,
            EstudianteMapper estudianteMapper,
            PasswordEncoder passwordEncoder,
            UsuarioActual usuarioActual) {
        this.estudianteRepository = estudianteRepository;
        this.usuarioRepository = usuarioRepository;
        this.practicaRepository = practicaRepository;
        this.estudianteMapper = estudianteMapper;
        this.passwordEncoder = passwordEncoder;
        this.usuarioActual = usuarioActual;
    }

    // Usuario y perfil se crean juntos para evitar registros huérfanos.
    @Override
    @Transactional(rollbackFor = Exception.class)
    public EstudianteResponse registrar(EstudianteRequest request) {
        Estudiante estudiante = estudianteMapper.toEntity(request);
        String correo = estudiante.getCorreo();
        if (estudianteRepository.existsByRut(estudiante.getRut())
                || estudianteRepository.existsByCorreo(correo)
                || usuarioRepository.existsByUsername(correo)) {
            throw new ConflictoNegocioException("El RUT o correo ya está registrado.");
        }

        try {
            Usuario usuario = usuarioRepository.saveAndFlush(Usuario.builder()
                    .username(correo)
                    .passwordHash(passwordEncoder.encode(request.password()))
                    .rol(Rol.ESTUDIANTE)
                    .build());
            estudiante.setUsuario(usuario);
            return estudianteMapper.toResponse(estudianteRepository.saveAndFlush(estudiante));
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictoNegocioException("El RUT o correo ya está registrado.", exception);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EstudianteResponse actualizar(Long id, EstudianteUpdateRequest request) {
        Estudiante estudiante = obtenerEstudiante(id);
        String rut = RutUtil.formatear(request.rut());
        String correo = request.correo().trim().toLowerCase(Locale.ROOT);
        boolean rutDuplicado = estudianteRepository.findByRut(rut)
                .filter(otro -> !otro.getId().equals(id))
                .isPresent();
        boolean correoDuplicado = estudianteRepository.findByCorreo(correo)
                .filter(otro -> !otro.getId().equals(id))
                .isPresent();
        boolean usernameDuplicado = !correo.equals(estudiante.getCorreo())
                && usuarioRepository.existsByUsername(correo);
        if (rutDuplicado || correoDuplicado || usernameDuplicado) {
            throw new ConflictoNegocioException("El RUT o correo ya está registrado.");
        }

        try {
            estudianteMapper.actualizar(request, estudiante);
            estudiante.getUsuario().setUsername(correo);
            return estudianteMapper.toResponse(estudianteRepository.saveAndFlush(estudiante));
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictoNegocioException("El RUT o correo ya está registrado.", exception);
        }
    }

    @Override
    public EstudianteResponse buscarPorId(Long id) {
        return estudianteMapper.toResponse(obtenerEstudiante(id));
    }

    @Override
    public EstudianteResponse buscarActual() {
        Estudiante estudiante = estudianteRepository.findByUsuarioId(usuarioActual.id())
                .orElseThrow(() -> new RecursoNoEncontradoException("Estudiante no encontrado."));
        return estudianteMapper.toResponse(estudiante);
    }

    @Override
    public List<EstudianteResponse> listar() {
        return estudianteRepository.findAll().stream().map(estudianteMapper::toResponse).toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void eliminar(Long id) {
        Estudiante estudiante = obtenerEstudiante(id);
        if (practicaRepository.existsByEstudianteId(id)) {
            throw new ConflictoNegocioException("No se puede eliminar un estudiante con una práctica asignada.");
        }

        Usuario usuario = estudiante.getUsuario();
        try {
            estudianteRepository.delete(estudiante);
            estudianteRepository.flush();
            usuarioRepository.delete(usuario);
            usuarioRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictoNegocioException("No se puede eliminar el estudiante por sus dependencias.", exception);
        }
    }

    private Estudiante obtenerEstudiante(Long id) {
        return estudianteRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estudiante no encontrado."));
    }
}
