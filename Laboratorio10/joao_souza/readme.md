# Laboratorio 10 — CRUD de cursos

**Integrante:** Adriano Joao Souza Reyna (HeyArnoldo) — Grupo 5.

## Qué agrega este laboratorio

- `CourseInputDto` para alta y edición, separado del DTO de salida.
- Formulario Thymeleaf (`cursos/formulario.html`) para crear, editar y eliminar.
- Excepciones de dominio (`CourseNotFoundException`, `DuplicateCourseTitleException`, `InvalidCourseDataException`) y `CourseApiExceptionHandler` para respuestas JSON.
- Pruebas de servicio, controladores y CRUD de persistencia.

## Ejecutar

Desde `Laboratorio10/joao_souza/techlab-web` en PowerShell:

```powershell
Copy-Item .env.example .env   # completar las contraseñas localmente, no subir .env
docker compose up -d mysql
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Requisitos: JDK 25, Docker Desktop, puertos 8080 y 3307 libres.
Las variables de `.env` deben definirse también en la terminal que ejecuta Maven.
