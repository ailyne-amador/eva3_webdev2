package com.practicas.api.service.impl;

import java.util.List;
import java.util.Objects;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.practicas.api.audit.RevisionAuditoria;
import com.practicas.api.dto.request.PracticaRequest;
import com.practicas.api.dto.request.PracticaUpdateRequest;
import com.practicas.api.dto.response.PracticaResponse;
import com.practicas.api.dto.response.PracticaRevisionResponse;
import com.practicas.api.exception.AccesoDenegadoException;
import com.practicas.api.exception.ConflictoNegocioException;
import com.practicas.api.exception.RecursoNoEncontradoException;
import com.practicas.api.exception.SolicitudInvalidaException;
import com.practicas.api.mapper.PracticaMapper;
import com.practicas.api.mapper.EmpresaMapper;
import com.practicas.api.model.Empresa;
import com.practicas.api.model.Estudiante;
import com.practicas.api.model.Practica;
import com.practicas.api.model.Profesor;
import com.practicas.api.model.Rol;
import com.practicas.api.repository.EmpresaRepository;
import com.practicas.api.repository.EstudianteRepository;
import com.practicas.api.repository.PracticaRepository;
import com.practicas.api.repository.ProfesorRepository;
import com.practicas.api.security.UsuarioActual;
import com.practicas.api.service.PracticaService;

@Service
@Transactional(readOnly = true)
public class PracticaServiceImpl implements PracticaService {

    private final PracticaRepository practicaRepository;
    private final EstudianteRepository estudianteRepository;
    private final ProfesorRepository profesorRepository;
    private final EmpresaRepository empresaRepository;
    private final PracticaMapper practicaMapper;
    private final EmpresaMapper empresaMapper;
    private final UsuarioActual usuarioActual;

    public PracticaServiceImpl(
            PracticaRepository practicaRepository,
            EstudianteRepository estudianteRepository,
            ProfesorRepository profesorRepository,
            EmpresaRepository empresaRepository,
            PracticaMapper practicaMapper,
            EmpresaMapper empresaMapper,
            UsuarioActual usuarioActual) {
        this.practicaRepository = practicaRepository;
        this.estudianteRepository = estudianteRepository;
        this.profesorRepository = profesorRepository;
        this.empresaRepository = empresaRepository;
        this.practicaMapper = practicaMapper;
        this.empresaMapper = empresaMapper;
        this.usuarioActual = usuarioActual;
    }

    // Empresa y práctica se guardan juntas; UNIQUE evita altas dobles.
    @Override
    @Transactional(rollbackFor = Exception.class)
    public PracticaResponse crear(PracticaRequest request) {
        try {
            Estudiante estudiante = resolverEstudiante(request.estudianteId());
            if (practicaRepository.existsByEstudianteId(estudiante.getId())) {
                throw new ConflictoNegocioException("El estudiante ya tiene una práctica asignada.");
            }
            Profesor supervisor = profesorRepository.findById(request.profesorSupervisorId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Profesor supervisor no encontrado."));

            Practica practica = practicaMapper.toEntity(request);
            practica.setEstudiante(estudiante);
            practica.setProfesorSupervisor(supervisor);
            practica.setEmpresa(resolverEmpresa(practica.getEmpresa(), false));
            return practicaMapper.toResponse(practicaRepository.saveAndFlush(practica));
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictoNegocioException("La práctica o empresa ya existe.", exception);
        }
    }

    @Override
    public List<PracticaResponse> listar() {
        if (usuarioActual.rol() == Rol.ESTUDIANTE) {
            Estudiante estudiante = estudianteRepository.findByUsuarioId(usuarioActual.id())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Estudiante no encontrado."));
            return practicaRepository.findByEstudianteId(estudiante.getId())
                    .map(practica -> List.of(practicaMapper.toResponse(practica)))
                    .orElseGet(List::of);
        }
        return practicaRepository.findAll().stream().map(practicaMapper::toResponse).toList();
    }

    @Override
    public PracticaResponse buscarPorId(Long id) {
        Practica practica = obtenerPractica(id);
        if (usuarioActual.rol() == Rol.ESTUDIANTE
                && !Objects.equals(practica.getEstudiante().getUsuario().getId(), usuarioActual.id())) {
            throw new RecursoNoEncontradoException("Práctica no encontrada.");
        }
        return practicaMapper.toResponse(practica);
    }

    @Override
    public List<PracticaRevisionResponse> historial(Long id) {
        var revisiones = practicaRepository.findRevisions(id);
        if (revisiones.isEmpty()) {
            throw new RecursoNoEncontradoException("Historial de práctica no encontrado.");
        }
        return revisiones.stream()
                .map(revision -> {
                    var metadata = revision.getMetadata();
                    RevisionAuditoria auditoria = metadata.getDelegate();
                    return new PracticaRevisionResponse(
                            metadata.getRevisionNumber().orElseThrow(),
                            metadata.getRevisionInstant().orElseThrow(),
                            auditoria.getUsuario(),
                            metadata.getRevisionType(),
                            practicaMapper.toResponse(revision.getEntity()));
                })
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public PracticaResponse actualizar(Long id, PracticaUpdateRequest request) {
        requerirProfesor();
        try {
            Practica practica = obtenerPractica(id);
            if (!Objects.equals(practica.getVersion(), request.version())) {
                throw new ConflictoNegocioException("La práctica fue modificada por otro usuario.");
            }
            Profesor supervisor = profesorRepository.findById(request.profesorSupervisorId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Profesor supervisor no encontrado."));

            practicaMapper.actualizar(request, practica);
            practica.setProfesorSupervisor(supervisor);
            practica.setEmpresa(resolverEmpresa(empresaMapper.toEntity(request.empresa()), true));
            return practicaMapper.toResponse(practicaRepository.saveAndFlush(practica));
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictoNegocioException("La práctica no se pudo actualizar por un conflicto de datos.", exception);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void eliminar(Long id) {
        requerirProfesor();
        Practica practica = obtenerPractica(id);
        practicaRepository.delete(practica);
        practicaRepository.flush();
    }

    private Estudiante resolverEstudiante(Long estudianteId) {
        if (usuarioActual.rol() == Rol.ESTUDIANTE) {
            Estudiante estudiante = estudianteRepository.findByUsuarioId(usuarioActual.id())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Estudiante no encontrado."));
            if (estudianteId != null && !estudianteId.equals(estudiante.getId())) {
                throw new AccesoDenegadoException("Un estudiante solo puede crear su propia práctica.");
            }
            return estudiante;
        }
        if (estudianteId == null) {
            throw new SolicitudInvalidaException("El estudianteId es obligatorio para un profesor.");
        }
        return estudianteRepository.findById(estudianteId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Estudiante no encontrado."));
    }

    private Empresa resolverEmpresa(Empresa solicitada, boolean actualizarExistente) {
        return empresaRepository.findByRut(solicitada.getRut())
                .map(empresa -> {
                    if (actualizarExistente) {
                        empresa.setNombre(solicitada.getNombre());
                        empresa.setDireccion(solicitada.getDireccion());
                        empresa.setTelefono(solicitada.getTelefono());
                        empresa.setCorreo(solicitada.getCorreo());
                    }
                    return empresa;
                })
                .orElseGet(() -> empresaRepository.saveAndFlush(solicitada));
    }

    private void requerirProfesor() {
        if (usuarioActual.rol() != Rol.PROFESOR) {
            throw new AccesoDenegadoException("Solo un profesor puede modificar o eliminar prácticas.");
        }
    }

    private Practica obtenerPractica(Long id) {
        return practicaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Práctica no encontrada."));
    }
}
