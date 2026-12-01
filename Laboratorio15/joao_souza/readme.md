# Laboratorio 15 — Autenticación con JWT

**Integrante:** Adriano Joao Souza Reyna (HeyArnoldo) — Grupo 5.

## Qué agrega este laboratorio

- `config/JwtConfig` para firmar y validar tokens (issuer y audience configurables).
- Dependencias JWT en `pom.xml`.
- El secreto se lee de `TECHLAB_JWT_SECRET_B64`; nunca se sube al repositorio.

## Ejecutar

Desde `Laboratorio15/joao_souza/techlab-web` en PowerShell:

```powershell
Copy-Item .env.example .env   # completar las contraseñas localmente, no subir .env
docker compose up -d mysql
$env:TECHLAB_JWT_SECRET_B64 = '<clave base64 local>'
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Requisitos: JDK 25, Docker Desktop, puertos 8080 y 3307 libres.
Las variables de `.env` deben definirse también en la terminal que ejecuta Maven.
