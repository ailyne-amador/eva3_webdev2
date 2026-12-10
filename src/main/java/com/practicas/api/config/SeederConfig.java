package com.practicas.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.practicas.api.dto.request.EstudianteRequest;
import com.practicas.api.dto.request.ProfesorRequest;
import com.practicas.api.model.Curso;
import com.practicas.api.repository.EstudianteRepository;
import com.practicas.api.repository.ProfesorRepository;
import com.practicas.api.service.EstudianteService;
import com.practicas.api.service.ProfesorService;

@Configuration
@Profile("dev")
public class SeederConfig {

    @Bean
    CommandLineRunner seeder(
            EstudianteService estudianteService,
            ProfesorService profesorService,
            EstudianteRepository estudianteRepository,
            ProfesorRepository profesorRepository,
            @Value("${app.seed.password}") String password) {
        return args -> {
            if (!profesorRepository.existsByCorreo("profesor@practicas.local")) {
                profesorService.registrar(new ProfesorRequest(
                        "11.111.111-1",
                        "Profesor Demo",
                        "+56911111111",
                        "profesor@practicas.local",
                        password,
                        null));
            }
            if (!estudianteRepository.existsByCorreo("estudiante@practicas.local")) {
                estudianteService.registrar(new EstudianteRequest(
                        "12.345.678-5",
                        "Estudiante Demo",
                        "Programación",
                        Curso.CUARTO_A,
                        "estudiante@practicas.local",
                        password));
            }
        };
    }
}
