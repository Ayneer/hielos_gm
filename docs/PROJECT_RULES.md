# Reglas del proyecto — Hielos G&M

**Estado:** convenciones acordadas. La topología, la API y los datos están decididos en [ADR-001](adr/ADR-001-arquitectura-base.md), la verificación automática en [ADR-002](adr/ADR-002-verificacion-automatica.md) el almacenamiento de contraseñas en [ADR-003](adr/ADR-003-almacenamiento-contrasenas.md) y la autenticación y la sesión en [ADR-009](adr/ADR-009-autenticacion-y-sesion.md) y el sobre de las respuestas en [ADR-010](adr/ADR-010-sobre-de-respuesta.md); el despliegue se decidirá mediante ADR.

## Estructura del repositorio

Se usará un solo repositorio con una carpeta raíz de proyecto. Para el MVP no se separarán frontend y backend en repositorios distintos.

```text
hielos-gm/
├── .github/
│   └── workflows/verify.yml
├── docs/
│   ├── SPEC.md
│   ├── MODELO-DOMINIO.md
│   ├── MODELO-LOGICO.md
│   ├── GLOSARIO-TECNICO.md
│   ├── GUIA-SENIOR.md
│   ├── requisitos/
│   ├── openapi/
│   │   └── hielos-gm.yaml
│   ├── planes/
│   └── adr/
├── frontend/
│   ├── README.md
│   └── aplicación Angular 22 (raíz de src/ en ADR-001, sección 2)
├── backend/
│   ├── README.md
│   └── aplicación reactiva Spring Boot (WebFlux)
├── compose.yaml
├── README.md
├── .gitattributes
└── .gitignore
```

`.gitattributes` guarda y saca del repositorio los archivos de texto con fin de línea LF, que es lo que esperan Prettier y la verificación en Linux, aunque el equipo tenga `core.autocrlf=true`. Los scripts de Windows (`*.bat`, `*.cmd`) se mantienen con CRLF.

Los documentos, diagramas, OpenAPI y decisiones de arquitectura viven en `docs/`. El código fuente vive solo en `frontend/` o `backend/`. La configuración compartida del proyecto puede estar en la raíz, como la verificación automática en `.github/workflows/` ([ADR-002](adr/ADR-002-verificacion-automatica.md)).

El `README.md` de la raíz es el índice general del repositorio. Cada proyecto tiene su propio README, [backend/README.md](../backend/README.md) y [frontend/README.md](../frontend/README.md), con los requisitos del equipo y los comandos explícitos para ejecutar, probar, probar con cobertura y construir.

## Idioma y nomenclatura

- La documentación del proyecto se redacta en español.
- Todo término técnico que aparezca en la documentación se define en el [glosario técnico](GLOSARIO-TECNICO.md).
- Todo identificador técnico que forme parte del código o de sus contratos se escribe en inglés: paquetes, clases, interfaces, métodos, variables, campos de base de datos, rutas API, esquemas OpenAPI y comentarios de código.
- Los estados y enums persistidos o intercambiados por la API usan valores en inglés. Para entregas se distinguen `PENDING`, `PARTIALLY_DELIVERED`, `COMPLETED`, `COMPLETED_PARTIALLY`, `CANCELLED` y `ANNULLED`; la interfaz muestra etiquetas distintas en español según su significado.
- Un campo que guarda un colaborador conserva el sufijo de su tipo (`UserRepository usersRepository`, `PasswordTokenService tokensService`), y los métodos se nombran por lo que hacen y sobre qué (`hashReceivedToken`, `markUsedIfStillValid`), para entenderlos sin abrir su código ([ADR-004, sección 4](adr/ADR-004-estructura-scaffold-backend.md#4-nombres)).
- Las etiquetas, mensajes y documentos visibles para los usuarios de Hielos G&M se presentan en español.
- En los documentos de diseño, el texto explicativo se escribe en español y los identificadores técnicos se muestran en inglés.

## Guía senior

La [guía senior](GUIA-SENIOR.md) explica cada parte importante del proyecto con criterio de senior: qué es, para qué se usa, cómo funciona aquí, por qué se eligió frente a sus alternativas y una frase lista para explicarla. Complementa el [glosario técnico](GLOSARIO-TECNICO.md), que tiene las definiciones cortas.

- Todo cambio que agregue una parte importante (una tecnología, una capa o carpeta de la arquitectura, un patrón, una herramienta de calidad o una decisión de ADR) agrega o actualiza su tema en la guía en el mismo cambio.
- Cuando una parte pasa de decidida a implementada, se actualiza su **estado** en la guía con las clases, archivos y pruebas reales.
- Cada tema usa solo las partes que apliquen, con el formato descrito al final de la guía, y enlaza al glosario en lugar de repetir definiciones.

## Stack acordado

- Frontend: Angular 22.
- Backend: Java 25 con Spring Boot 4.2.x, WebFlux, procesamiento reactivo y Gradle.
- Pruebas obligatorias en frontend y backend, con al menos 80 % de cobertura de líneas y ramas en todo el código; el 100 % es la meta.
- Verificación automática con GitHub Actions en cada pull request y en cada push a `main`; un cambio en rojo no se integra ([ADR-002](adr/ADR-002-verificacion-automatica.md)).
- Un repositorio con carpetas separadas para frontend, backend y documentación.
- Arquitectura: monolito modular, con un módulo por dominio y límites verificados por prueba ([ADR-001](adr/ADR-001-arquitectura-base.md)).
- Clean Architecture: en el backend, la estructura del scaffold de Bancolombia, un proyecto Gradle multimódulo con `domain` (`model` con sus `gateways`, y `usecase`), `infrastructure` (`driven-adapters` y `entry-points` con `RouterRest`, `Handler` y, si hace falta, un `WebFilter` en la raíz de cada módulo y sus DTO en `request` y `response`) y `applications` (`app-service`), donde cada módulo de negocio es un subpaquete de cada capa ([ADR-004](adr/ADR-004-estructura-scaffold-backend.md)) y el modelo de cada módulo se divide en `entity`, `value`, `enums`, `exception`, `gateways/repository` y `gateways/service`, solo con `record`, `enum`, `interface`, excepciones y los ayudantes `*Utils` de `value/utils` ([ADR-007](adr/ADR-007-modelo-por-tipo-de-pieza.md)), y cada caso de uso en su propia carpeta (`usecase/<module>/<useCase>/`, [ADR-004](adr/ADR-004-estructura-scaffold-backend.md)); en el frontend, cada módulo con una carpeta por página (`features/<module>/pages/<page>/`) que tiene dentro todas sus capas (`model`, `interfaces` con `requests` y `responses`, `services`, `use-cases` con una carpeta por caso de uso, `presenters`, `components` y `arguments`), y un `shared` del módulo para lo que usan varias páginas ([ADR-001](adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture), precisión del 2026-12-17), con los componentes ordenados por atomic design: átomos y moléculas en `shared`, organismos en la página o el módulo que los conoce y los layouts como plantillas ([ADR-008](adr/ADR-008-atomic-design-frontend.md)). Cada página, presentador, componente y layout vive en su propia carpeta, con su plantilla en un `.html` aparte; el presentador sigue el patrón de vista pasiva: la página implementa su interfaz de vista y lo crea con `new …Presenter(this)` (ADR-001, precisión del 2026-12-16). En las plantillas, un evento solo llama a un método del componente; la lógica va en el `.ts` (precisión del 2026-12-17).
- Base de datos: PostgreSQL con Spring Data R2DBC y migraciones Flyway, también en desarrollo local mediante Docker Compose ([ADR-001](adr/ADR-001-arquitectura-base.md)).
- Respuestas de la API: las exitosas con cuerpo van en el sobre `{ data }` (objeto o arreglo según la ruta, con `meta` si hay paginación) y los errores en Problem Details ([ADR-010](adr/ADR-010-sobre-de-respuesta.md), [ADR-005](adr/ADR-005-errores-api-y-shared-por-capa.md)).
- Sesión: token opaco de 256 bits en la cookie `HGM_SESSION` (`HttpOnly`, `Secure`, `SameSite=Strict`), del que la base guarda solo el SHA-256, con 24 horas de vigencia sin renovación; sin JWT. `SessionWebFilter` exige una sesión vigente en toda ruta de la API salvo las de ingreso, cierre y contraseña, y responde 401 `SESSION_INVALID` si falta; también deja en la solicitud al solicitante (`RequesterValue`, con los roles de la sesión sin interpretar), con el que cada caso de uso de cualquier módulo exige el rol que necesita y responde 403 `ACCESS_DENIED` (sección 7 de ADR-009, `FR-ORG-003`). El frontend guarda la sesión solo en memoria, la lee con `GET /auth/session` al recargar y protege sus rutas con los guards de `core` ([ADR-009](adr/ADR-009-autenticacion-y-sesion.md)); con los roles de esa sesión oculta las opciones del menú que el usuario no puede usar y `administratorRequiredGuard` cierra las rutas del Administrador, sin reemplazar el 403 del backend (ADR-001, precisión del 2026-12-18, `FR-ORG-003`).
- Datos por sede: toda tabla con datos de una sede lleva `organization_id` y `site_id`, y toda consulta filtra por las dos. La sede activa viaja en el encabezado `X-Site-Id` de cada solicitud, no en la sesión; el caso de uso la comprueba con `FindSiteUseCase` de `organization` antes de leer o escribir (400 `ACTIVE_SITE_REQUIRED` sin ella; 404 con una sede ajena), y el ingreso y la sesión traen en `sites` las sedes que ve el usuario ([ADR-011](adr/ADR-011-sede-activa.md), `FR-ORG-002`). En el frontend, el servicio HTTP de una sede marca cada solicitud con `withActiveSite()` y la página sigue la sede activa por su contrato de servicio; la sede elegida se guarda por pestaña en `sessionStorage`, solo con `BrowserStorageService`.
- Ambientes: perfiles de Spring `dev` (equipo, con valores por defecto), `qa` y `pdn` (solo variables de entorno) ([ADR-006](adr/ADR-006-administrador-inicial-y-enlaces.md)).
- Correo: el envío real solo ocurre en `pdn`; en `dev`, en `qa` (mientras no haya servicio de correo) y en las pruebas los correos se escriben en el log ([ADR-001](adr/ADR-001-arquitectura-base.md), [ADR-006](adr/ADR-006-administrador-inicial-y-enlaces.md)).
- Los servicios de AWS, el alojamiento y el proveedor de correo no están fijados; requieren ADR antes de la primera puesta en producción.
- No se crearán microservicios solo para cumplir una lista tecnológica. Se mantendrán límites claros entre módulos para permitir una separación futura cuando el despliegue independiente, la escala o la propiedad del dominio lo justifiquen.

## Flujo SDD

1. Mantener las reglas del negocio en `SPEC.md`.
2. Mantener conceptos y transiciones del dominio en `MODELO-DOMINIO.md`.
3. Mantener entidades, relaciones e invariantes transaccionales en `MODELO-LOGICO.md`.
4. Derivar requisitos funcionales y no funcionales identificados en `requisitos/` después de validar los modelos.
5. Definir contratos HTTP de solicitud, respuesta y error en OpenAPI.
6. Registrar las decisiones y sus alternativas en ADR antes de implementar.
