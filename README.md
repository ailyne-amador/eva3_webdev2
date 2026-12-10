# API REST de Registro de Prácticas Profesionales

API REST para registrar estudiantes, profesores y prácticas profesionales. No incluye interfaz web; se prueba con Postman.

## Requisitos

- Java 21.
- Docker Engine con Docker Compose.
- Git.
- Postman para ejecutar la colección incluida.

## Configuración local

1. Copia `.env.example` a `.env`:

   ```bash
   cp .env.example .env
   ```

   En PowerShell:

   ```powershell
   Copy-Item .env.example .env
   ```

2. Edita `.env`. Docker Compose y la aplicación leen este archivo. La aplicación ya importa `.env` desde `application.properties`.

| Variable | Uso |
|---|---|
| `DB_HOST` | Host de PostgreSQL; `localhost` al ejecutar la aplicación desde el equipo. |
| `DB_PORT` | Puerto publicado por Compose; por defecto, `5432`. |
| `DB_NAME` | Nombre de la base de datos. |
| `DB_USER` | Usuario de PostgreSQL. |
| `DB_PASSWORD` | Contraseña local de PostgreSQL. |
| `JWT_SECRET` | Secreto local para firmar JWT; obligatorio y de al menos 32 caracteres. Reemplaza el valor de ejemplo. |
| `SEED_PASSWORD` | Contraseña obligatoria de las cuentas semilla cuando se activa `dev`; defínela en `.env` (8–72 caracteres). No hay valor predeterminado en el repositorio. |
| `PROFESSOR_REGISTRATION_CODE` | Código opcional para limitar el registro público de profesores. Si se configura, la colección Postman debe usar el mismo valor. |

Puedes generar un secreto local con `openssl rand -hex 32` y copiar su salida a `JWT_SECRET`. No guardes el secreto real en el repositorio; `.env` está ignorado por Git. No uses las credenciales de desarrollo fuera de un entorno local.

Si cambias `SEED_PASSWORD` después de que el seeder ya creó las cuentas, el seeder no modifica las contraseñas existentes. Para volver a crear una base vacía puedes ejecutar `docker compose down -v` y luego levantarla de nuevo; **esto borra todos los datos del volumen local**.

## Levantar la base y ejecutar la API

Desde la raíz del repositorio:

```bash
docker compose up -d
docker compose ps
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

Espera a que el servicio `postgres` aparezca como `healthy` antes de iniciar la aplicación. Flyway aplica las migraciones al arrancar. El perfil `dev` no se activa por defecto; al activarlo explícitamente crea, si aún no existen, estos usuarios; no crea prácticas:

| Rol | Correo | Contraseña |
|---|---|---|
| Profesor | `profesor@practicas.local` | `SEED_PASSWORD` definida en `.env` |
| Estudiante | `estudiante@practicas.local` | `SEED_PASSWORD` definida en `.env` |

En Windows PowerShell, usa el wrapper `.\mvnw.cmd` en lugar de `./mvnw`; por ejemplo:

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"; .\mvnw.cmd spring-boot:run
```

La API queda disponible en `http://localhost:8080`.

Para detener PostgreSQL sin borrar los datos:

```bash
docker compose down
```

## Pruebas

Ejecuta la verificación completa del proyecto desde la raíz. Testcontainers necesita Docker disponible:

```bash
./mvnw clean verify
```

En Windows PowerShell:

```powershell
.\mvnw.cmd clean verify
```

El reporte HTML básico de cobertura se genera en `target/site/jacoco/index.html` al finalizar la verificación.

## Colección Postman

Importa [`docs/postman/registro-practicas.postman_collection.json`](docs/postman/registro-practicas.postman_collection.json) en Postman. Antes de ejecutar la colección, revisa sus variables:

- `baseUrl`: por defecto, `http://localhost:8080`.
- `seedPassword`: complétala con el mismo valor de `SEED_PASSWORD` usado para iniciar la API con perfil `dev`; la colección no guarda una contraseña predeterminada.
- `professorRegistrationCode`: déjala vacía salvo que hayas configurado `PROFESSOR_REGISTRATION_CODE`; en ese caso, usa el mismo código.
- `token`: la colección lo administra en los scripts de login; no es necesario pegarlo manualmente.

Ejecuta la colección completa en el orden exportado. Los scripts guardan tokens e IDs, generan correos y RUT de prueba únicos, y verifican los códigos HTTP y respuestas. El caso de solape se ejecuta justo después de crear la primera práctica porque reutiliza sus fechas y empresa. La colección elimina la práctica principal al final, pero los usuarios de prueba y la práctica del segundo estudiante permanecen en la base de datos.

Para reiniciar todos los datos locales, usa `docker compose down -v` y vuelve a iniciar la aplicación; el comando elimina el volumen de PostgreSQL.
