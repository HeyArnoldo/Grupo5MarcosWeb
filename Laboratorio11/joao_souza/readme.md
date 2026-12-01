# Laboratorio 11 — Categorías y Bean Validation

**Integrante:** Adriano Joao Souza Reyna (HeyArnoldo) — Grupo 5.

## Qué agrega este laboratorio

- Entidad `Category` con relación a `Course` (migración `V3__add_categories_and_relationship.sql`).
- `CategoryDto`, `CategoryRepository` y `CategoryNotFoundException`.
- Validaciones Jakarta (`@NotBlank`, `@Size`, `@Min`...) en `CourseInputDto` con mensajes en `ValidationMessages.properties`.
- Pruebas de validación (`CourseInputDtoValidationTests`).

## Ejecutar

Desde `Laboratorio11/joao_souza/techlab-web` en PowerShell:

```powershell
Copy-Item .env.example .env   # completar las contraseñas localmente, no subir .env
docker compose up -d mysql
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Requisitos: JDK 25, Docker Desktop, puertos 8080 y 3307 libres.
Las variables de `.env` deben definirse también en la terminal que ejecuta Maven.
