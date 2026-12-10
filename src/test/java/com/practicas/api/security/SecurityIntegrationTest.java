package com.practicas.api.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;

import com.practicas.api.dto.request.LoginRequest;
import com.practicas.api.model.Empresa;
import com.practicas.api.model.Rol;
import com.practicas.api.model.Usuario;
import com.practicas.api.repository.EmpresaRepository;
import com.practicas.api.repository.EstudianteRepository;
import com.practicas.api.repository.ProfesorRepository;
import com.practicas.api.repository.UsuarioRepository;
import com.practicas.api.service.AuthService;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
@Import(SecurityIntegrationTest.ProtectedTestController.class)
class SecurityIntegrationTest {

    private static final String TEST_JWT_SECRET = "fase5-test-key-for-hs256-1234567890";
    private static final String CORREO = "estudiante@test.cl";
    private static final String PASSWORD = "ClaveSegura123";

    @Container
    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17")
            .withDatabaseName("practicas")
            .withUsername("test")
            .withPassword("test");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EstudianteRepository estudianteRepository;

    @Autowired
    private ProfesorRepository profesorRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthService authService;

    @Autowired
    private JwtEncoder jwtEncoder;

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        properties.add("spring.datasource.username", POSTGRES::getUsername);
        properties.add("spring.datasource.password", POSTGRES::getPassword);
        properties.add("app.jwt.secret", () -> TEST_JWT_SECRET);
        properties.add("app.jwt.expiracion-minutos", () -> "60");
    }

    @BeforeEach
    void prepararUsuario() {
        SecurityContextHolder.clearContext();
        estudianteRepository.deleteAll();
        profesorRepository.deleteAll();
        usuarioRepository.deleteAll();
        usuarioRepository.saveAndFlush(Usuario.builder()
                .username(CORREO)
                .passwordHash(passwordEncoder.encode(PASSWORD))
                .rol(Rol.ESTUDIANTE)
                .build());
    }

    @Test
    void loginCorrectoDevuelveTokenYPermiteLeerUsuarioActual() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + CORREO + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.expiraEnSegundos").value(3600))
                .andExpect(jsonPath("$.rol").value("ESTUDIANTE"));

        String token = authService.login(new LoginRequest(CORREO, PASSWORD)).token();
        mockMvc.perform(get("/api/test/protegido")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string("ok"));
        mockMvc.perform(get("/api/test/usuario")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.rol").value("ESTUDIANTE"))
                .andExpect(jsonPath("$.correo").value(CORREO));
    }

    @Test
    void loginIncorrectoResponde401Generico() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + CORREO + "\",\"password\":\"incorrecta\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Credenciales inválidas."));
    }

    @Test
    void rutasProtegidasRechazanTokenAusenteAlteradoYExpirado() throws Exception {
        mockMvc.perform(get("/api/test/protegido"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        Instant ahora = Instant.now();
        String valido = generarToken(Rol.ESTUDIANTE, ahora.minusSeconds(60), ahora.plusSeconds(600));
        String alterado = alterarFirma(valido);
        mockMvc.perform(get("/api/test/protegido")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alterado))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        String expirado = generarToken(Rol.ESTUDIANTE, ahora.minusSeconds(7200), ahora.minusSeconds(3600));
        mockMvc.perform(get("/api/test/protegido")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expirado))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void rolInsuficienteResponde403ComoProblemDetail() throws Exception {
        String token = authService.login(new LoginRequest(CORREO, PASSWORD)).token();
        mockMvc.perform(get("/api/test/profesor")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void auditoriaUsaElCorreoDelToken() throws Exception {
        String token = authService.login(new LoginRequest(CORREO, PASSWORD)).token();
        mockMvc.perform(post("/api/test/auditoria")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdBy").value(CORREO))
                .andExpect(jsonPath("$.updatedBy").value(CORREO));
    }

    @Test
    void auditoriaUsaSystemCuandoNoHayUsuarioAutenticado() {
        SecurityContextHolder.clearContext();
        Empresa empresa = empresaRepository.saveAndFlush(Empresa.builder()
                .rut("76.123.456-0")
                .nombre("Empresa de auditoría")
                .direccion("Calle de prueba 123")
                .telefono("+56911111111")
                .correo("empresa@test.cl")
                .build());

        assertEquals("system", empresa.getCreatedBy());
        assertEquals("system", empresa.getUpdatedBy());
    }

    private String generarToken(Rol rol, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(CORREO)
                .claim("uid", 1L)
                .claim("rol", rol.name())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .build();
        return jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    private String alterarFirma(String token) {
        String[] partes = token.split("\\.");
        String firma = partes[2];
        String primerCaracter = firma.charAt(0) == 'A' ? "B" : "A";
        return partes[0] + "." + partes[1] + "." + primerCaracter + firma.substring(1);
    }

    @RestController
    public static class ProtectedTestController {

        private final UsuarioActual usuarioActual;
        private final EmpresaRepository empresaRepository;

        public ProtectedTestController(UsuarioActual usuarioActual, EmpresaRepository empresaRepository) {
            this.usuarioActual = usuarioActual;
            this.empresaRepository = empresaRepository;
        }

        @GetMapping("/api/test/protegido")
        public String protegido() {
            return "ok";
        }

        @GetMapping("/api/test/usuario")
        public Map<String, Object> usuario() {
            return Map.of("id", usuarioActual.id(), "rol", usuarioActual.rol(), "correo", usuarioActual.correo());
        }

        @GetMapping("/api/test/profesor")
        @PreAuthorize("hasRole('PROFESOR')")
        public String profesor() {
            return "ok";
        }

        @PostMapping("/api/test/auditoria")
        public Map<String, String> auditoria() {
            Empresa empresa = empresaRepository.saveAndFlush(Empresa.builder()
                    .rut("76.123.456-0")
                    .nombre("Empresa de auditoría")
                    .direccion("Calle de prueba 123")
                    .telefono("+56911111111")
                    .correo("empresa@test.cl")
                    .build());
            return Map.of("createdBy", empresa.getCreatedBy(), "updatedBy", empresa.getUpdatedBy());
        }
    }
}
