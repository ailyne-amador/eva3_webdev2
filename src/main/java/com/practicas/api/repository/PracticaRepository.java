package com.practicas.api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.practicas.api.model.Practica;

public interface PracticaRepository extends JpaRepository<Practica, Long> {

    boolean existsByEstudianteId(Long estudianteId);

    Optional<Practica> findByEstudianteId(Long estudianteId);

    @Override
    @EntityGraph(attributePaths = {"estudiante", "empresa", "profesorSupervisor"})
    List<Practica> findAll();
}
