package com.practicas.api.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.history.RevisionRepository;

import com.practicas.api.model.Practica;

public interface PracticaRepository extends JpaRepository<Practica, Long>, RevisionRepository<Practica, Long, Integer> {

    boolean existsByEstudianteId(Long estudianteId);

    Optional<Practica> findByEstudianteId(Long estudianteId);

    @Override
    @EntityGraph(attributePaths = {"estudiante", "empresa", "profesorSupervisor"})
    List<Practica> findAll();
}
