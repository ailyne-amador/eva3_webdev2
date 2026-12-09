package com.practicas.api.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.practicas.api.model.Profesor;

public interface ProfesorRepository extends JpaRepository<Profesor, Long> {

    Optional<Profesor> findByCorreo(String correo);

    boolean existsByCorreo(String correo);

    Optional<Profesor> findByRut(String rut);

    boolean existsByRut(String rut);

    Optional<Profesor> findByUsuarioId(Long usuarioId);
}
