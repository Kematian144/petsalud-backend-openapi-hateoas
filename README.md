# PetSalud Backend - Semana 8 (OpenAPI + HATEOAS + Seguridad JWT)

Backend RESTful para Clinica Veterinaria PetSalud desarrollado con Spring Boot 3.3.6, Java 17, Spring Security + JWT, Spring HATEOAS y Springdoc OpenAPI 3.

## Estructura del proyecto

- `src/main/java/com/petsalud/backendpetsalud/config`: Configuracion de OpenAPI (`OpenApiConfig`) y datos iniciales para perfil local (`DataInitializer`).
- `src/main/java/com/petsalud/backendpetsalud/controller`: Controladores REST documentados con `@Tag`, `@Operation`, `@ApiResponses` y enlaces HATEOAS (`EntityModel`, `CollectionModel`).
- `src/main/java/com/petsalud/backendpetsalud/dto`: Objetos de transferencia y validacion de entrada/salida.
- `src/main/java/com/petsalud/backendpetsalud/entity`: Entidades JPA (`Usuario`, `Mascota`, `Cita`, `ExpedienteMedico`, `Producto`, `Venta`, `Recompensa`, `Notificacion`, `Rol`).
- `src/main/java/com/petsalud/backendpetsalud/repository`: Repositorios Spring Data JPA.
- `src/main/java/com/petsalud/backendpetsalud/security`: Configuracion de seguridad stateless, filtros JWT, blacklist y reglas de propiedad (`OwnershipSecurityService`).
- `src/main/java/com/petsalud/backendpetsalud/service`: Logica de negocio transaccional y validaciones.
- `src/test/java`: Pruebas unitarias de servicios y seguridad, mas pruebas de integracion MockMvc para seguridad, OpenAPI y HATEOAS.

## Ejecucion de pruebas y cobertura

El repositorio incluye Maven Wrapper (`mvnw`, `mvnw.cmd` y `.mvn/wrapper/maven-wrapper.properties`) para ejecutar de forma reproducible sin instalar Maven globalmente:

```bash
# Windows
.\mvnw.cmd clean test

# Linux / macOS
./mvnw clean test
```

Resultados verificados:
- Surefire: 45 pruebas ejecutadas, 0 fallos, 0 errores, 0 omitidas.
- JaCoCo: reporte generado en `target/site/jacoco/index.html`.

## Ejecucion local y Swagger UI

Para levantar el servidor localmente sin requerir MySQL, usar el perfil `local` (base H2 en memoria con datos de prueba):

```bash
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

Endpoints de documentacion:
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Especificacion OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Credenciales de prueba (perfil `local`):
- Admin: `admin@petsalud.cl` / `Admin1234`
- Veterinario: `vet@petsalud.cl` / `Vet12345`
- Cliente: `cliente@petsalud.cl` / `Cliente123`
