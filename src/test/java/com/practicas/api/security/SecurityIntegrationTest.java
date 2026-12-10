package com.practicas.api.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.access.prepost.PreAuthorize;
import tools.jackson.databind.ObjectMapper;

import com.practicas.api.dto.request.EstudianteRequest;
import com.practicas.api.dto.request.LoginRequest;
import com.practicas.api.dto.response.LoginResponse;
import com.practicas.api.dto.request.ProfesorRequest;
import com.practicas.api.dto.response.EstudianteResponse;
import com.practicas.api.dto.response.ProfesorResponse;
import com.practicas.api.model.Curso;
import com.practicas.api.model.Empresa;
import com.practicas.api.model.Rol;
import com.practicas.api.repository.EmpresaRepository;
import com.practicas.api.repository.EstudianteRepository;
import com.practicas.api.repository.PracticaRepository;
import com.practicas.api.repository.ProfesorRepository;
import com.practicas.api.repository.UsuarioRepository;
import com.practicas.api.service.AuthService;
import com.practicas.api.service.EstudianteService;
import com.practicas.api.service.ProfesorService;

@SpringBootTest(properties = "app.registro.codigo-profesor=codigo-prueba")
@AutoConfigureMockMvc
@Testcontainers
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
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EstudianteRepository estudianteRepository;

    @Autowired
    private ProfesorRepository profesorRepository;

    @Autowired
    private EmpresaRepository empresaRepository;


    @Autowired
    private AuthService authService;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private EstudianteService estudianteService;

    @Autowired
    private ProfesorService profesorService;

    @Autowired
    private PracticaRepository practicaRepository;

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
        practicaRepository.deleteAll();
        estudianteRepository.deleteAll();
        profesorRepository.deleteAll();
        empresaRepository.deleteAll();
        usuarioRepository.deleteAll();
        estudianteService.registrar(new EstudianteRequest(
                "12.345.678-5", "Estudiante Test", "Programación", Curso.CUARTO_A, CORREO, PASSWORD));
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
                        .andExpect(jsonPath("$.rol").value("ESTUDIANTE"))
                        .andExpect(jsonPath("$.password").doesNotExist())
                        .andExpect(jsonPath("$.passwordHash").doesNotExist());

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

    @Test
    void registroPublicoCreaEstudianteConRutCanonico() throws Exception {
        mockMvc.perform(post("/api/auth/registro/estudiante")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rut": "6000000k",
                                  "nombreCompleto": "Camila Rojas Soto",
                                  "carrera": "Programación",
                                  "curso": "CUARTO_B",
                                  "correo": "camila.rojas@correo.cl",
                                  "password": "ClaveSegura123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.rut").value("6.000.000-K"))
                .andExpect(jsonPath("$.correo").value("camila.rojas@correo.cl"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());

        assertTrue(estudianteRepository.findByRut("6.000.000-K").isPresent());
    }

    @Test
    void registroPublicoDeProfesorExigeCodigoSiEstaConfigurado() throws Exception {
        String sinCodigo = registroProfesorJson(null);
        String codigoIncorrecto = registroProfesorJson("incorrecto");
        String codigoCorrecto = registroProfesorJson("codigo-prueba");

        mockMvc.perform(post("/api/auth/registro/profesor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(sinCodigo))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/registro/profesor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(codigoIncorrecto))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Código de invitación inválido."));

        mockMvc.perform(post("/api/auth/registro/profesor")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(codigoCorrecto))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.rut").value("11.111.111-1"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void erroresDeValidacionIncluyenCamposEnProblemDetail() throws Exception {
        mockMvc.perform(post("/api/auth/registro/estudiante")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rut": "12.345.678-9",
                                  "nombreCompleto": "Camila Rojas Soto",
                                  "carrera": "Programación",
                                  "curso": "CUARTO_B",
                                  "correo": "camila.rojas@correo.cl",
                                  "password": "ClaveSegura123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errores.rut").exists());
    }

    @Test
    void profesorAdministraEstudiantesYProfesores() throws Exception {
        ProfesorResponse profesor = registrarProfesor("11.111.111-1", "profesor-api@correo.cl");
        String tokenProfesor = token(profesor.correo());
        String tokenEstudiante = token(CORREO);
        String estudianteNuevo = """
                {
                  "rut": "6000000k",
                  "nombreCompleto": "Estudiante Nuevo",
                  "carrera": "Programación",
                  "curso": "CUARTO_B",
                  "correo": "nuevo@correo.cl",
                  "password": "ClaveSegura123"
                }
                """;

        mockMvc.perform(get("/api/estudiantes/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value(CORREO));
        mockMvc.perform(get("/api/estudiantes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/estudiantes/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/estudiantes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(estudianteNuevo))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/estudiantes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(estudianteNuevo))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION))
                .andExpect(jsonPath("$.rut").value("6.000.000-K"));

        Long estudianteId = estudianteRepository.findByCorreo("nuevo@correo.cl").orElseThrow().getId();
        String actualizacion = """
                {
                  "rut": "6000000k",
                  "nombreCompleto": "Estudiante Actualizado",
                  "carrera": "Informática",
                  "curso": "CUARTO_C",
                  "correo": "ACTUALIZADO@CORREO.CL"
                }
                """;

        mockMvc.perform(put("/api/estudiantes/" + estudianteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actualizacion.replace("ACTUALIZADO@CORREO.CL", "ESTUDIANTE@TEST.CL")))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/estudiantes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(get("/api/estudiantes/" + estudianteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("nuevo@correo.cl"));
        mockMvc.perform(put("/api/estudiantes/" + estudianteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actualizacion))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/estudiantes/" + estudianteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/estudiantes/" + estudianteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(actualizacion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rut").value("6.000.000-K"))
                .andExpect(jsonPath("$.correo").value("actualizado@correo.cl"));
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"actualizado@correo.cl\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/profesores")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rut": "761234560",
                                  "nombreCompleto": "Profesor Nuevo",
                                  "telefono": "+56922222222",
                                  "correo": "profesor.nuevo@correo.cl",
                                  "password": "ClaveSegura123"
                                }
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/profesores")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rut": "761234560",
                                  "nombreCompleto": "Profesor Nuevo",
                                  "telefono": "+56922222222",
                                  "correo": "profesor.nuevo@correo.cl",
                                  "password": "ClaveSegura123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION));
        mockMvc.perform(get("/api/profesores")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mockMvc.perform(delete("/api/estudiantes/" + estudianteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/estudiantes/" + estudianteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isNotFound());
    }

    @Test
    void practicasAplicanPermisosYVisibilidadPorRol() throws Exception {
        ProfesorResponse supervisor = registrarProfesor("11.111.111-1", "supervisor@correo.cl");
        String tokenProfesor = token(supervisor.correo());
        String tokenEstudiante = token(CORREO);
        Long estudianteId = estudianteRepository.findByCorreo(CORREO).orElseThrow().getId();
        EstudianteResponse otroEstudiante = registrarEstudiante("6000000k", "otro@correo.cl");

        mockMvc.perform(post("/api/practicas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practicaJson(null, supervisor.id())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        mockMvc.perform(post("/api/practicas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practicaJson(null, supervisor.id())))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION));

        mockMvc.perform(post("/api/practicas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practicaJson(otroEstudiante.id(), supervisor.id())))
                .andExpect(status().isCreated())
                .andExpect(header().exists(HttpHeaders.LOCATION));

        Long practicaPropiaId = practicaRepository.findByEstudianteId(estudianteId).orElseThrow().getId();
        Long practicaAjenaId = practicaRepository.findByEstudianteId(otroEstudiante.id()).orElseThrow().getId();
        Long version = practicaRepository.findById(practicaPropiaId).orElseThrow().getVersion();

        mockMvc.perform(get("/api/practicas/" + Long.MAX_VALUE + "/historial")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/practicas/" + practicaPropiaId + "/historial")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/practicas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/practicas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(get("/api/practicas/" + practicaAjenaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/practicas/" + practicaAjenaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/practicas/" + practicaPropiaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practicaUpdateJson(supervisor.id(), version)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/practicas/" + practicaPropiaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/estudiantes/" + estudianteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/practicas/" + practicaPropiaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practicaUpdateJson(supervisor.id(), version)))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/practicas/" + practicaPropiaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practicaUpdateJson(supervisor.id(), version)))
                .andExpect(status().isConflict());
        mockMvc.perform(delete("/api/practicas/" + practicaAjenaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/practicas/" + practicaPropiaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/practicas/" + practicaPropiaId + "/historial")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].revision").isNumber())
                .andExpect(jsonPath("$[0].fecha").exists())
                .andExpect(jsonPath("$[0].usuario").value(CORREO))
                .andExpect(jsonPath("$[0].tipo").value("INSERT"))
                .andExpect(jsonPath("$[0].datos.descripcionActividades")
                        .value("Soporte técnico y mantención de equipos."))
                .andExpect(jsonPath("$[1].usuario").value(supervisor.correo()))
                .andExpect(jsonPath("$[1].tipo").value("UPDATE"))
                .andExpect(jsonPath("$[2].usuario").value(supervisor.correo()))
                .andExpect(jsonPath("$[2].tipo").value("DELETE"))
                .andExpect(jsonPath("$[2].datos.id").value(practicaPropiaId))
                .andExpect(jsonPath("$[2].datos.descripcionActividades")
                        .value("Soporte técnico actualizado y mantención de equipos."));
        mockMvc.perform(delete("/api/estudiantes/" + estudianteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isNoContent());
    }

    @Test
    void flujoCompletoPorRolesConservaHistorialTrasEliminacion() throws Exception {
        String correoEstudiante = "fase9.estudiante@correo.cl";
        mockMvc.perform(post("/api/auth/registro/estudiante")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "rut": "6000000k",
                                  "nombreCompleto": "Estudiante Fase 9",
                                  "carrera": "Programación",
                                  "curso": "CUARTO_B",
                                  "correo": "fase9.estudiante@correo.cl",
                                  "password": "ClaveSegura123"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rut").value("6.000.000-K"));

        ProfesorResponse supervisor = registrarProfesor("11.111.111-1", "supervisor-fase9@correo.cl");
        String tokenEstudiante = tokenPorLogin(correoEstudiante, Rol.ESTUDIANTE);
        String tokenProfesor = tokenPorLogin(supervisor.correo(), Rol.PROFESOR);
        Long estudianteId = estudianteRepository.findByCorreo(correoEstudiante).orElseThrow().getId();

        mockMvc.perform(post("/api/practicas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practicaJson(null, supervisor.id())))
                .andExpect(status().isCreated());

        Long practicaId = practicaRepository.findByEstudianteId(estudianteId).orElseThrow().getId();
        Long version = practicaRepository.findById(practicaId).orElseThrow().getVersion();
        mockMvc.perform(put("/api/practicas/" + practicaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practicaUpdateJson(supervisor.id(), version)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(version + 1));

        mockMvc.perform(get("/api/practicas/" + practicaId + "/historial")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].tipo").value("INSERT"))
                .andExpect(jsonPath("$[1].tipo").value("UPDATE"))
                .andExpect(jsonPath("$[0].fecha").exists())
                .andExpect(jsonPath("$[0].usuario").value(correoEstudiante))
                .andExpect(jsonPath("$[1].fecha").exists())
                .andExpect(jsonPath("$[1].usuario").value(supervisor.correo()));
        mockMvc.perform(delete("/api/practicas/" + practicaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/practicas/" + practicaId + "/historial")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[2].tipo").value("DELETE"))
                .andExpect(jsonPath("$[2].fecha").exists())
                .andExpect(jsonPath("$[2].usuario").value(supervisor.correo()));
    }

    @Test
    void dosActualizacionesConcurrentesConLaMismaVersionSoloPermitenUna() throws Exception {
        ProfesorResponse supervisor = registrarProfesor("11.111.111-1", "supervisor-put@correo.cl");
        String tokenEstudiante = token(CORREO);
        String tokenProfesor = token(supervisor.correo());
        Long estudianteId = estudianteRepository.findByCorreo(CORREO).orElseThrow().getId();

        mockMvc.perform(post("/api/practicas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(practicaJson(null, supervisor.id())))
                .andExpect(status().isCreated());

        Long practicaId = practicaRepository.findByEstudianteId(estudianteId).orElseThrow().getId();
        Long version = practicaRepository.findById(practicaId).orElseThrow().getVersion();
        String actualizacion = practicaUpdateJson(supervisor.id(), version);
        List<Integer> estados = ejecutarSimultaneamente(
                () -> mockMvc.perform(put("/api/practicas/" + practicaId)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(actualizacion))
                        .andReturn().getResponse().getStatus(),
                () -> mockMvc.perform(put("/api/practicas/" + practicaId)
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProfesor)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(actualizacion))
                        .andReturn().getResponse().getStatus());

        assertEquals(List.of(200, 409), estados.stream().sorted().toList());
        assertEquals(version + 1, practicaRepository.findById(practicaId).orElseThrow().getVersion());
    }

    @Test
    void dosAltasConcurrentesParaUnEstudianteSoloGuardanUnaPractica() throws Exception {
        ProfesorResponse supervisor = registrarProfesor("11.111.111-1", "supervisor-post@correo.cl");
        String tokenEstudiante = token(CORREO);
        Long estudianteId = estudianteRepository.findByCorreo(CORREO).orElseThrow().getId();

        List<Integer> estados = ejecutarSimultaneamente(
                () -> mockMvc.perform(post("/api/practicas")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(practicaJson(null, supervisor.id(), "761234560")))
                        .andReturn().getResponse().getStatus(),
                () -> mockMvc.perform(post("/api/practicas")
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenEstudiante)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(practicaJson(null, supervisor.id(), "6000000k")))
                        .andReturn().getResponse().getStatus());

        assertEquals(List.of(201, 409), estados.stream().sorted().toList());
        assertTrue(practicaRepository.findByEstudianteId(estudianteId).isPresent());
        assertEquals(1L, practicaRepository.count());
        assertEquals(1L, empresaRepository.count());
    }

    private ProfesorResponse registrarProfesor(String rut, String correo) {
        return profesorService.registrar(new ProfesorRequest(
                rut, "Profesor Demo", "+56911111111", correo, PASSWORD, null));
    }

    private EstudianteResponse registrarEstudiante(String rut, String correo) {
        return estudianteService.registrar(new EstudianteRequest(
                rut, "Estudiante Demo", "Programación", Curso.CUARTO_A, correo, PASSWORD));
    }

    private String token(String correo) {
        return authService.login(new LoginRequest(correo, PASSWORD)).token();
    }

    private String tokenPorLogin(String correo, Rol rol) throws Exception {
        String respuesta = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + correo + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        LoginResponse login = objectMapper.readValue(respuesta, LoginResponse.class);
        assertEquals(rol, login.rol());
        return login.token();
    }

    private List<Integer> ejecutarSimultaneamente(Callable<Integer> primera, Callable<Integer> segunda)
            throws Exception {
        CountDownLatch listos = new CountDownLatch(2);
        CountDownLatch inicio = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> primerResultado = executor.submit(() -> {
                listos.countDown();
                inicio.await();
                return primera.call();
            });
            Future<Integer> segundoResultado = executor.submit(() -> {
                listos.countDown();
                inicio.await();
                return segunda.call();
            });
            assertTrue(listos.await(10, TimeUnit.SECONDS));
            inicio.countDown();
            return List.of(
                    primerResultado.get(30, TimeUnit.SECONDS),
                    segundoResultado.get(30, TimeUnit.SECONDS));
        } finally {
            inicio.countDown();
            executor.shutdownNow();
        }
    }

    private static String registroProfesorJson(String codigoInvitacion) {
        String campoCodigo = codigoInvitacion == null ? "" : ",\n  \"codigoInvitacion\": \"" + codigoInvitacion + "\"";
        return """
                {
                  "rut": "111111111",
                  "nombreCompleto": "Profesor Público",
                  "telefono": "+56911111111",
                  "correo": "profesor.publico@correo.cl",
                  "password": "ClaveSegura123"%s
                }
                """.formatted(campoCodigo);
    }

    private static String practicaJson(Long estudianteId, Long profesorId) {
        return practicaJson(estudianteId, profesorId, "761234560");
    }

    private static String practicaJson(Long estudianteId, Long profesorId, String rutEmpresa) {
        return """
                {
                  "estudianteId": %s,
                  "fechaInicio": "2027-02-15",
                  "fechaTermino": "2027-06-25",
                  "descripcionActividades": "Soporte técnico y mantención de equipos.",
                  "empresa": {
                    "rut": "%s",
                    "nombre": "Tecnologías del Sur SpA",
                    "direccion": "Av. Libertad 123, Concepción",
                    "telefono": "+56412345678",
                    "correo": "contacto@tecsur.cl"
                  },
                  "jefeDirecto": { "nombre": "María Pérez", "telefono": "+56987654321" },
                  "profesorSupervisorId": %s
                }
                """.formatted(estudianteId, rutEmpresa, profesorId);
    }

    private static String practicaUpdateJson(Long profesorId, Long version) {
        return """
                {
                  "fechaInicio": "2027-02-15",
                  "fechaTermino": "2027-06-25",
                  "descripcionActividades": "Soporte técnico actualizado y mantención de equipos.",
                  "empresa": {
                    "rut": "761234560",
                    "nombre": "Tecnologías del Sur SpA",
                    "direccion": "Av. Libertad 123, Concepción",
                    "telefono": "+56412345678",
                    "correo": "contacto@tecsur.cl"
                  },
                  "jefeDirecto": { "nombre": "María Pérez", "telefono": "+56987654321" },
                  "profesorSupervisorId": %s,
                  "version": %s
                }
                """.formatted(profesorId, version);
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
