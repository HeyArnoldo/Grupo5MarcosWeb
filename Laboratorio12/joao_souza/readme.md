# Laboratorio 12 — Pruebas de integración

**Integrante:** Adriano Joao Souza Reyna (HeyArnoldo) — Grupo 5.

## Qué agrega este laboratorio

- Ajustes en `pom.xml` y `application.properties` para pruebas.
- Configuración de pruebas en `src/test/resources/application.properties`.
- Pruebas de integración CRUD actualizadas (`CourseCrudIntegrationTests`).

## Ejecutar

Desde `Laboratorio12/joao_souza/techlab-web` en PowerShell:

```powershell
Copy-Item .env.example .env   # completar las contraseñas localmente, no subir .env
docker compose up -d mysql
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Requisitos: JDK 25, Docker Desktop, puertos 8080 y 3307 libres.
Las variables de `.env` deben definirse también en la terminal que ejecuta Maven.
