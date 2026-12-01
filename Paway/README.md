# Paway — Tercer avance

Aplicación de envíos que integra los cinco módulos del primer avance con **Spring Boot, Spring MVC, Thymeleaf y Bootstrap**. El cotizador, el panel administrativo, el historial del cliente, el rastreo y el libro de reclamaciones comparten los mismos datos, guardados en **PostgreSQL** con Spring Data JPA (Hibernate) y migraciones Flyway.

El [Capítulo III del Avance 3](docs/avance3/README.md) presenta el diagrama relacional (3.4), el prototipo y su recorrido (3.5), y los componentes y la arquitectura (3.6), con diagramas renderizados y fuentes Mermaid editables.

## Ejecutar

Necesitas un JDK **21 o superior** y conexión a Internet para la primera descarga de Maven y dependencias. Para el modo PostgreSQL necesitas Docker; el modo local usa H2 en memoria y no requiere Docker. El proyecto conserva `java.version=21`: puede compilarse con JDK 26 sin cambiar la versión objetivo. Bootstrap e iconos se cargan desde CDN.

Desde la carpeta `Paway`, en PowerShell:

```powershell
docker compose up -d          # PostgreSQL 16 en localhost:5440 (base, usuario y clave: paway)
.\mvnw.cmd spring-boot:run
```

Al arrancar, Flyway crea las tablas (`V1`), carga los datos de demostración (`V2`) y crea la tabla de cuentas (`V3`); Hibernate solo **valida** el esquema (`ddl-auto=validate`). `docker compose down` detiene la base y conserva los datos en el volumen `paway-postgres-data`; `docker compose down -v` los borra.

| Variable | Valor por defecto | Uso |
|---|---|---|
| `PAWAY_DB_URL` | `jdbc:postgresql://localhost:5440/paway` | URL JDBC de PostgreSQL |
| `PAWAY_DB_USER` | `paway` | Usuario |
| `PAWAY_DB_PASSWORD` | `paway` | Contraseña (en producción, como secreto) |
| `PORT` | `5000` | Puerto HTTP de la aplicación |
| `PAWAY_ADMIN_EMAIL` | _(vacío)_ | Correo de la cuenta de administrador |
| `PAWAY_ADMIN_PASSWORD` | _(vacío)_ | Contraseña del administrador (8 a 72 caracteres, como secreto) |
| `PAWAY_COOKIE_SECURE` | `false` | `true` en producción (HTTPS) para enviar las cookies (JWT y sesión) solo por HTTPS |
| `PAWAY_JWT_SECRET` | secreto de desarrollo | Clave HS256 de al menos 32 caracteres. **Obligatoria en producción** (como secreto) |
| `PAWAY_JWT_EXPIRATION` | `PT1H` | Vigencia del token (duración ISO-8601, por ejemplo `PT30M`) |

La cuenta de administrador se crea al arrancar solo si `PAWAY_ADMIN_EMAIL` y `PAWAY_ADMIN_PASSWORD` están definidas y ese correo aún no tiene cuenta. No hay contraseña por defecto: sin estas variables la aplicación registra un aviso (`No admin account configured`) y arranca sin administrador. Una contraseña de menos de 8 caracteres detiene el arranque. Cambiar la variable después no modifica una cuenta ya creada.

```powershell
$env:PAWAY_ADMIN_EMAIL = 'admin@paway.local'
$env:PAWAY_ADMIN_PASSWORD = '<elige-una-clave>'
.\mvnw.cmd spring-boot:run
```

Abre **http://localhost:5000** (o el puerto de `PORT`). En Linux/macOS usa `sh ./mvnw spring-boot:run`.

Si tu Java está instalado con NetBeans y no está en el PATH, puedes definirlo solo para esa terminal:

```powershell
$env:JAVA_HOME = 'C:\Program Files\Apache NetBeans\jdk'
.\mvnw.cmd spring-boot:run
```

## Demostrar la integración

1. En **Entrar → Crear cuenta**, registra un cliente con nombre, DNI, correo, teléfono y contraseña. Entras directamente a su panel.
2. Sal y entra con la cuenta de administrador (variables `PAWAY_ADMIN_*`). Registra un envío para el cliente creado; copia la guía generada.
3. Consulta esa guía en **Rastrear**. Una guía inexistente muestra un mensaje, no un resultado simulado.
4. En administración, abre **Ver** y actualiza el estado a **En tránsito** con una observación. Vuelve a rastrear: verás el nuevo estado y el evento.
5. Sal y entra con el correo y la contraseña del cliente. El envío aparece en su historial, con el mismo importe y estado.
6. Cotiza un envío y pulsa **Solicitar envío**. Los datos de cotización pasan al formulario del cliente, incluso si primero debes iniciar sesión o crear la cuenta.
7. Prueba editar, filtrar y anular desde administración. La anulación conserva la guía y el historial; no permite modificar después el envío.

Hay cuatro envíos iniciales, con guías `PW-<año>-0001` a `0004`, y dos clientes de demostración **sin cuenta**: nadie puede iniciar sesión como ellos, pero sus envíos se rastrean por guía. El año es el de la fecha en que se aplicó la migración `V2`. Los registros y cambios **se conservan al reiniciar** la aplicación.

### Cuentas

- `/registro` crea, en una sola transacción, el remitente (`customer`) y su cuenta `CLIENT`. Un correo (sin distinguir mayúsculas) o DNI ya registrado muestra «ya está registrado» en el campo.
- `/login` pide correo y contraseña. Un correo desconocido y una contraseña incorrecta muestran el mismo mensaje. Al entrar se emite un JWT (ver «Seguridad»).
- Las contraseñas se guardan con **BCrypt**; nunca en texto plano ni en los registros.
- `/admin/**` exige la cuenta `ADMIN` y `/cliente/**` una cuenta `CLIENT`. Un cliente solo crea envíos a su nombre: el remitente sale del token, no del formulario.
- Pendiente: no hay límite de intentos de inicio de sesión, recuperación de contraseña ni verificación del correo.

## Seguridad (Spring Security + JWT)

Autenticación, autorización y JWT con **Spring Security 7** (`spring-boot-starter-security`) y la librería JOSE de Spring (`spring-security-oauth2-jose`, Nimbus, HS256). Hay dos cadenas de filtros, ambas **sin estado** (`SessionCreationPolicy.STATELESS`):

| Cadena | Rutas | Credencial | CSRF |
|---|---|---|---|
| Web (Thymeleaf) | todo excepto `/api/**` | cookie `paway_token` (`HttpOnly`, `SameSite=Lax`, `Secure` con `PAWAY_COOKIE_SECURE=true`) con el JWT | Activo: cada formulario `th:action` envía su token `_csrf` |
| API REST | `/api/**` | cabecera `Authorization: Bearer <jwt>` | Desactivado (no hay credenciales automáticas del navegador) |

- **Autenticación:** `AccountUserDetailsService` (un `UserDetailsService` sobre `AccountRepository`) y `DaoAuthenticationProvider` con `BCryptPasswordEncoder`. El formulario `/login` y `POST /api/auth/login` usan el mismo `LoginService`.
- **Autorización:** `/admin/**` → `hasRole("ADMIN")`, `/cliente/**` → `hasRole("CLIENT")`, `/api/admin/**` → `hasRole("ADMIN")`. Un visitante anónimo es redirigido a `/login` (API: `401`); un rol incorrecto va a `/login` (API: `403`). Las páginas públicas, los estáticos y `/api/v1/destinos/**` no exigen sesión.
- **Token:** claims `iss`, `sub` (id de cuenta), `iat`, `exp` y `role`. En cada petición se vuelve a leer la cuenta: una cuenta eliminada o con otro rol deja de funcionar. «Salir» (`POST /logout`) borra la cookie.
- **Configuración:** `paway.jwt.secret` (`PAWAY_JWT_SECRET`) y `paway.jwt.expiration` (`PAWAY_JWT_EXPIRATION`). El secreto por defecto es solo para desarrollo: se avisa en el log y la aplicación no arranca con él si `PAWAY_COOKIE_SECURE=true` (como en la imagen Docker).
- La sesión HTTP del servidor ya no autentica: solo guarda el token CSRF y datos temporales de formularios (cotización pendiente, tokens del libro de reclamaciones).

Ejemplo con el perfil local (`admin@paway.local` / `Admin12345!`, solo para H2 en memoria):

```bash
# 1. Obtener el token
curl -s -X POST http://localhost:5000/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"admin@paway.local","password":"Admin12345!"}'
# {"token":"eyJhbGciOi...","type":"Bearer","expiresIn":3600,"role":"ADMIN"}

# 2. Llamar a un endpoint protegido
TOKEN=eyJhbGciOi...
curl -s http://localhost:5000/api/me -H "Authorization: Bearer $TOKEN"
curl -s http://localhost:5000/api/envios -H "Authorization: Bearer $TOKEN"

# Sin token: 401. Un cliente en /api/admin/envios: 403.
curl -i http://localhost:5000/api/me
```

## Ejecutar sin Docker

Para iniciar rápidamente la aplicación sin instalar PostgreSQL, usa el perfil local:

```powershell
.\mvnw.cmd -Dspring-boot.run.profiles=local spring-boot:run
```

Este perfil usa H2 en memoria, crea el esquema desde las entidades y carga los datos de demostración. Crea el administrador `admin@paway.local` con la contraseña `Admin12345!` (se puede cambiar con `PAWAY_ADMIN_EMAIL` y `PAWAY_ADMIN_PASSWORD`). Los cambios se restablecen al cerrar la aplicación. PostgreSQL sigue siendo el modo persistente recomendado para despliegues.

## Docker, Coolify y PostgreSQL

Desde `Paway`, con Docker Desktop iniciado:

```powershell
docker build -t paway:local .
docker run --rm --name paway -p 8080:8080 --add-host=host.docker.internal:host-gateway -e PAWAY_DB_URL=jdbc:postgresql://host.docker.internal:5440/paway -e PAWAY_JWT_SECRET -e PAWAY_ADMIN_EMAIL=admin@paway.local -e PAWAY_ADMIN_PASSWORD paway:local
```

Para Coolify: Build Pack **Dockerfile**, Base Directory **`/Paway`**, Dockerfile Location **`/Dockerfile`** y puerto **`8080`**. La ruta de salud es **`/actuator/health`**. Define `PAWAY_JWT_SECRET` (secreto), `PAWAY_ADMIN_EMAIL` y `PAWAY_ADMIN_PASSWORD` (secreto). La imagen ya fija `PAWAY_COOKIE_SECURE=true` y no arranca sin `PAWAY_JWT_SECRET`.

La [guía de despliegue](docs/deployment.md) detalla la configuración y la conexión con un recurso PostgreSQL de Coolify.

## Identidad visual

La marca tiene dos piezas en `src/main/resources/static/images`: `isotipo.svg` (la llama sola, para pantallas pequeñas, favicon y pie) y `logo-paway.svg` (llama y nombre en rojo, para pantallas anchas, acceso y comprobantes). Cabecera, pie y acceso comparten la marca, con una portada clara y adaptable a móviles.

La portada incluye un banner ilustrado de ciudad y vehículos, accesos rojos para enviar/rastrear/cotizar y fotografías de stock relacionadas con logística. El cotizador utiliza una ilustración de reparto. El [detalle de recursos visuales y SEO](docs/visual-assets.md) documenta sus fuentes y la imagen social de 1200 × 630 para **https://paway.groowtech.com**.

## Qué aplicamos de los laboratorios

| Concepto | Aplicación en Paway |
|---|---|
| Spring MVC | Controladores con rutas GET/POST, formularios y redirección tras guardar |
| Servicios y modelos | Reglas de cotización y envíos separadas de la interfaz |
| Thymeleaf | Tablas, condiciones, formularios enlazados y fragmentos compartidos |
| Bootstrap 5.3.2 | Navbar adaptable, tarjetas, tablas, formularios con validación (servidor y `was-validated`), alertas, toast de confirmación, carrusel (inicio), acordeón (ayuda), modales de confirmación (anular envío, cambiar estado, responder reclamo), popovers y tooltips (cotizador y tablas) |
| Spring Security y JWT | Cadenas web (cookie `HttpOnly`) y API (Bearer), roles `ADMIN`/`CLIENT`, BCrypt, CSRF en formularios |
| REST y JavaScript | API JSON de distritos consumida al cambiar la provincia |
| ORM / Hibernate y Spring Data JPA | Entidades `CustomerEntity`, `AgencyEntity`, `ShipmentEntity`, `ShipmentEventEntity` y `ComplaintEntity`; repositorios y consultas con `Specification` |
| Relaciones entre tablas | Cliente 1—N envío, agencia 1—N envío, envío 1—N evento de rastreo, con claves foráneas |
| Validación | Restricciones en formularios y entidades (Bean Validation), repetidas como `CHECK` en la base de datos |
| Transacciones y concurrencia | Servicios `@Transactional` y bloqueo optimista con `@Version` en el envío |
| Pruebas | Tarifas, repositorios, servicios y recorridos MockMvc contra PostgreSQL real (Testcontainers) |

## Rutas principales

| Ruta | Función |
|---|---|
| `/` | Inicio y búsqueda de guía |
| `/cotizar` | Cotización y solicitud de envío |
| `/rastrear?guide=...` | Estado e historial del envío |
| `/login` | Inicio de sesión con correo y contraseña (emite el JWT en cookie) |
| `/logout` (POST) | Cierra la sesión y borra la cookie |
| `/registro` | Creación de una cuenta de cliente |
| `/cliente` | Perfil e historial del cliente en sesión |
| `/admin` | Gestión, filtros, paginación, agencias e indicadores |
| `/api/v1/destinos/{provincia}/distritos` | Distritos en formato JSON (público) |
| `/api/auth/login` (POST) | Credenciales en JSON → `{token, type, expiresIn, role}` |
| `/api/me` | Cuenta del token (Bearer) |
| `/api/envios` | Envíos del cliente del token; el administrador ve todos (Bearer) |
| `/api/admin/envios` | Todos los envíos; solo `ADMIN` (Bearer) |

## Tarifas y cobertura

Se conserva la fórmula del cotizador del primer avance:

```text
total = (tarifa base + max(peso - 2, 0) × 3 + recargo de categoría) × cantidad
```

- Tarifa base: Lima S/ 10, Huarochirí S/ 18, Huaral S/ 20 y Cañete S/ 22.
- Recargos: textil/otros S/ 0, hogar e higiene S/ 2, tecnología S/ 5 y joyería S/ 13.
- El peso es por paquete. Se aceptan hasta dos decimales, de 0.01 a 1000 kg, y de 1 a 100 paquetes por envío.
- Las agencias de demostración se alinean con esta cobertura. No se asignan tarifas nacionales que no estaban definidas en el primer avance.
- Los importes usan `BigDecimal` y se recalculan al guardar; no se acepta un total enviado por el navegador.

## Estructura

```text
src/main/java/pe/edu/utp/Paway/
├── api/          # API REST protegida con JWT (login, /api/me, /api/envios)
├── config/       # Creación del administrador
├── controller/   # Rutas MVC, datos comunes y API de distritos
├── security/     # SecurityFilterChain, JWT, UserDetailsService y cookie de sesión
├── dto/          # Formularios y restricciones de entrada
├── entity/       # Entidades JPA (tablas de PostgreSQL)
├── model/        # Objetos de vista: cliente, envío, estados y eventos
├── repository/   # Repositorios Spring Data JPA
└── service/      # Casos de uso transaccionales y cotización
src/main/resources/
├── db/migration/ # Migraciones Flyway: V1 esquema, V2 datos de demostración, V3 cuentas
├── templates/    # Vistas y fragmentos Thymeleaf
└── static/       # CSS y JavaScript
```

Los módulos originales se encuentran en `../Avance del Proyecto/Avance1`. Esta aplicación retoma sus pantallas y funciones con un layout común y operaciones en el servidor.

## Verificar

```powershell
.\mvnw.cmd test
```

En Linux/macOS: `sh ./mvnw -B -ntp test`. Para verificar y generar el JAR ejecutable: `sh ./mvnw -B -ntp verify`.

Las pruebas levantan su propio PostgreSQL con **Testcontainers**: solo necesitan Docker en ejecución, no la base de `compose.yaml`. Comprueban las migraciones sobre una base vacía, la unicidad de la guía, el orden del historial, las restricciones de validación y `CHECK`, el bloqueo optimista, el libro de reclamaciones, las tarifas, validaciones, vistas, API, registro e inicio de sesión, acceso por rol, que un cliente no pueda suplantar a otro, traslado de cotización, asociación del cliente, registro, edición, rastreo, actualización de estados, anulación y paginación.

`SecurityFlowTests` usa el perfil `local` (H2) y **no necesita Docker**: comprueba el login JWT de la API, el acceso con y sin token (`401`), la expiración y firma ajena, los roles (`403`), la redirección de `/admin` a `/login`, la cookie `HttpOnly`/`SameSite=Lax` y el rechazo de POST sin token CSRF.

También verifican que Ayuda describa la persistencia actual y que una restricción de PostgreSQL rechace un registro con HTTP 409, sin alterar las filas existentes ni exponer el nombre de la restricción en la página de error.
