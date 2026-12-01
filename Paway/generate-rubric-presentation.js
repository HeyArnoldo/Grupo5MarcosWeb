// Builds Paway_Rubrica.pptx: the final presentation split by presenter. Each part shows the tools,
// the views (screenshots from https://paway.groowtech.com, stored in docs/rubrica/capturas) and key code.
// Run: node generate-rubric-presentation.js   (requires the pptxgenjs package)
const fs = require('fs');
const path = require('path');
const pptxgen = require('pptxgenjs');

const pptx = new pptxgen();
const W = 13.333;
const H = 7.5;
const C = {
  red: 'B01116', redDark: '790D12', ink: '20262E', muted: '606A75', paper: 'F5F5F2',
  white: 'FFFFFF', line: 'D9DDE0', teal: '2D777B', green: '1F7A4D', paleRed: 'F9E9E8',
  paleTeal: 'E7F1F0', code: '0D1117', codeInk: 'E6EDF3',
};

const root = __dirname;
const shots = path.join(root, 'docs/rubrica/capturas');
const logo = path.join(root, 'src/main/resources/static/images/logo-paway.png');
const output = path.join(root, 'Paway_Rubrica.pptx');
const PROD = 'paway.groowtech.com';

const TEAM = {
  evelyn: { name: 'Evelyn Crisherat Cruz Quispe', github: 'smilyng7', part: 'Herramientas y arquitectura', criteria: 'Criterio 3 · Spring Boot' },
  anderson: { name: 'Anderson Velasquez', github: null, part: 'Inicio responsivo y base de datos', criteria: 'Criterios 1 y 5 · Responsive y JPA' },
  yeira: { name: 'Yeira Nikole Chambi Rios', github: 'MushuIsHere', part: 'Cotizar y rastrear', criteria: 'Criterios 2 y 4 · Bootstrap y Thymeleaf' },
  brayan: { name: 'Brayan Jesus Lopez Sacha', github: 'MrHuntersini', part: 'Cuenta del cliente', criteria: 'Criterios 2 y 4 · Bootstrap y Thymeleaf' },
  joao: { name: 'Adriano Joao Souza Reyna', github: 'HeyArnoldo', part: 'Administración, seguridad y despliegue', criteria: 'Criterio 6 · Spring Security + JWT' },
};
const ORDER = ['evelyn', 'anderson', 'yeira', 'brayan', 'joao'];

pptx.layout = 'LAYOUT_WIDE';
pptx.author = 'Grupo 5';
pptx.title = 'Paway | Presentación final';
pptx.subject = 'Marcos de Desarrollo Web — trabajo final';
pptx.lang = 'es-PE';
pptx.theme = { headFontFace: 'Aptos Display', bodyFontFace: 'Aptos', lang: 'es-PE' };

/** Reads PNG width/height from the IHDR chunk. */
function pngSize(file) {
  const b = fs.readFileSync(file);
  return { w: b.readUInt32BE(16), h: b.readUInt32BE(20) };
}

let page = 0;
function base(slide, section, presenter) {
  page += 1;
  slide.background = { color: C.paper };
  slide.addShape(pptx.ShapeType.rect, { x: 0, y: 0, w: W, h: 0.12, line: { color: C.red, transparency: 100 }, fill: { color: C.red } });
  if (section) {
    slide.addText(section.toUpperCase(), { x: 0.62, y: 0.32, w: 8, h: 0.22, fontSize: 9, bold: true, color: C.red, charSpacing: 0.8, margin: 0 });
  }
  if (presenter) {
    const p = TEAM[presenter];
    slide.addText('Expone: ' + p.name.split(' ').slice(0, 2).join(' '), { x: 7.6, y: 0.3, w: 5.1, h: 0.24, fontSize: 10, bold: true, color: C.teal, align: 'right', margin: 0 });
  }
  slide.addText(`PAWAY  /  GRUPO 5  /  ${PROD}`, { x: 6.5, y: 7.13, w: 5.7, h: 0.18, fontSize: 8, bold: true, color: C.muted, align: 'right', margin: 0 });
  slide.addText(String(page).padStart(2, '0'), { x: 12.35, y: 7.1, w: 0.38, h: 0.22, fontSize: 9, bold: true, color: C.red, align: 'right', margin: 0 });
}

function title(slide, text, sub) {
  slide.addText(text, { x: 0.62, y: 0.6, w: 12, h: 0.62, fontFace: 'Aptos Display', fontSize: 28, bold: true, color: C.ink, margin: 0 });
  if (sub) slide.addText(sub, { x: 0.62, y: 1.22, w: 12, h: 0.34, fontSize: 13, color: C.muted, margin: 0 });
}

/** Screenshot fitted inside a box, with a thin frame and a caption underneath. */
function shot(slide, name, box, caption) {
  const file = path.join(shots, name + '.png');
  const s = pngSize(file);
  const capH = caption ? 0.34 : 0;
  const scale = Math.min(box.w / s.w, (box.h - capH) / s.h);
  const w = s.w * scale;
  const h = s.h * scale;
  const x = box.x + (box.w - w) / 2;
  const y = box.y;
  slide.addShape(pptx.ShapeType.rect, { x: x - 0.03, y: y - 0.03, w: w + 0.06, h: h + 0.06, line: { color: C.line, width: 0.8 }, fill: { color: C.white }, shadow: { type: 'outer', blur: 4, offset: 1.5, angle: 90, opacity: 0.18, color: '000000' } });
  slide.addImage({ path: file, x, y, w, h });
  if (caption) {
    slide.addText(caption, { x: box.x, y: y + h + 0.08, w: box.w, h: 0.26, fontSize: 10, italic: true, color: C.muted, align: 'center', margin: 0, fit: 'shrink' });
  }
}

function bullets(slide, items, x, y, w, gap = 0.62, fontSize = 13) {
  items.forEach((item, i) => {
    const yy = y + i * gap;
    slide.addShape(pptx.ShapeType.ellipse, { x, y: yy + 0.1, w: 0.11, h: 0.11, line: { color: C.red, transparency: 100 }, fill: { color: C.red } });
    slide.addText(item, { x: x + 0.24, y: yy, w: w - 0.24, h: gap - 0.06, fontSize, color: C.ink, valign: 'top', margin: 0, fit: 'shrink' });
  });
}

function code(slide, file, text, x, y, w, h) {
  slide.addShape(pptx.ShapeType.roundRect, { x, y, w, h, rectRadius: 0.06, line: { color: C.code, width: 0.5 }, fill: { color: C.code } });
  if (file) slide.addText(file, { x: x + 0.16, y: y + 0.08, w: w - 0.32, h: 0.22, fontFace: 'Consolas', fontSize: 9, color: '8B949E', margin: 0 });
  const top = file ? 0.36 : 0.1;
  slide.addText(text, { x: x + 0.16, y: y + top, w: w - 0.32, h: h - top - 0.1, fontFace: 'Consolas', fontSize: 10, color: C.codeInk, valign: 'top', margin: 0, fit: 'shrink' });
}

function presenterCover(key, number, topics) {
  const p = TEAM[key];
  const s = pptx.addSlide();
  base(s);
  s.background = { color: C.red };
  s.addText(`PARTE ${number} DE 5`, { x: 0.9, y: 1.4, w: 8, h: 0.3, fontSize: 12, bold: true, color: 'F6C9C9', charSpacing: 1, margin: 0 });
  s.addText(p.part, { x: 0.9, y: 1.85, w: 11.5, h: 1.0, fontFace: 'Aptos Display', fontSize: 40, bold: true, color: C.white, margin: 0 });
  s.addText(p.name, { x: 0.9, y: 3.0, w: 11, h: 0.5, fontSize: 22, color: C.white, margin: 0 });
  if (p.github) s.addText('GitHub: @' + p.github, { x: 0.9, y: 3.5, w: 11, h: 0.35, fontSize: 14, color: 'F6C9C9', margin: 0 });
  s.addText(p.criteria, { x: 0.9, y: 4.2, w: 11, h: 0.35, fontSize: 14, bold: true, color: C.white, margin: 0 });
  topics.forEach((t, i) => {
    s.addShape(pptx.ShapeType.roundRect, { x: 0.9 + i * 3.9, y: 5.1, w: 3.6, h: 0.9, rectRadius: 0.08, line: { color: C.white, width: 1 }, fill: { color: C.redDark } });
    s.addText(t, { x: 0.9 + i * 3.9, y: 5.1, w: 3.6, h: 0.9, fontSize: 14, bold: true, color: C.white, align: 'center', valign: 'mid', margin: 0.1, fit: 'shrink' });
  });
}

// ─── Opening ───────────────────────────────────────────────────────────────────
{
  const s = pptx.addSlide();
  base(s);
  s.background = { color: C.white };
  s.addShape(pptx.ShapeType.rect, { x: 0, y: 0, w: 5.2, h: H, line: { color: C.red, transparency: 100 }, fill: { color: C.paleRed } });
  s.addImage({ path: logo, x: 1.0, y: 2.3, w: 3.2, h: 3.2 * pngSize(logo).h / pngSize(logo).w });
  s.addText('MARCOS DE DESARROLLO WEB  ·  TRABAJO FINAL', { x: 5.8, y: 1.3, w: 7, h: 0.3, fontSize: 11, bold: true, color: C.red, charSpacing: 0.8, margin: 0 });
  s.addText('Paway: envíos que se cotizan, se registran y se rastrean', { x: 5.8, y: 1.7, w: 7, h: 1.4, fontFace: 'Aptos Display', fontSize: 32, bold: true, color: C.ink, margin: 0 });
  s.addText([{ text: 'https://' + PROD, options: { hyperlink: { url: 'https://' + PROD }, color: C.red, bold: true } }], { x: 5.8, y: 3.2, w: 6.8, h: 0.4, fontSize: 16, margin: 0 });
  s.addText('GRUPO 5', { x: 5.8, y: 3.95, w: 6, h: 0.28, fontSize: 11, bold: true, color: C.teal, charSpacing: 0.8, margin: 0 });
  ORDER.forEach((k, i) => {
    const p = TEAM[k];
    s.addText([
      { text: p.name, options: { bold: true, color: C.ink } },
      { text: p.github ? '   @' + p.github : '', options: { color: C.muted } },
    ], { x: 5.8, y: 4.35 + i * 0.42, w: 7, h: 0.36, fontSize: 13, margin: 0 });
  });
}

{
  const s = pptx.addSlide();
  base(s, 'Agenda');
  title(s, 'Cinco partes, cinco expositores', 'Cada uno presenta las vistas que trabajó, las herramientas que usó y el código que las sostiene');
  ORDER.forEach((k, i) => {
    const p = TEAM[k];
    const y = 1.85 + i * 0.95;
    s.addShape(pptx.ShapeType.roundRect, { x: 0.62, y, w: 12.1, h: 0.8, rectRadius: 0.06, line: { color: C.line, width: 0.7 }, fill: { color: C.white } });
    s.addShape(pptx.ShapeType.ellipse, { x: 0.82, y: y + 0.17, w: 0.46, h: 0.46, line: { color: C.red, transparency: 100 }, fill: { color: C.red } });
    s.addText(String(i + 1), { x: 0.82, y: y + 0.17, w: 0.46, h: 0.46, fontSize: 14, bold: true, color: C.white, align: 'center', valign: 'mid', margin: 0 });
    s.addText(p.part, { x: 1.5, y: y + 0.08, w: 5.4, h: 0.36, fontSize: 16, bold: true, color: C.ink, margin: 0 });
    s.addText(p.name, { x: 1.5, y: y + 0.42, w: 5.4, h: 0.3, fontSize: 12, color: C.muted, margin: 0 });
    s.addText(p.criteria, { x: 7.0, y: y + 0.2, w: 5.5, h: 0.4, fontSize: 12, bold: true, color: C.teal, align: 'right', margin: 0 });
  });
}

// ─── 1. Evelyn: tools and architecture ────────────────────────────────────────
presenterCover('evelyn', 1, ['Herramientas del stack', 'Estructura en capas', 'Spring Boot en producción']);
{
  const s = pptx.addSlide();
  base(s, 'Herramientas', 'evelyn');
  title(s, '¿Con qué construimos Paway?', 'Todo el stack es el que pide la rúbrica, más las herramientas de soporte');
  const head = { bold: true, color: C.white, fill: { color: C.red }, fontSize: 12 };
  const c = (t, o = {}) => ({ text: t, options: { fontSize: 11.5, color: C.ink, ...o } });
  s.addTable([
    [{ text: 'Capa', options: head }, { text: 'Herramienta', options: head }, { text: 'Para qué la usamos', options: head }],
    [c('Lenguaje y build', { bold: true }), c('Java 21 · Maven (mvnw) · Spring Initializr'), c('Crear el proyecto y gestionar dependencias desde pom.xml')],
    [c('Backend', { bold: true }), c('Spring Boot 4.1 · Spring Web MVC · Bean Validation'), c('Controladores, servicios y validación de formularios')],
    [c('Vistas', { bold: true }), c('Thymeleaf · Bootstrap 5.3 · Bootstrap Icons'), c('HTML renderizado en el servidor, responsivo y con componentes')],
    [c('Datos', { bold: true }), c('Spring Data JPA · Hibernate · Flyway · PostgreSQL 16 · H2'), c('Persistencia, migraciones versionadas y modo local sin Docker')],
    [c('Seguridad', { bold: true }), c('Spring Security 7 · JWT (Nimbus, HS256) · BCrypt'), c('Login, roles ADMIN / CLIENT, API protegida con Bearer')],
    [c('Pruebas', { bold: true }), c('JUnit 5 · Spring Boot Test · Testcontainers'), c('Pruebas de servicios, flujos web y migraciones')],
    [c('Despliegue', { bold: true }), c('Docker · Coolify · GitHub'), c('Imagen multi-etapa, HTTPS y deploy desde el repositorio')],
  ], { x: 0.62, y: 1.8, w: 12.1, colW: [2.2, 4.9, 5.0], rowH: 0.56, border: { type: 'solid', color: C.line, pt: 0.75 }, fill: { color: C.white }, fontFace: 'Aptos' });
}
{
  const s = pptx.addSlide();
  base(s, 'Arquitectura · Spring Boot', 'evelyn');
  title(s, 'Una petición atraviesa capas con una sola responsabilidad', 'Desde que creamos el proyecto con Spring Initializr, la estructura separa cada responsabilidad');
  code(s, 'src/main/java/pe/edu/utp/Paway/', 'PawayApplication.java   → @SpringBootApplication\ncontroller/   → recibe la petición y elige la vista\nservice/      → reglas de negocio (tarifas, estados)\nrepository/   → acceso a datos con Spring Data JPA\nentity/       → tablas mapeadas con JPA\ndto/          → formularios con Bean Validation\nsecurity/     → Spring Security + JWT\napi/          → endpoints JSON protegidos\nconfig/       → cuenta admin inicial', 0.62, 1.8, 6.4, 3.4);
  bullets(s, [
    'Navegador → Controller → Service → Repository → PostgreSQL',
    'El controlador no toca la base: delega en el servicio',
    'Configuración por variables de entorno (12-factor): BD, secreto JWT, cookies',
  ], 0.62, 5.45, 6.4, 0.5, 12);
  shot(s, '14-health', { x: 7.4, y: 1.85, w: 5.3, h: 1.7 }, 'Spring Boot Actuator en producción');
  bullets(s, [
    'Coolify consulta /actuator/health para saber si la app está viva',
    'Si PostgreSQL cae, el estado deja de ser UP',
    'Dockerfile multi-etapa: compila con JDK y corre con JRE',
  ], 7.4, 4.0, 5.3, 0.62, 12);
}

// ─── 2. Anderson: responsive home and database ───────────────────────────────
presenterCover('anderson', 2, ['Inicio y carrusel', 'Diseño responsivo', 'JPA, Flyway y PostgreSQL']);
{
  const s = pptx.addSlide();
  base(s, 'Vistas · Maquetación responsiva', 'anderson');
  title(s, 'La página de inicio, de escritorio a celular', 'Grid de Bootstrap (col-md / col-lg), media queries propias y navbar colapsable');
  shot(s, '01-home-desktop', { x: 0.62, y: 1.8, w: 7.6, h: 5.1 }, 'Escritorio · 1440 px');
  shot(s, '02-home-mobile', { x: 8.5, y: 1.8, w: 2.1, h: 5.1 }, 'Móvil · 390 px');
  shot(s, '03-navbar-mobile', { x: 10.75, y: 1.8, w: 2.1, h: 5.1 }, 'Navbar colapsada');
}
{
  const s = pptx.addSlide();
  base(s, 'Vistas · Bootstrap', 'anderson');
  title(s, 'Carrusel de servicios', 'Componente carousel de Bootstrap con indicadores, controles y pausa al pasar el mouse');
  shot(s, '01b-carousel', { x: 0.62, y: 1.8, w: 7.4, h: 5.0 }, 'Inicio · segunda diapositiva del carrusel');
  code(s, 'templates/home.html', '<div id="homeCarousel"\n     class="carousel slide paway-carousel"\n     data-bs-ride="carousel"\n     data-bs-pause="hover">\n  <div class="carousel-indicators">…</div>\n  <div class="carousel-inner">\n    <div class="carousel-item active"\n         data-bs-interval="6000">…</div>\n  </div>\n</div>', 8.3, 1.85, 4.4, 3.3);
  bullets(s, ['Respeta «reducir movimiento» del sistema', 'Cada diapositiva lleva a cotizar o rastrear'], 8.3, 5.4, 4.4, 0.55, 12);
}
{
  const s = pptx.addSlide();
  base(s, 'Código · JPA y base de datos', 'anderson');
  title(s, 'Del esquema SQL a la entidad JPA', 'Flyway crea las tablas; Hibernate solo valida que la entidad coincida (ddl-auto=validate)');
  code(s, 'db/migration/V1__create_schema.sql', 'create table shipment (\n  id           bigint not null default nextval(\'shipment_id_seq\'),\n  guide        varchar(20)   not null,\n  customer_id  bigint        not null,\n  origin_agency_id bigint    not null,\n  recipient    varchar(100)  not null,\n  province     varchar(20)   not null,\n  weight_kg    numeric(6, 2) not null,\n  …\n);', 0.62, 1.8, 6.0, 2.9);
  code(s, 'entity/ShipmentEntity.java', '@Entity\n@Table(name = "shipment")\npublic class ShipmentEntity {\n  @Id …\n  @ManyToOne(fetch = FetchType.LAZY, optional = false)\n  @JoinColumn(name = "customer_id", nullable = false)\n  private CustomerEntity customer;\n\n  @OneToMany(mappedBy = "shipment",\n             cascade = CascadeType.ALL, orphanRemoval = true)\n  private List<ShipmentEventEntity> events;\n}', 6.82, 1.8, 5.9, 2.9);
  code(s, 'repository/ShipmentRepository.java', 'public interface ShipmentRepository\n    extends JpaRepository<ShipmentEntity, Long>, JpaSpecificationExecutor<ShipmentEntity> {\n  Optional<ShipmentEntity> findByGuide(String guide);\n}', 0.62, 4.9, 6.0, 1.5);
  bullets(s, [
    '6 entidades: Account, Customer, Agency, Shipment, ShipmentEvent, Complaint',
    'Migraciones V1 (esquema), V2 (datos), V3 (cuentas)',
    'Perfil local con H2 en memoria: se prueba sin Docker',
  ], 6.82, 4.95, 5.9, 0.5, 12);
}

// ─── 3. Yeira: quote and tracking ─────────────────────────────────────────────
presenterCover('yeira', 3, ['Cotizador con popovers', 'Validación de formularios', 'Rastreo de envíos']);
{
  const s = pptx.addSlide();
  base(s, 'Vistas · Cotizador', 'yeira');
  title(s, 'Cotizar un envío antes de registrarlo', 'Formulario con popovers de ayuda y validación en el navegador antes de enviar');
  shot(s, '05-popover', { x: 0.62, y: 1.8, w: 5.95, h: 4.6 }, 'popover · recargo por categoría');
  shot(s, '06-validation-client', { x: 6.77, y: 1.8, w: 5.95, h: 4.6 }, 'needs-validation · is-invalid / is-valid');
}
{
  const s = pptx.addSlide();
  base(s, 'Código · Cotizador', 'yeira');
  title(s, 'La tarifa se calcula en el servicio, no en la vista', 'QuoteService aplica las reglas; el controlador solo valida y muestra el resultado');
  code(s, 'service/QuoteService.java', 'new Destination("lima", "Lima", new BigDecimal("10.00"), …),\nnew Category("tecnologia", "Tecnología", new BigDecimal("5.00")),\n…\npublic Quote calculate(QuoteForm form) {\n  BigDecimal weight = form.getWeight();\n  // 2 kg incluidos; cada kg adicional cuesta S/ 3.00\n  BigDecimal overweight = weight.subtract(new BigDecimal("2"))\n      .max(BigDecimal.ZERO).multiply(new BigDecimal("3.00"));\n  BigDecimal unit = destination.base()\n      .add(overweight).add(category.surcharge());\n  …\n}', 0.62, 1.8, 6.9, 3.6);
  code(s, 'templates/fragments/components.html', '<button type="button" class="info-trigger"\n   data-bs-toggle="popover" data-bs-trigger="focus"\n   data-bs-title="Recargo por categoría"\n   data-bs-content="Cada categoría suma …">\n…\n<div class="invalid-feedback">\n  Selecciona una categoría.</div>\n<div class="text-danger small"\n     th:errors="*{category}"></div>', 7.8, 1.8, 4.9, 3.6);
  bullets(s, [
    'Doble validación: el navegador (Bootstrap) y el servidor (Bean Validation en QuoteForm)',
    'BigDecimal para dinero: sin errores de redondeo de double',
    'La cotización queda en sesión para pasar directo a «Solicitar envío»',
  ], 0.62, 5.65, 12, 0.45, 12);
}
{
  const s = pptx.addSlide();
  base(s, 'Vistas y código · Rastreo', 'yeira');
  title(s, 'Rastrear un envío con su número de guía', 'Página pública: muestra el estado actual y todo el historial');
  shot(s, '20-tracking', { x: 0.62, y: 1.8, w: 7.2, h: 4.9 }, 'GET /rastrear?guide=PW-2026-0008 en producción');
  code(s, 'controller/PublicController.java', '@GetMapping("/rastrear")\npublic String tracking(\n    @RequestParam(defaultValue = "") String guide,\n    Model model) {\n  …\n  shipments.track(normalized).ifPresentOrElse(\n      s -> model.addAttribute("shipment", s),\n      () -> model.addAttribute("trackingError", …));\n  return "tracking";\n}', 8.1, 1.85, 4.6, 3.0);
  code(s, 'templates/tracking.html', '<div th:if="${shipment != null}">\n  <h2 th:text="${shipment.guide}"></h2>\n  <dd th:text="${shipment.origin}"></dd>\n</div>', 8.1, 5.05, 4.6, 1.5);
}

// ─── 4. Brayan: client account ────────────────────────────────────────────────
presenterCover('brayan', 4, ['Registro y «Mis envíos»', 'Validación en el servidor', 'Ayuda y páginas legales']);
{
  const s = pptx.addSlide();
  base(s, 'Vistas · Cuenta del cliente', 'brayan');
  title(s, 'Del registro al panel del cliente', 'Al crear la cuenta, el cliente entra directo a «Mis envíos» con su sesión iniciada');
  shot(s, '21-register', { x: 0.62, y: 1.8, w: 5.95, h: 4.6 }, 'Registro · producción');
  shot(s, '24-client-panel-local', { x: 6.77, y: 1.8, w: 5.95, h: 4.6 }, '«Mis envíos» de un cliente nuevo · perfil local (H2)');
}
{
  const s = pptx.addSlide();
  base(s, 'Código · Thymeleaf y validación', 'brayan');
  title(s, 'Si el navegador no valida, el servidor sí', 'Bean Validation + BindingResult devuelven los errores al mismo formulario');
  shot(s, '07-validation-server', { x: 0.62, y: 1.8, w: 5.6, h: 4.9 }, 'Errores devueltos por el servidor (th:errors)');
  code(s, 'controller/PublicController.java', '@PostMapping("/registro")\npublic String createAccount(\n    @Valid @ModelAttribute("registerForm") RegisterForm form,\n    BindingResult errors, …) {\n  if (!form.getPassword().equals(form.getPasswordConfirmation()))\n    errors.rejectValue("passwordConfirmation", …,\n        "Las contraseñas no coinciden.");\n  if (!errors.hasErrors()) { … }  // crea la cuenta e inicia sesión\n  return "register";               // vuelve con los errores\n}', 6.5, 1.8, 6.2, 2.9);
  code(s, 'templates/register.html', '<form method="post" th:action="@{/registro}"\n      th:object="${registerForm}" class="needs-validation" novalidate>\n  <input th:field="*{document}" th:errorclass="is-invalid">\n  <div th:errors="*{document}"></div>\n</form>', 6.5, 4.9, 6.2, 1.75);
}
{
  const s = pptx.addSlide();
  base(s, 'Vistas · Ayuda y legales', 'brayan');
  title(s, 'Preguntas frecuentes y obligaciones legales', 'Acordeón de Bootstrap, términos y Libro de Reclamaciones');
  shot(s, '04-accordion', { x: 0.62, y: 1.8, w: 4.0, h: 3.5 }, 'Acordeón · /ayuda');
  shot(s, '22-terms', { x: 4.67, y: 1.8, w: 4.0, h: 3.5 }, 'Términos y condiciones');
  shot(s, '23-complaints', { x: 8.72, y: 1.8, w: 4.0, h: 3.5 }, 'Libro de Reclamaciones');
  code(s, 'templates/fragments/layout.html', '<html th:fragment="page(title, active, content)">  ← un solo layout\n<!-- cada vista solo aporta su contenido: navbar, footer y toast se reutilizan -->', 0.62, 5.6, 12.1, 0.95);
}

// ─── 5. Joao: admin, security and deployment ─────────────────────────────────
presenterCover('joao', 5, ['Panel de administración', 'Spring Security + JWT', 'Despliegue en Coolify']);
{
  const s = pptx.addSlide();
  base(s, 'Vistas · Administración', 'joao');
  title(s, 'Gestión de envíos para el administrador', 'Tabla con filtros, tooltips en las acciones y confirmación modal antes de anular');
  shot(s, '10-table-tooltip', { x: 0.62, y: 1.8, w: 5.95, h: 4.6 }, 'table + tooltip');
  shot(s, '11-confirm-modal', { x: 6.77, y: 1.8, w: 5.95, h: 4.6 }, 'modal de confirmación · «Anular envío»');
}
{
  const s = pptx.addSlide();
  base(s, 'Código · Spring Security', 'joao');
  title(s, 'Autorización por roles con SecurityFilterChain', 'Dos cadenas: la web con cookie y CSRF, la API solo con Bearer');
  code(s, 'security/SecurityConfig.java', '@Bean @Order(1)  // API REST\nSecurityFilterChain apiChain(HttpSecurity http, …) {\n  http.securityMatcher("/api/**")\n      .csrf(AbstractHttpConfigurer::disable)\n      .sessionManagement(s -> s.sessionCreationPolicy(STATELESS))\n      .authorizeHttpRequests(auth -> auth\n          .requestMatchers("/api/auth/login", "/api/v1/destinos/**").permitAll()\n          .requestMatchers("/api/admin/**").hasRole("ADMIN")\n          .anyRequest().authenticated())\n      .addFilterBefore(new JwtAuthenticationFilter(…), …);\n}\n\n@Bean @Order(2)  // Web (Thymeleaf)\nSecurityFilterChain webChain(HttpSecurity http, …) {\n  http.csrf(Customizer.withDefaults())\n      .authorizeHttpRequests(auth -> auth\n          .requestMatchers("/admin", "/admin/**").hasRole("ADMIN")\n          .requestMatchers("/cliente", "/cliente/**").hasRole("CLIENT")\n          .anyRequest().permitAll());\n}', 0.62, 1.8, 7.2, 4.9);
  const head = { bold: true, color: C.white, fill: { color: C.red }, fontSize: 11 };
  const c = t => ({ text: t, options: { fontSize: 11, color: C.ink } });
  s.addTable([
    [{ text: 'Prueba en producción', options: head }, { text: 'Resultado', options: head }],
    [c('Anónimo → /admin'), c('302 → /login')],
    [c('ADMIN → /cliente'), c('302 → /login')],
    [c('ADMIN → /admin'), c('200 · panel')],
    [c('POST sin token CSRF'), c('403 Forbidden')],
  ], { x: 8.1, y: 1.85, w: 4.6, colW: [2.4, 2.2], rowH: 0.4, border: { type: 'solid', color: C.line, pt: 0.75 }, fill: { color: C.white } });
  code(s, null, 'Set-Cookie: paway_token=<JWT>;\n  HttpOnly; Secure; SameSite=Lax', 8.1, 4.05, 4.6, 0.75);
  bullets(s, ['Contraseñas con BCrypt', 'HttpOnly: JavaScript no lee el token', 'Sin PAWAY_JWT_SECRET, no arranca'], 8.1, 5.05, 4.6, 0.5, 12);
}
{
  const s = pptx.addSlide();
  base(s, 'Código · JWT', 'joao');
  title(s, 'API REST protegida con JWT', 'Token firmado con HS256, emitido en /api/auth/login y enviado como Bearer');
  shot(s, '15-api-jwt', { x: 0.62, y: 1.8, w: 7.4, h: 4.6 }, 'Respuestas reales de https://' + PROD);
  bullets(s, [
    'Sin token → 401 con WWW-Authenticate: Bearer',
    'Login correcto → token con rol y expiración (1 hora)',
    'Con Bearer → 200 con los datos de la cuenta',
    'Token alterado → 401: la firma no coincide',
    'Claims: iss, sub (id de cuenta), iat, exp, role',
    'El rol se vuelve a validar en la BD en cada petición',
  ], 8.3, 1.9, 4.4, 0.72, 12);
}
{
  const s = pptx.addSlide();
  base(s, 'Despliegue · Demo en vivo', 'joao');
  title(s, 'De GitHub a producción', 'Coolify construye la imagen Docker y la publica con HTTPS en ' + PROD);
  const steps = ['git push a main', 'Coolify construye el Dockerfile', 'Flyway migra PostgreSQL', 'Health check UP', 'HTTPS en ' + PROD];
  steps.forEach((t, i) => {
    const x = 0.62 + i * 2.48;
    s.addShape(pptx.ShapeType.roundRect, { x, y: 1.9, w: 2.25, h: 0.9, rectRadius: 0.08, line: { color: C.line, width: 0.7 }, fill: { color: i === steps.length - 1 ? C.paleTeal : C.white } });
    s.addText(t, { x, y: 1.9, w: 2.25, h: 0.9, fontSize: 12, bold: true, color: C.ink, align: 'center', valign: 'mid', margin: 0.08, fit: 'shrink' });
    if (i < steps.length - 1) s.addText('→', { x: x + 2.25, y: 1.9, w: 0.23, h: 0.9, fontSize: 18, bold: true, color: C.red, align: 'center', valign: 'mid', margin: 0 });
  });
  s.addText('Recorrido de la demo en vivo', { x: 0.62, y: 3.2, w: 12, h: 0.4, fontSize: 16, bold: true, color: C.ink, margin: 0 });
  bullets(s, [
    'Entrar a /admin sin sesión → Spring Security redirige a /login',
    'Iniciar sesión como administrador → panel, tabla y modal «Anular»',
    'Cambiar el estado de un envío → aparece en el rastreo público',
    'Terminal: curl a /api/me sin token (401) y con Bearer (200)',
  ], 0.62, 3.75, 12, 0.6, 14);
}

// ─── Closing ──────────────────────────────────────────────────────────────────
{
  const s = pptx.addSlide();
  base(s, 'Cierre');
  title(s, 'Los 6 criterios técnicos de la rúbrica, cubiertos', 'Y quién los presentó');
  const head = { bold: true, color: C.white, fill: { color: C.red }, fontSize: 12, valign: 'mid' };
  const cell = (t, o = {}) => ({ text: t, options: { fontSize: 12, color: C.ink, valign: 'mid', ...o } });
  const ok = cell('✔  Cumple', { color: C.green, bold: true, align: 'center' });
  s.addTable([
    [{ text: '#', options: { ...head, align: 'center' } }, { text: 'Criterio', options: head }, { text: 'Estado', options: { ...head, align: 'center' } }, { text: 'Evidencia', options: head }, { text: 'Expuso', options: head }],
    [cell('1', { align: 'center' }), cell('Maquetación responsiva'), ok, cell('Grid de Bootstrap, @media, navbar colapsable'), cell('Anderson')],
    [cell('2', { align: 'center' }), cell('Bootstrap'), ok, cell('Formularios, validación, modal, navbar, tablas, acordeón, alertas, carrusel, popovers, tooltips, toast'), cell('Anderson, Yeira, Brayan, Joao')],
    [cell('3', { align: 'center' }), cell('Spring Boot'), ok, cell('Capas MVC, Actuator, Docker en Coolify'), cell('Evelyn')],
    [cell('4', { align: 'center' }), cell('Thymeleaf'), ok, cell('Fragments, th:field, th:errors, th:action'), cell('Yeira, Brayan')],
    [cell('5', { align: 'center' }), cell('JPA + base de datos'), ok, cell('6 entidades, Spring Data, Flyway, PostgreSQL 16'), cell('Anderson')],
    [cell('6', { align: 'center' }), cell('Spring Security + JWT'), ok, cell('SecurityFilterChain, roles, BCrypt, JWT en cookie y Bearer'), cell('Joao')],
  ], { x: 0.62, y: 1.8, w: 12.1, colW: [0.5, 2.5, 1.4, 5.3, 2.4], rowH: 0.62, border: { type: 'solid', color: C.line, pt: 0.75 }, fill: { color: C.white }, fontFace: 'Aptos' });
  s.addText('¿Preguntas?', { x: 0.62, y: 6.35, w: 12, h: 0.5, fontFace: 'Aptos Display', fontSize: 24, bold: true, color: C.red, margin: 0 });
}

pptx.writeFile({ fileName: output }).then(f => console.log('Generated ' + f + ' · ' + page + ' slides'));
