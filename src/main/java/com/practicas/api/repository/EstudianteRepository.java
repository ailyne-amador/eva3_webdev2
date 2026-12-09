package com.practicas.api.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.practicas.api.model.Estudiante;

public interface EstudianteRepository extends JpaRepository<Estudiante, Long> {

    Optional<Estudiante> findByCorreo(String correo);

    boolean existsByCorreo(String correo);

    Optional<Estudiante> findByRut(String rut);

    boolean existsByRut(String rut);

    Optional<Estudiante> findByUsuarioId(Long usuarioId);
}
