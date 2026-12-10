# PLAN.md — API REST de Registro de Prácticas Profesionales

> Documento guía para desarrollar el proyecto **por fases** con un agente (OpenCode u otro).
> El agente debe leerlo completo al iniciar cada sesión y trabajar **una fase a la vez**.
> Al terminar una fase se marcan sus casillas `[x]` en este mismo archivo.

---

## 0. Reglas de trabajo para el agente

1. Una fase por sesión. No adelantar trabajo de fases futuras.
2. Antes de escribir código, presentar un mini-plan de la fase (3–5 líneas: qué hará y **por qué**) y esperar confirmación.
3. Cerrar cada fase solo si: `./mvnw clean verify` está en verde, se cumplen los criterios de aceptación y se hizo un commit (`feat: fase N - ...`).
4. No agregar dependencias ni funcionalidades fuera de este plan sin preguntar.
5. **Comentarios en el código:**
   - Comentarios **simples y cortos** con `//` (en español), que expliquen el *qué* en una línea o el *porqué* de decisiones no obvias (transacciones, seguridad, auditoría, RUT).
   - **Prohibido el Javadoc** (`/** ... */`).
   - No comentar lo evidente (`// suma uno` sobre `i++`).
   - En SQL usar `--`; en los archivos `.properties` y en `docker-compose.yml` usar `#`.
6. Nunca dejar secretos en el código: usar variables de entorno / `.env` (ignorado por git).
7. Si el plan choca con la realidad (versión de una librería, nombre de un starter, error de compatibilidad), detenerse y proponer alternativas en lugar de improvisar en silencio.

---

## 1. Resumen del proyecto

API REST (sin interfaz; se prueba con Postman) para gestionar el **registro de prácticas profesionales** de estudiantes egresados de enseñanza media (4° medio, cursos **4to A, 4to B, 4to C**), con autenticación **JWT**.

| Perfil | Permisos |
|---|---|
| **ESTUDIANTE** | Se registra solo e inicia sesión. Agrega su práctica y lee **solo la propia**. |
| **PROFESOR** | Se registra solo e inicia sesión. Registra a otros estudiantes y profesores. Agrega prácticas en nombre de un estudiante, lee todas, **actualiza y elimina**. Consulta el historial de cambios (auditoría). |

**Reglas de negocio centrales:**
- **Cada estudiante tiene como máximo UNA práctica asignada.**
- **Las prácticas solapadas en fechas SÍ están permitidas**, incluso varias en la misma empresa y con las mismas fechas (son de estudiantes distintos).
- RUT chileno como identificador de negocio en estudiantes, profesores y empresas.

**Fuera de alcance:** interfaz gráfica, recuperación de contraseña, refresh tokens, subida de archivos, notificaciones.

---

## 2. Stack tecnológico

**Java 21 + Spring Boot 4.1.3** (Spring Framework 7, Spring Security 7, Hibernate 7, Jakarta EE 11, Jackson 3).

| Tecnología | Uso | Estado |
|---|---|---|
| Java 21 + Maven (wrapper) | Lenguaje y build | Obligatoria |
| `spring-boot-starter-webmvc` | API REST (en Boot 4 reemplaza a `starter-web`) | Obligatoria |
| `spring-boot-starter-data-jpa` (Hibernate) | Persistencia | Obligatoria |
| `spring-boot-starter-validation` | Bean Validation (Jakarta) | Obligatoria |
| PostgreSQL 17 en Docker Compose + driver `postgresql` | Base de datos | Obligatoria |
| Lombok | Menos código repetitivo | Obligatoria |
| `spring-boot-starter-security` + `spring-boot-starter-oauth2-resource-server` | Seguridad y validación de JWT (Nimbus incluido; sin librerías JWT extra) | Obligatoria |
| `spring-boot-starter-flyway` + `flyway-database-postgresql` | Migraciones versionadas (en Boot 4 el starter es obligatorio; Flyway 10+ pide el módulo de PostgreSQL) | Recomendada |
| Hibernate Envers + `spring-data-envers` | Historial completo de cambios. **No aparecen en Initializr**: se agregan a mano al `pom.xml` (ver 2.1) | Recomendada |
| MapStruct | Mapeo Entidad ↔ DTO. **No aparece en Initializr** y Boot no gestiona su versión: se agrega a mano con versión explícita (ver 2.1) | Recomendada |
| springdoc-openapi (verificar versión compatible con Boot 4) | Swagger UI | Opcional |
| Testcontainers (PostgreSQL), starters de test de Boot 4 y `spring-security-test` | Pruebas con BD real y seguridad | Recomendada |
| Postman | Pruebas manuales / colección entregable | Obligatoria |

### 2.1 Dependencias que NO se eligen en Initializr (se agregan a mano al `pom.xml`)

`spring-data-envers` **no es un starter de Spring Boot**, por eso Initializr no lo ofrece. Es una librería normal de Spring Data y se declara manualmente. Lo mismo aplica a MapStruct. Las dependencias de Initializr se eligen en la Fase 0; estas se agregan en la fase indicada.

| Dependencia (groupId:artifactId) | Fase | Versión |
|---|---|---|
| `org.springframework.data:spring-data-envers` | 8 | Sin `<version>`: la gestiona el BOM de Spring Data que importa Boot |
| `org.hibernate.orm:hibernate-envers` | 8 | Llega de forma transitiva con `spring-data-envers`; declararla solo si Maven no la resuelve |
| `org.mapstruct:mapstruct` + `org.mapstruct:mapstruct-processor` + `org.projectlombok:lombok-mapstruct-binding` | 4 | Explícita (no la gestiona Boot) |
| `org.flywaydb:flyway-database-postgresql` | 0 | Gestionada por Boot; agregar a mano si Initializr no la incluye con Flyway |
| Testcontainers (módulo PostgreSQL) | 3 | Gestionada por Boot; elegir en Initializr si aparece, si no a mano |

**Verificación obligatoria al agregar `spring-data-envers`:** ejecutar `./mvnw dependency:tree` y confirmar que se resuelve una versión de la misma línea que `spring-data-jpa` (misma versión mayor/menor). Si Maven se queja de que falta la versión, **no inventar un número**: usar la versión que la tree muestra para `spring-data-jpa`, que es la que trae el BOM de Spring Data.

**Cuidados específicos de Spring Boot 4 (el agente debe verificarlos en la documentación, no asumirlos):**
- Boot 4 es **modular**: los nombres de starters cambiaron (p. ej. `starter-web` → `starter-webmvc`) y existen starters de test por tecnología (`spring-boot-starter-webmvc-test`, `...-data-jpa-test`, `...-security-test`). Confirmar el nombre exacto de cada artefacto en Spring Initializr (en particular el del resource server de OAuth2, donde algunas guías mencionan una variante con prefijo `security-`).
- **Jackson 3:** los paquetes pasan de `com.fasterxml.jackson` a `tools.jackson` (las anotaciones siguen en `com.fasterxml.jackson.annotation`).
- **Anotaciones de test:** `@WebMvcTest`, `@DataJpaTest`, etc. cambiaron de paquete; `@MockBean` fue reemplazado por `@MockitoBean`.
- **Spring Security 7:** DSL con lambdas; revisar el constructor de `DaoAuthenticationProvider` y el uso de `AuthenticationManager`.
- Si Maven no encuentra la versión `4.1.3`, avisar antes de cambiarla.

---

## 3. Decisiones de arquitectura (y por qué)

1. **Arquitectura en capas por paquete:** `controller → service (interfaz + impl) → repository → model`. Los controllers no tocan repositorios; los services no conocen HTTP.
2. **Sí se usan DTOs** (records de Java). Motivos: no exponer entidades (hash de contraseña, relaciones LAZY, auditoría), validar la entrada con anotaciones, evitar *mass assignment* y tener formas distintas de petición/respuesta según el rol.
3. **Flyway + `ddl-auto=validate`:** el esquema vive en migraciones SQL versionadas; Hibernate solo verifica que las entidades coincidan.
4. **`spring.jpa.open-in-view=false`:** el acceso a datos ocurre dentro del service, que devuelve DTOs ya armados (evita `LazyInitializationException`).
5. **Empresa como entidad compartida**, identificada por su **RUT** (clave de negocio única). Varios estudiantes pueden practicar en la misma empresa. **Jefe directo como `@Embedded`** en Práctica (solo nombre y teléfono, sin identidad propia).
6. **Una práctica por estudiante** garantizada en dos niveles: verificación en el service y restricción `UNIQUE (estudiante_id)` en la BD (última barrera ante concurrencia).
7. **Eliminación física + Envers:** `DELETE` borra la fila, pero Envers conserva quién la borró, cuándo y cómo era. Si se elimina la práctica de un estudiante, este queda libre para tener otra.
8. **JWT firmado con HS256** (secreto simétrico en variable de entorno), generado con `NimbusJwtEncoder` y validado con el resource server de Spring Security. Sesión stateless, sin refresh tokens.
9. **RUT:** se guarda en formato canónico `12.345.678-5` (con puntos, guion y `K` en mayúscula). El usuario puede ingresarlo sin símbolos (`123456785`); el sistema lo normaliza, valida y formatea solo (ver sección 6.3).
10. **Lombok en entidades:** `@Getter @Setter @NoArgsConstructor(access = PROTECTED) @Builder`. **No usar `@Data`** (su `equals/hashCode/toString` genera problemas con relaciones y proxies de Hibernate).

---

## 4. Estructura de paquetes

```text
com.practicas.api
├── PracticasApiApplication.java
├── config/            # JpaAuditingConfig, SecurityConfig, JwtConfig, SeederConfig (perfil dev)
├── controller/        # AuthController, PracticaController, EstudianteController, ProfesorController
├── service/           # interfaces: AuthService, PracticaService, EstudianteService, ProfesorService
│   └── impl/          # *ServiceImpl (aquí viven las @Transactional)
├── repository/        # Spring Data JPA
├── model/             # entidades + enums + BaseAuditEntity
├── dto/
│   ├── request/
│   └── response/
├── mapper/            # MapStruct
├── validation/        # @RangoFechasValido, @RutValido y sus validadores
├── util/              # RutUtil (normalizar, validar, formatear)
├── security/          # JwtService, UserDetailsServiceImpl, AuditorAwareImpl, UsuarioActual
├── audit/             # entidad de revisión personalizada + listener (Envers)
└── exception/         # excepciones de dominio + GlobalExceptionHandler
```

---

## 5. Modelo de datos

### 5.1 Diagrama

```mermaid
erDiagram
    USUARIO ||--o| ESTUDIANTE : "tiene perfil"
    USUARIO ||--o| PROFESOR : "tiene perfil"
    ESTUDIANTE ||--o| PRACTICA : "realiza (maximo una)"
    EMPRESA ||--o{ PRACTICA : acoge
    PROFESOR ||--o{ PRACTICA : supervisa
```

### 5.2 Tablas

Convenciones: PK `BIGINT GENERATED BY DEFAULT AS IDENTITY`; nombres en `snake_case`; las tablas de negocio llevan columnas de auditoría (`created_at`, `created_by`, `updated_at`, `updated_by`) y `version` (bloqueo optimista). El **ID sigue siendo la PK**; el **RUT** es un identificador de negocio adicional, único, que no la reemplaza.

**`usuarios`**

| Columna | Tipo | Restricciones |
|---|---|---|
| id | BIGINT | PK |
| username | VARCHAR(120) | NOT NULL, UNIQUE (se usa el correo) |
| password_hash | VARCHAR(100) | NOT NULL (BCrypt) |
| rol | VARCHAR(20) | NOT NULL, CHECK IN (`ESTUDIANTE`,`PROFESOR`) |
| activo | BOOLEAN | NOT NULL DEFAULT TRUE |

**`estudiantes`**

| Columna | Tipo | Restricciones |
|---|---|---|
| id | BIGINT | PK |
| rut | VARCHAR(12) | NOT NULL, UNIQUE, CHECK de formato (ver abajo) |
| nombre_completo | VARCHAR(150) | NOT NULL |
| carrera | VARCHAR(100) | NOT NULL |
| curso | VARCHAR(10) | NOT NULL, CHECK IN (`CUARTO_A`,`CUARTO_B`,`CUARTO_C`) |
| correo | VARCHAR(120) | NOT NULL, UNIQUE |
| usuario_id | BIGINT | NOT NULL, UNIQUE, FK → usuarios |

**`profesores`** (también son los profesores supervisores)

| Columna | Tipo | Restricciones |
|---|---|---|
| id | BIGINT | PK |
| rut | VARCHAR(12) | NOT NULL, UNIQUE, CHECK de formato |
| nombre_completo | VARCHAR(150) | NOT NULL |
| telefono | VARCHAR(20) | NOT NULL |
| correo | VARCHAR(120) | NOT NULL, UNIQUE |
| usuario_id | BIGINT | NOT NULL, UNIQUE, FK → usuarios |

**`empresas`**

| Columna | Tipo | Restricciones |
|---|---|---|
| id | BIGINT | PK |
| rut | VARCHAR(12) | NOT NULL, UNIQUE, CHECK de formato (clave de negocio) |
| nombre | VARCHAR(150) | NOT NULL |
| direccion | VARCHAR(250) | NOT NULL |
| telefono | VARCHAR(20) | NOT NULL |
| correo | VARCHAR(120) | NOT NULL (no único) |

**`practicas`**

| Columna | Tipo | Restricciones |
|---|---|---|
| id | BIGINT | PK |
| estudiante_id | BIGINT | NOT NULL, **UNIQUE** (una práctica por estudiante), FK → estudiantes |
| empresa_id | BIGINT | NOT NULL, FK → empresas |
| profesor_supervisor_id | BIGINT | NOT NULL, FK → profesores |
| fecha_inicio | DATE | NOT NULL |
| fecha_termino | DATE | NOT NULL, `CHECK (fecha_termino > fecha_inicio)` |
| descripcion_actividades | VARCHAR(2000) | NOT NULL |
| jefe_nombre | VARCHAR(150) | NOT NULL (embebido) |
| jefe_telefono | VARCHAR(20) | NOT NULL (embebido) |

Índices: `practicas(profesor_supervisor_id)`, `practicas(empresa_id)`, `estudiantes(curso)` (el UNIQUE de `estudiante_id` ya crea su índice).

**No** hay restricción de solape de fechas ni límite de prácticas por empresa: es intencional.

**CHECK de formato de RUT** (misma expresión en las tres tablas):

```sql
-- formato canónico: 1-2 dígitos, dos grupos de 3, guion y verificador (0-9 o K)
CHECK (rut ~ '^[0-9]{1,2}\.[0-9]{3}\.[0-9]{3}-[0-9K]$')
```

### 5.3 Enums

- `Rol { ESTUDIANTE, PROFESOR }`
- `Curso { CUARTO_A, CUARTO_B, CUARTO_C }` → siempre `@Enumerated(EnumType.STRING)` (nunca `ORDINAL`).

### 5.4 Relaciones JPA

- `Practica → Estudiante`: `@OneToOne(fetch = LAZY, optional = false)` (con el UNIQUE de la BD). `Practica → Empresa` y `Practica → Profesor`: `@ManyToOne(fetch = LAZY, optional = false)`.
- `Estudiante → Usuario` y `Profesor → Usuario`: `@OneToOne(fetch = LAZY, optional = false)`.
- Jefe directo: `@Embeddable JefeDirecto { nombre, telefono }` con `@Embedded` en `Practica`.
- `BaseAuditEntity` (`@MappedSuperclass`): `createdAt`, `createdBy`, `updatedAt`, `updatedBy`, `@Version version`.

---

## 6. Validaciones y reglas de negocio

### 6.1 Bean Validation en DTOs de entrada

| DTO | Campo | Reglas |
|---|---|---|
| EstudianteRequest (registro) | rut | `@NotBlank`, `@RutValido` |
| | nombreCompleto | `@NotBlank`, `@Size(2..150)` |
| | carrera | `@NotBlank`, `@Size(max=100)` |
| | curso | `@NotNull` (enum `CUARTO_A/B/C`) |
| | correo | `@NotBlank`, `@Email`, `@Size(max=120)`; se normaliza a minúsculas |
| | password | `@NotBlank`, `@Size(min=8, max=72)` (BCrypt solo admite 72 bytes) |
| EstudianteUpdateRequest (actualización) | rut, nombreCompleto, carrera, curso, correo | mismas reglas que registro, sin password |
| ProfesorRequest (registro) | rut, nombreCompleto, correo, password | mismas reglas que arriba |
| | telefono | `@NotBlank`, `@Pattern(regexp="^\\+?[0-9]{8,15}$")` |
| LoginRequest | correo, password | `@NotBlank` |
| EmpresaRequest | rut | `@NotBlank`, `@RutValido` |
| | nombre | `@NotBlank`, `@Size(max=150)` |
| | direccion | `@NotBlank`, `@Size(max=250)` |
| | telefono | `@NotBlank`, `@Pattern` igual que arriba |
| | correo | `@NotBlank`, `@Email` |
| JefeDirectoRequest | nombre | `@NotBlank`, `@Size(max=150)` |
| | telefono | `@NotBlank`, `@Pattern` igual que arriba |
| PracticaRequest | fechaInicio, fechaTermino | `@NotNull` + validador de clase `@RangoFechasValido` (término **posterior** a inicio) |
| | descripcionActividades | `@NotBlank`, `@Size(min=10, max=2000)` |
| | empresa, jefeDirecto | `@NotNull @Valid` |
| | profesorSupervisorId | `@NotNull` |
| | estudianteId | opcional (ver RN4) |
| PracticaUpdateRequest | mismos campos **sin** `estudianteId` (una práctica no cambia de estudiante) + `version` | `version` `@NotNull` |

### 6.2 Reglas de negocio (en los services)

| ID | Regla | Error |
|---|---|---|
| RN1 | Correo único entre estudiantes, entre profesores y como `username`; RUT único por tabla | 409 |
| RN2 | **Un estudiante solo puede tener una práctica.** Se verifica antes de crear (aplica también cuando un profesor crea en nombre del estudiante); el `UNIQUE(estudiante_id)` es la garantía final. **No** se valida solape de fechas ni capacidad por empresa | 409 |
| RN3 | El estudiante y el profesor supervisor referenciados deben existir | 404 |
| RN4 | **Estudiante:** la práctica se asigna siempre a sí mismo; si envía un `estudianteId` distinto al propio → 403. Solo ve su práctica (si pide una ajena → 404, para no revelar que existe). **Profesor:** `estudianteId` es obligatorio al crear | 403 / 404 / 400 |
| RN5 | Empresa: *buscar o crear* por **RUT** normalizado. Al crear (rol ESTUDIANTE) **no** se sobrescriben datos de una empresa existente; solo un PROFESOR puede actualizarlos al editar una práctica | — |
| RN6 | No se puede eliminar un estudiante que tenga práctica (eliminar primero la práctica) | 409 |
| RN7 | Actualización con `version` desactualizada → conflicto de bloqueo optimista | 409 |
| RN8 | RUT: se normaliza, se valida (incluido el dígito verificador) y se guarda formateado (ver 6.3) | 400 |

### 6.3 RUT chileno

Implementar `RutUtil` (en `util`) y la anotación `@RutValido` (en `validation`).

**Entrada aceptada** (el usuario no está obligado a escribir símbolos): `123456785`, `12345678-5`, `12.345.678-5`, `6000000k`, `6.000.000-K`.

**Algoritmo:**
1. **Normalizar:** quitar puntos, guiones y espacios; pasar a mayúsculas.
2. **Validar estructura:** 8 o 9 caracteres; el cuerpo (todo menos el último carácter) son solo dígitos (7 u 8); el último carácter es dígito `0-9` o `K`.
3. **Validar dígito verificador (módulo 11):** recorrer los dígitos del cuerpo de derecha a izquierda multiplicando por la serie `2,3,4,5,6,7,2,3,...`; sumar; `dv = 11 - (suma % 11)`; si `dv = 11` → `0`; si `dv = 10` → `K`; comparar con el ingresado.
4. **Formatear:** cuerpo con puntos como separador de miles + `-` + verificador. Ejemplo: `123456785` → `12.345.678-5`.

El validador `@RutValido` acepta cualquier forma de entrada válida; el **mapper/service** guarda siempre la forma formateada, y las respuestas devuelven el RUT formateado. Las búsquedas por RUT normalizan primero.

**RUT válidos para pruebas y seeders:**

| RUT | Nota |
|---|---|
| `12.345.678-5` | ejemplo del enunciado (dv = 5) |
| `11.111.111-1` | dv = 1 |
| `76.123.456-0` | dv = 0 (útil para empresa) |
| `6.000.000-K` | dv = K, 7 dígitos |
| `12.345.678-9` | **inválido** (dv incorrecto), para pruebas de error 400 |

> Nota: el enunciado define el formato (número + guion + verificador 0-9 o K). La validación del dígito verificador por módulo 11 es una mejora estándar, coherente con el ejemplo dado. Si más adelante no se desea, se desactiva en un solo método de `RutUtil`.

### 6.4 Formato de errores

Usar `ProblemDetail` (RFC 7807, incluido en Spring 6/7) desde un `@RestControllerAdvice`:

| Situación | HTTP |
|---|---|
| Validación fallida (incluir lista `campo → mensaje`) | 400 |
| Sin token, token inválido/expirado o login fallido | 401 |
| Rol sin permiso | 403 |
| Recurso no existe o no es visible para el usuario | 404 |
| Duplicado, práctica ya asignada, versión desactualizada, borrado con dependencias | 409 |
| Error inesperado (sin exponer el stack trace) | 500 |

El 401/403 de Spring Security también debe responder en este formato (configurar `AuthenticationEntryPoint` y `AccessDeniedHandler`).

---

## 7. Seguridad y permisos (JWT)

### 7.1 Flujo

1. **Registro público:** `POST /api/auth/registro/estudiante` y `POST /api/auth/registro/profesor` crean el usuario (rol correspondiente) y su perfil; responden 201 con el perfil (sin contraseña ni token).
2. **Login:** `POST /api/auth/login` con `{ "correo", "password" }`. Se autentica con `UserDetailsService` + BCrypt y responde:
   `{ "token": "...", "tipo": "Bearer", "expiraEnSegundos": 3600, "rol": "PROFESOR" }`.
3. **Uso:** `Authorization: Bearer <token>` en cada petición protegida.

### 7.2 Configuración del token

- Algoritmo **HS256**; secreto en `app.jwt.secret` (variable `JWT_SECRET`, mínimo 32 caracteres, nunca en el repo).
- Expiración configurable `app.jwt.expiracion-minutos` (por defecto 60). Las claves propias (`app.jwt.*`, `app.seed.*`, `app.registro.*`) se leen con `@ConfigurationProperties` o `@Value`, siempre en formato `.properties`.
- Claims: `sub` = correo, `uid` = id de usuario, `rol` = `ESTUDIANTE|PROFESOR`, `iat`, `exp`.
- `JwtEncoder` (`NimbusJwtEncoder`) y `JwtDecoder` (`NimbusJwtDecoder.withSecretKey(...)`) como beans en `JwtConfig`.
- `JwtAuthenticationConverter` que convierte el claim `rol` en la autoridad `ROLE_<rol>`.
- Mensaje de login fallido **genérico** (no revelar si el correo existe).

### 7.3 Configuración de Spring Security

Sesión `STATELESS`, CSRF deshabilitado (no hay cookies), `/api/auth/**` público, todo lo demás autenticado, `oauth2ResourceServer(jwt)`, `@EnableMethodSecurity` con `@PreAuthorize` en los controllers.

### 7.4 Matriz de permisos

| Endpoint | Público | ESTUDIANTE | PROFESOR |
|---|---|---|---|
| `POST /api/auth/login` | ✅ | — | — |
| `POST /api/auth/registro/estudiante` | ✅ | — | — |
| `POST /api/auth/registro/profesor` | ✅ | — | — |
| `POST /api/practicas` | ❌ | ✅ (a su nombre, si aún no tiene práctica) | ✅ (a nombre de un estudiante sin práctica) |
| `GET /api/practicas` (sin filtros ni paginación) | ❌ | ✅ solo la propia | ✅ todas |
| `GET /api/practicas/{id}` | ❌ | ✅ si es propia | ✅ |
| `PUT /api/practicas/{id}` | ❌ | ❌ | ✅ |
| `DELETE /api/practicas/{id}` | ❌ | ❌ | ✅ |
| `GET /api/practicas/{id}/historial` | ❌ | ❌ | ✅ |
| `GET /api/estudiantes/me` | ❌ | ✅ | — |
| `POST /api/estudiantes` (profesor registra a un estudiante) | ❌ | ❌ | ✅ |
| `GET/PUT/DELETE /api/estudiantes[/{id}]` | ❌ | ❌ | ✅ |
| `GET /api/profesores` (para elegir supervisor) | ❌ | ✅ | ✅ |
| `POST /api/profesores` (profesor registra a otro profesor) | ❌ | ❌ | ✅ |

El registro público y el registro hecho por un profesor comparten la misma lógica en `EstudianteService` / `ProfesorService`.

### 7.5 Riesgo conocido: registro público de profesores

Como cualquier persona puede registrarse como PROFESOR, quien lo haga obtiene permisos para ver, editar y eliminar todas las prácticas y registrar usuarios. Está implementado así por requerimiento. Mitigación **opcional y recomendada** (Fase 7): propiedad `app.registro.codigo-profesor`; si tiene valor, el registro público de profesores exige un campo `codigoInvitacion` que coincida. Por defecto vacía (comportamiento libre) para no estorbar las pruebas.

### 7.6 Data seeder (para Postman)

`SeederConfig` define un `CommandLineRunner` con `@Profile("dev")` que, **solo si no existen**, crea mediante los services (así pasan por validación, BCrypt y auditoría):

| Rol | Correo | RUT | Otros datos |
|---|---|---|---|
| PROFESOR | `profesor@practicas.local` | `11.111.111-1` | Profesor Demo, teléfono `+56911111111` |
| ESTUDIANTE | `estudiante@practicas.local` | `12.345.678-5` | Estudiante Demo, carrera Programación, curso `CUARTO_A` |

Contraseña de ambos: variable `SEED_PASSWORD`, obligatoria al activar el perfil `dev`; sin valor predeterminado en el repositorio y documentada en el README. El seeder es idempotente (se puede ejecutar varias veces) y **no crea ninguna práctica**, para que el estudiante pueda probar el alta.

---

## 8. Auditoría (dos capas complementarias)

**Capa 1 — Spring Data JPA Auditing (quién/cuándo creó y modificó por última vez)**
- `@EnableJpaAuditing(auditorAwareRef = "auditorAware")`.
- `BaseAuditEntity` con `@CreatedDate`, `@LastModifiedDate`, `@CreatedBy`, `@LastModifiedBy` y `@EntityListeners(AuditingEntityListener.class)`.
- `AuditorAwareImpl` devuelve el `sub` (correo) del JWT autenticado, o `"system"` si no hay usuario (p. ej. el seeder o el registro público).

**Capa 2 — Hibernate Envers (historial completo de cada cambio)**
- `@Audited` en `Practica`, `Estudiante`, `Profesor`, `Empresa` y `Usuario` (con `@NotAudited` en `passwordHash`).
- Entidad de revisión personalizada (`@RevisionEntity` + `RevisionListener`) que guarda **usuario** y **fecha** de cada revisión.
- Tablas generadas: `revinfo` y `<tabla>_aud` (columnas de la entidad + `rev` + `revtype` 0=INSERT, 1=UPDATE, 2=DELETE).
- Endpoint `GET /api/practicas/{id}/historial` (solo PROFESOR) usando `RevisionRepository` de `spring-data-envers` (requiere `@EnableEnversRepositories`); responde una lista `{revision, fecha, usuario, tipo, datos}`. Si `RevisionRepository` diera problemas con Boot 4, usar `AuditReader` directamente.

**Cuidado clave:** con `ddl-auto=validate`, Hibernate **no crea** las tablas `_aud`. Obtener el DDL exacto generando el esquema una vez en una BD descartable (`jakarta.persistence.schema-generation.scripts.action=create` + `scripts.create-target`) y copiarlo a la migración `V2__auditoria_envers.sql`. No escribirlo a mano de memoria.

---

## 9. Configuración de transacciones

1. Spring Boot ya autoconfigura `JpaTransactionManager` y la gestión transaccional: **no redeclararlos**.
2. En cada `*ServiceImpl`: `@Transactional(readOnly = true)` a nivel de clase (lecturas) y `@Transactional(rollbackFor = Exception.class)` en cada método que escriba (crear/actualizar/eliminar/registrar). Las excepciones de dominio extienden `RuntimeException`, pero `rollbackFor` deja explícito que cualquier error revierte todo.
3. **Nunca** `@Transactional` en controllers ni en repositories; los límites transaccionales viven en la capa de servicio.
4. Propagación `REQUIRED` (por defecto) y aislamiento `READ_COMMITTED` (por defecto de PostgreSQL). Dos peticiones simultáneas pueden pasar la verificación "el estudiante aún no tiene práctica" a la vez: por eso el `UNIQUE(estudiante_id)` es la última barrera. Lo mismo ocurre con la empresa (dos altas simultáneas con el mismo RUT). Capturar `DataIntegrityViolationException` y traducirla a 409.
5. **Bloqueo optimista** con `@Version`; capturar `ObjectOptimisticLockingFailureException` → 409 (evita que dos profesores se pisen la edición).
6. **Atomicidad real:** crear `Usuario` + perfil (`Estudiante`/`Profesor`) en una sola transacción; crear `Empresa` (si no existe) + `Practica` en una sola transacción. Validar reglas **antes** de escribir y probar que un fallo a mitad de camino no deja registros huérfanos.
7. Evitar la auto-invocación (`this.metodo()` dentro del mismo bean ignora el proxy transaccional) y anotar solo métodos `public`.
8. El service mapea a DTO **dentro** de la transacción y devuelve DTOs, nunca entidades.
9. `application.properties`: `spring.jpa.open-in-view=false`, `spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.show-sql=false` (activar solo para depurar).

---

## 10. Contrato de la API

Base: `/api`. Todas las respuestas en JSON. Fechas `yyyy-MM-dd`; `curso` como `CUARTO_A | CUARTO_B | CUARTO_C`. RUT de entrada con o sin símbolos; **de salida siempre formateado**.

**`POST /api/practicas`** — cuerpo de ejemplo (RUT de la empresa escrito sin símbolos):

```json
{
  "estudianteId": 5,
  "fechaInicio": "2027-02-15",
  "fechaTermino": "2027-06-25",
  "descripcionActividades": "Soporte técnico a usuarios y mantención de equipos.",
  "empresa": {
    "rut": "761234560",
    "nombre": "Tecnologías del Sur SpA",
    "direccion": "Av. Libertad 123, Concepción",
    "telefono": "+56412345678",
    "correo": "contacto@tecsur.cl"
  },
  "jefeDirecto": { "nombre": "María Pérez", "telefono": "+56987654321" },
  "profesorSupervisorId": 2
}
```

`estudianteId` solo se usa si quien llama es PROFESOR (ver RN4). La respuesta devuelve `"rut": "76.123.456-0"`.

**`POST /api/auth/registro/estudiante`** — cuerpo de ejemplo:

```json
{
  "rut": "123456785",
  "nombreCompleto": "Camila Rojas Soto",
  "carrera": "Programación",
  "curso": "CUARTO_B",
  "correo": "camila.rojas@correo.cl",
  "password": "ClaveSegura123"
}
```

**Respuesta `PracticaResponse`:** `id`, `estudiante {id, rut, nombreCompleto, carrera, curso, correo}`, `fechaInicio`, `fechaTermino`, `descripcionActividades`, `empresa {id, rut, nombre, direccion, telefono, correo}`, `jefeDirecto {nombre, telefono}`, `profesorSupervisor {id, rut, nombreCompleto, telefono, correo}`, `version`, `createdAt`, `updatedAt`.

Códigos: `POST` (crear/registrar) → 201 + header `Location`; `POST /api/auth/login` → 200; `GET` → 200; `PUT` → 200; `DELETE` → 204.

---

## 11. Fases de desarrollo

### Fase 0 — Proyecto base
**Objetivo:** esqueleto Maven que compila y arranca con Java 21 y Spring Boot 4.1.3.
- [x] Generar proyecto con Spring Initializr (Maven, Java 21, grupo `com.practicas`, artefacto `api`) y fijar el parent en `4.1.3`.
- [x] Dependencias iniciales (verificar nombres exactos en Initializr, ver sección 2): `webmvc`, `data-jpa`, `validation`, `security`, `oauth2-resource-server`, `flyway` + `flyway-database-postgresql`, driver PostgreSQL, Lombok. Envers y MapStruct **no** se eligen aquí: se agregan a mano en sus fases (ver 2.1).
- [x] Crear los paquetes de la sección 4.
- [x] Configuración en **`application.properties`** (no YAML) y `application-dev.properties` para el perfil `dev`, activado explícitamente en desarrollo con `SPRING_PROFILES_ACTIVE=dev` (no se activa por defecto). Credenciales de BD y `JWT_SECRET` se leen con placeholders de entorno, por ejemplo `spring.datasource.password=${DB_PASSWORD}` y `app.jwt.secret=${JWT_SECRET}`.
- [x] Spring Boot **no lee `.env` por sí solo**: para ejecutar localmente, definir las variables en el entorno/IDE o usar `spring.config.import=optional:file:.env[.properties]` (verificar en la documentación de Boot 4). `docker compose` sí lee `.env` automáticamente.
- [x] `.gitignore` (incluye `.env`) y `.env.example`.
- [x] Repositorio git inicializado.

**Aceptación:** `./mvnw clean verify` en verde.

```text
Lee PLAN.md. Ejecuta solo la Fase 0. Muéstrame primero el mini-plan y espera mi OK.
```
**Checkpoint de aprendizaje:** ¿por qué en Boot 4 `spring-boot-starter-web` pasó a llamarse `spring-boot-starter-webmvc`?

### Fase 1 — PostgreSQL en Docker + esquema con Flyway
**Objetivo:** BD levantada y esquema creado por migraciones.
- [x] `docker-compose.yml` con `postgres:17`, volumen nombrado, `healthcheck` y variables desde `.env`.
- [x] Configurar datasource en `application.properties` (`spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.open-in-view=false`).
- [x] `V1__esquema_inicial.sql` con las tablas, constraints (incluidos `UNIQUE(rut)`, `UNIQUE(estudiante_id)` y los CHECK de RUT), índices y comentarios `--`.
- [x] La app arranca y Flyway aplica V1.

**Aceptación:** `docker compose up -d` + arrancar la app → tablas creadas; `flyway_schema_history` muestra V1; insertar un RUT con formato inválido falla por el CHECK.

**Checkpoint:** ¿qué pasaría si el esquema lo creara Hibernate con `update` en lugar de Flyway?

### Fase 2 — Modelo (entidades)
**Objetivo:** entidades JPA alineadas con el esquema.
- [x] Enums `Rol` y `Curso`.
- [x] `BaseAuditEntity` (columnas de auditoría + `@Version`).
- [x] Entidades `Usuario`, `Estudiante`, `Profesor`, `Empresa` (todas con `rut`), `Practica` y embeddable `JefeDirecto`, con Lombok según la sección 3.10.
- [x] Relaciones `LAZY` y `optional = false` donde corresponda; `Practica.estudiante` como `@OneToOne`.

**Aceptación:** la app arranca con `ddl-auto=validate` sin errores (las entidades coinciden con V1).

**Checkpoint:** ¿por qué `@Data` es mala idea en una entidad JPA?

### Fase 3 — Repositorios
**Objetivo:** acceso a datos con las consultas que necesitan las reglas de negocio.
- [x] Un `JpaRepository` por entidad.
- [x] Consultas derivadas: `existsByCorreo`, `existsByRut`, `findByRut`, `findByUsername`, `existsByEstudianteId` (para RN2), etc.
- [x] Listado de prácticas con `@EntityGraph` en `findAll()` para evitar N+1. Por solicitud del usuario, sin filtros ni paginación.

**Aceptación:** pruebas `@DataJpaTest` (con Testcontainers) para unicidad de RUT/correo y `UNIQUE(estudiante_id)`. Se comprueba además que **sí** se pueden guardar dos prácticas de estudiantes distintos con la misma empresa y las mismas fechas.

### Fase 4 — DTOs, mappers y validaciones
**Objetivo:** contrato de entrada/salida validado, incluido el RUT.
- [x] Records en `dto/request` y `dto/response` según las secciones 6.1 y 10.
- [x] `RutUtil` (normalizar, validar módulo 11, formatear) y `@RutValido` + validador (sección 6.3).
- [x] Anotación de clase `@RangoFechasValido` + validador.
- [x] Agregar MapStruct **a mano al `pom.xml`** (no está en Initializr) con versión explícita; en `maven-compiler-plugin` el orden de procesadores debe ser: `lombok`, `lombok-mapstruct-binding`, `mapstruct-processor`.
- [x] Mappers (`componentModel = "spring"`) que normalizan correo (minúsculas) y formatean el RUT.

**Aceptación:** pruebas unitarias de `RutUtil` con la tabla de RUT de 6.3 (válidos con y sin símbolos, dv `K` en mayúscula y minúscula, dv incorrecto, letras en el cuerpo, largo incorrecto), del validador de fechas y de los mappers.

**Checkpoint:** ¿qué problema resuelve el DTO que una entidad expuesta directamente no resuelve?

### Fase 5 — Seguridad base con JWT
**Objetivo:** login con JWT, roles y auditor actual.
- [x] Starters de seguridad y de test de seguridad.
- [x] `UserDetailsServiceImpl` sobre `usuarios`; `PasswordEncoder` BCrypt; `AuthenticationManager`.
- [x] `JwtConfig` (encoder/decoder HS256 con `app.jwt.secret`) y `JwtService` (genera el token con los claims de 7.2).
- [x] `SecurityConfig` según 7.3 (stateless, CSRF off, `/api/auth/**` público, resource server, conversor de roles, `@EnableMethodSecurity`) y respuestas 401/403 en formato `ProblemDetail`.
- [x] `AuthService` + `AuthController` con **solo el login** (`POST /api/auth/login`).
- [x] `UsuarioActual` (expone id de usuario, rol y correo del token).
- [x] `JpaAuditingConfig` + `AuditorAwareImpl` (Capa 1 de auditoría).

**Aceptación:** login correcto → 200 con token; credenciales malas → 401 genérico; endpoint protegido responde 401 sin token, 401 con token alterado/expirado y 200 con token válido; `created_by/updated_by` se llenan.

**Checkpoint:** ¿por qué la API es *stateless* con JWT y qué se pierde (y qué se gana) respecto a una sesión con cookie?

### Fase 6 — Services (interfaz + impl), transacciones, reglas de negocio y seeder
**Objetivo:** toda la lógica y la consistencia transaccional.
- [x] Interfaces `EstudianteService`, `ProfesorService`, `PracticaService` e implementaciones en `service/impl` (incluyen la creación de `Usuario` + perfil con BCrypt).
- [x] Implementar RN1–RN8 (sección 6.2) con excepciones de dominio.
- [x] Transacciones según la sección 9 (clase `readOnly`, métodos de escritura con `rollbackFor`).
- [x] `SeederConfig`: `CommandLineRunner` con `@Profile("dev")`, idempotente, según 7.6 (un profesor y un estudiante, creados vía services).
- [x] Pruebas unitarias con Mockito de cada regla; **prueba de rollback**: si falla la creación de la práctica, la empresa recién creada no debe quedar guardada.

**Aceptación:** todas las reglas cubiertas por pruebas (en especial: segunda práctica del mismo estudiante → 409; dos estudiantes distintos con la misma empresa y las mismas fechas → permitido); ningún método de escritura sin `@Transactional`; al arrancar en `dev` existen el profesor y el estudiante demo.

**Checkpoint:** ¿por qué una excepción *checked* no revierte la transacción por defecto y cómo lo resuelve `rollbackFor`?

### Fase 7 — Controllers y manejo de errores
**Objetivo:** API REST completa y segura.
- [x] `AuthController` (agrega los registros públicos de estudiante y profesor), `PracticaController`, `EstudianteController`, `ProfesorController` con los endpoints de las secciones 7.4 y 10 (`@Valid`, códigos HTTP correctos, `Location` en 201; listado de prácticas sin filtros ni paginación; `PUT /api/estudiantes/{id}` actualiza datos de perfil, no contraseña).
- [x] `@PreAuthorize` por endpoint según la matriz de permisos.
- [x] `GlobalExceptionHandler` con `ProblemDetail` para todos los casos de la sección 6.4.
- [x] (Opcional, recomendado) código de invitación para el registro público de profesores (7.5).

**Aceptación:** pruebas `MockMvc` + `spring-security-test`: registro público de ambos perfiles, estudiante no puede `PUT/DELETE` (403), no ve prácticas ajenas (404), profesor sí; RUT sin símbolos se guarda y se responde formateado.

### Fase 8 — Auditoría con Envers
**Objetivo:** historial completo y consultable.
- [x] Agregar **a mano al `pom.xml`** `org.springframework.data:spring-data-envers` (no es un starter y no está en Initializr; sin `<version>`, la gestiona el BOM). `hibernate-envers` llega de forma transitiva. Verificar con `./mvnw dependency:tree` (ver 2.1) y agregar `@EnableEnversRepositories`.
- [x] `@Audited` en las entidades y `@NotAudited` en `passwordHash`.
- [x] Revisión personalizada (usuario del JWT + fecha).
- [x] `V2__auditoria_envers.sql` con el DDL **generado** (ver sección 8, "Cuidado clave").
- [x] Endpoint `GET /api/practicas/{id}/historial` (solo PROFESOR), también para prácticas ya eliminadas.

**Aceptación:** crear → editar → eliminar una práctica produce 3 revisiones (INSERT, UPDATE, DELETE) con el usuario correcto; el historial se puede consultar después del DELETE.

**Checkpoint:** ¿qué diferencia hay entre `updated_by` (Capa 1) y el historial de Envers (Capa 2)?

### Fase 9 — Pruebas de integración
**Objetivo:** confianza en el conjunto.
- [x] Pruebas `@SpringBootTest` con Testcontainers (PostgreSQL real; verificar imports de anotaciones de test de Boot 4).
- [x] Flujo completo por rol: registro público de estudiante → login → crea su práctica → profesor la edita → historial → profesor la elimina.
- [x] Concurrencia: dos `PUT` con la misma `version` → el segundo recibe 409.
- [x] Concurrencia: dos altas simultáneas de práctica para el mismo estudiante → una sola se guarda y la otra recibe 409.
- [x] Reporte de cobertura básico (JaCoCo, opcional).

**Aceptación:** `./mvnw clean verify` en verde con todas las pruebas.

### Fase 10 — Documentación y colección Postman
**Objetivo:** entregable listo para probar.
- [ ] `README.md`: requisitos, cómo levantar Docker, variables de entorno (`JWT_SECRET`, `SEED_PASSWORD`, datos de BD), usuarios del seeder, cómo correr la app y las pruebas.
- [ ] (Opcional) springdoc-openapi con Swagger UI (verificar compatibilidad con Boot 4).
- [ ] Colección Postman exportada (`/docs/postman/`) con variables `baseUrl` y `token`; en las peticiones de login, un script de test guarda el token en la variable y las demás usan autenticación **Bearer Token** `{{token}}`.
- [ ] Escenarios incluidos en la colección:
  1. Login del profesor del seeder (guarda token).
  2. Login del estudiante del seeder.
  3. Registro público de un estudiante con RUT **sin símbolos** (la respuesta lo devuelve formateado).
  4. Registro público de un profesor.
  5. Profesor registra a otro estudiante y a otro profesor.
  6. Estudiante crea su práctica (201).
  7. Estudiante intenta crear una segunda práctica (409).
  8. Estudiante lista y ve solo la suya.
  9. Estudiante pide la práctica de otro (404).
  10. Estudiante intenta `PUT`/`DELETE` (403).
  11. Profesor crea la práctica de otro estudiante en **la misma empresa y con las mismas fechas** que la anterior (201: solape permitido).
  12. Fechas inválidas: término ≤ inicio (400 con detalle de campos).
  13. RUT con dígito verificador incorrecto y RUT con formato inválido (400).
  14. Correo o RUT duplicado (409).
  15. Profesor actualiza una práctica (200) y repite con `version` vieja (409).
  16. Profesor consulta el historial.
  17. Profesor elimina una práctica (204) y el historial conserva el registro.
  18. Petición sin token y con token alterado (401).

**Aceptación:** otra persona puede clonar el repo, seguir el README y ejecutar la colección completa sin ayuda.

---

## 12. Definición de "terminado" (global)

- [ ] Todas las fases marcadas `[x]` y `./mvnw clean verify` en verde.
- [ ] Todo el código con comentarios simples (`//`), sin Javadoc.
- [ ] Ninguna contraseña ni secreto en el repositorio; contraseñas con BCrypt, nunca devueltas en respuestas; `JWT_SECRET` solo por variable de entorno.
- [ ] Toda escritura pasa por un service transaccional; ninguna entidad se expone en la API.
- [ ] Cada cambio en la BD queda trazado (columnas de auditoría + historial Envers).
- [ ] Restricciones de integridad presentes tanto en validaciones de la aplicación como en la BD (RUT, correo, una práctica por estudiante).
- [ ] Seeder funcionando en perfil `dev`; colección Postman y README entregados.
