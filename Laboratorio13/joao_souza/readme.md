# Laboratorio 13 — Spring Security

**Integrante:** Adriano Joao Souza Reyna (HeyArnoldo) — Grupo 5.

## Qué agrega este laboratorio

- Dependencia Spring Security y `config/SecurityConfig`.
- `LoginController` y `PerfilController` con vistas en `templates/auth`.
- `web/GlobalViewModel` y `web/SecurityView` para mostrar el usuario en el layout.
- Pruebas de seguridad en `src/test/.../security`.

## Ejecutar

Desde `Laboratorio13/joao_souza/techlab-web` en PowerShell:

```powershell
Copy-Item .env.example .env   # completar las contraseñas localmente, no subir .env
docker compose up -d mysql
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

Requisitos: JDK 25, Docker Desktop, puertos 8080 y 3307 libres.
Las variables de `.env` deben definirse también en la terminal que ejecuta Maven.
