# Laboratorio 14 — Usuarios y roles en base de datos

**Integrante:** Adriano Joao Souza Reyna (HeyArnoldo) — Grupo 5.

## Qué agrega este laboratorio

- Migración `V4__create_users_and_roles.sql`.
- Paquete `security` con la carga de usuarios desde MySQL.
- `SecurityConfig` actualizado con roles.
- Perfil `lab` (`application-lab.properties`).

## Ejecutar

Desde `Laboratorio14/joao_souza/techlab-web` en PowerShell:

```powershell
Copy-Item .env.example .env   # completar las contraseñas localmente, no subir .env
docker compose up -d mysql
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Requisitos: JDK 25, Docker Desktop, puertos 8080 y 3307 libres.
Las variables de `.env` deben definirse también en la terminal que ejecuta Maven.
