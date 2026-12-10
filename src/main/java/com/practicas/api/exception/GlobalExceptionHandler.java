package com.practicas.api.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.validation.FieldError;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final System.Logger LOGGER = System.getLogger(GlobalExceptionHandler.class.getName());

    @ExceptionHandler(ConflictoNegocioException.class)
    public ResponseEntity<ProblemDetail> conflictoNegocio(ConflictoNegocioException exception) {
        return problema(HttpStatus.CONFLICT, "Conflicto", exception.getMessage());
    }

    @ExceptionHandler({DataIntegrityViolationException.class, ObjectOptimisticLockingFailureException.class})
    public ResponseEntity<ProblemDetail> conflictoDePersistencia(Exception exception) {
        return problema(HttpStatus.CONFLICT, "Conflicto", "El recurso cambió o ya existe.");
    }

    @ExceptionHandler({AccesoDenegadoException.class, AccessDeniedException.class})
    public ResponseEntity<ProblemDetail> accesoDenegado(Exception exception) {
        String detalle = exception instanceof AccesoDenegadoException
                ? exception.getMessage()
                : "No tienes permiso para acceder a este recurso.";
        return problema(HttpStatus.FORBIDDEN, "Acceso denegado", detalle);
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ProblemDetail> recursoNoEncontrado(RecursoNoEncontradoException exception) {
        return problema(HttpStatus.NOT_FOUND, "Recurso no encontrado", exception.getMessage());
    }

    @ExceptionHandler(SolicitudInvalidaException.class)
    public ResponseEntity<ProblemDetail> solicitudInvalida(SolicitudInvalidaException exception) {
        return problema(HttpStatus.BAD_REQUEST, "Solicitud inválida", exception.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> autenticacionFallida() {
        return problema(HttpStatus.UNAUTHORIZED, "Autenticación fallida", "Credenciales inválidas.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> validacionFallida(MethodArgumentNotValidException exception) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            errores.putIfAbsent(error.getField(), error.getDefaultMessage());
        }
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "La solicitud contiene errores de validación.");
        problem.setTitle("Solicitud inválida");
        problem.setProperty("errores", errores);
        return ResponseEntity.badRequest()
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> cuerpoInvalido() {
        return problema(HttpStatus.BAD_REQUEST, "Solicitud inválida", "El cuerpo de la solicitud no es válido.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> errorInesperado(Exception exception) {
        LOGGER.log(System.Logger.Level.ERROR, "Error inesperado en la API.", exception);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno", "Ocurrió un error inesperado.");
    }

    private ResponseEntity<ProblemDetail> problema(HttpStatus status, String titulo, String detalle) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detalle);
        problem.setTitle(titulo);
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }
}
