package com.practicas.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.envers.repository.config.EnableEnversRepositories;

@SpringBootApplication
@EnableEnversRepositories
public class PracticasApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(PracticasApiApplication.class, args);
	}
}
