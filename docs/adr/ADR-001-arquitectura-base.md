# ADR-001 · Arquitectura base: monolito modular, Clean Architecture y PostgreSQL

**Estado:** aceptado; la parte backend de la sección 2 y la regla de `port.in` de la sección 1 fueron reemplazadas por [ADR-004](ADR-004-estructura-scaffold-backend.md) el 2026-12-14  
**Fecha:** 2026-12-07  
**Cambios:** 2026-12-07, se agrega la sección 2 (Clean Architecture dentro de cada módulo), con sus sufijos de nombres y la estructura completa del frontend. 2026-12-07, se precisan las dependencias del frontend que la tabla de la sección 2 no cubría y se registra la herramienta que las verifica (plan de [NFR-MNT-002, frontend](../planes/NFR-MNT-002-frontend.md)). 2026-12-07, la cobertura mínima pasa de 100 % de la lógica de negocio a 80 % de todo el código, con el 100 % como meta (plan de [NFR-TST-001, backend](../planes/NFR-TST-001-backend.md)). 2026-12-07, la sección 3 enlaza el contrato OpenAPI `docs/openapi/hielos-gm.yaml`, creado con su esquema `Money` (plan de [NFR-DATA-001, backend](../planes/NFR-DATA-001-backend.md)). 2026-12-07, la sección 2 fija la raíz de `frontend/src/`: solo `main.ts`, `main.spec.ts` e `index.html`, con las carpetas `app/`, `styles/` y `checks/<topic>/` ([plan de la reorganización](../planes/REFACTOR-frontend-src-layout.md)). 2026-12-07, la sección 2 precisa dónde vive el reloj inyectable y cuándo se crea un `ClockPort`, y la sección 3 enlaza los esquemas `BusinessDate` e `Instant` (plan de [NFR-DATA-005, backend](../planes/NFR-DATA-005-backend.md)). 2026-12-09, la sección 2 precisa que `@Transactional` va en la clase del caso de uso y que el código no se suscribe por su cuenta, la sección 4 registra cómo se prueba la consistencia y la sección 5 fija el formato de `DB_URL`; la infraestructura de datos llega con `NFR-DATA-002` y no con `FR-ACC-009` (plan de [NFR-DATA-002, backend](../planes/NFR-DATA-002-backend.md)). 2026-12-09, en la sección 2 los puertos de entrada del backend pasan a llevar el sufijo `InPort` y un único método `execute`; los de salida conservan `Port` ([plan del cambio](../planes/REFACTOR-backend-input-ports.md)). 2026-12-09, la sección 1 agrega el módulo transversal `idempotency` y las secciones 3 y 4 precisan cómo funcionan las claves de idempotencia (plan de [NFR-DATA-003, backend](../planes/NFR-DATA-003-backend.md)). 2026-12-09, la sección 3 precisa cómo el frontend genera y envía la clave de idempotencia (plan de [NFR-DATA-003, frontend](../planes/NFR-DATA-003-frontend.md)). 2026-12-14, la parte backend de la sección 2 y la regla de `port.in` de la sección 1 quedan reemplazadas por [ADR-004](ADR-004-estructura-scaffold-backend.md) (estructura del scaffold de Bancolombia). 2026-12-14, la sección 2 agrega el tema `checks/security` y precisa en el frontend el uso del almacenamiento del navegador y de la consola (plan de [NFR-SEC-001, frontend](../planes/NFR-SEC-001-frontend.md)). 2026-12-14, la sección 4 precisa cómo funciona la auditoría de solo inserción (plan de [NFR-SEC-004, backend](../planes/NFR-SEC-004-backend.md)). 2026-12-14, la sección 2 agrega `core/connection`, el layout adaptable y la excepción que deja a `pages` usar el estado de conexión (plan de [NFR-UX-003, frontend](../planes/NFR-UX-003-frontend.md)). 2026-12-15, las secciones 5 y 6 pasan a los perfiles `dev`, `qa` y `pdn` (`dev` reemplaza a `local`) y precisan el correo por modo y la provisión del administrador inicial ([ADR-006](ADR-006-administrador-inicial-y-enlaces.md), plan de [FR-ACC-009, backend](../planes/FR-ACC-009-backend.md)). 2026-12-15, el gateway de correo se llama `MailSenderService` ([ADR-007](ADR-007-modelo-por-tipo-de-pieza.md)). 2026-12-15, la sección 2 agrega `AuthLayout` para las pantallas sin sesión y `core/http` con la URL base de la API, y los componentes del frontend se ordenan por niveles de atomic design ([ADR-008](ADR-008-atomic-design-frontend.md), plan de [FR-ACC-002, frontend](../planes/FR-ACC-002-frontend.md)). 2026-12-16, la sección 2 cambia el presentador a vista pasiva (interfaz `*.view.ts` que implementa la página), agrega `core/config` con los archivos de entorno `dev`, `qa` y `pdn`, y pide una carpeta propia por presentador, página, componente y layout, con su plantilla en un `.html` aparte (revisión del responsable, plan de [FR-ACC-002, frontend](../planes/FR-ACC-002-frontend.md)). 2026-12-17, la autenticación y la sesión quedan decididas en [ADR-009](ADR-009-autenticacion-y-sesion.md): token opaco en una cookie `HttpOnly`, que el frontend no guarda (plan de [FR-ACC-001, backend](../planes/FR-ACC-001-backend.md)). 2026-12-17, la sección 3 precisa que toda respuesta exitosa con cuerpo va dentro de un sobre con `data` ([ADR-010](ADR-010-sobre-de-respuesta.md)). 2026-12-17, la sección 2 precisa que el inicio de sesión vive en `/auth/login`, dentro de `AuthLayout`, y que los dos servicios HTTP de `access` son los únicos que llaman a `reveal()` (plan de [FR-ACC-001, frontend](../planes/FR-ACC-001-frontend.md)). 2026-12-17, la sección 2 organiza cada módulo del frontend por páginas: cada página es la carpeta raíz de su caso de uso, con todas sus capas, y lo que usan dos o más páginas va en el `shared` del módulo; cada caso de uso tiene su carpeta, los DTO se separan en `requests` y `responses`, y las plantillas solo llaman a un método en sus eventos; la interfaz de vista de cada presentador pasa a `interfaces` de su página (revisión del responsable, [plan del cambio](../planes/REFACTOR-frontend-page-folders.md)). 2026-12-17, la sección 2 agrega `core/session` y `core/guards`, deja que `<module>.routes.ts` use los guards de `core` y lleva el modelo de la sesión a `shared/model` (plan de [FR-ACC-003, frontend](../planes/FR-ACC-003-frontend.md)).  
**Requisitos relacionados:** [NFR-MNT-001](../requisitos/00-no-funcionales.md#nfr-mnt-001--idioma-técnico-y-de-documentación), [NFR-MNT-002](../requisitos/00-no-funcionales.md#nfr-mnt-002--módulos-con-límites-de-dominio-claros), [NFR-TST-001](../requisitos/00-no-funcionales.md#nfr-tst-001--pruebas-del-backend), [NFR-TST-002](../requisitos/00-no-funcionales.md#nfr-tst-002--pruebas-del-frontend), [NFR-DATA-001](../requisitos/00-no-funcionales.md#nfr-data-001--importes-en-cop-con-decimales), [NFR-DATA-002](../requisitos/00-no-funcionales.md#nfr-data-002--consistencia-transaccional), [NFR-DATA-003](../requisitos/00-no-funcionales.md#nfr-data-003--reintentos-sin-duplicados), [NFR-DATA-005](../requisitos/00-no-funcionales.md#nfr-data-005--fechas-de-negocio-en-americabogota), [NFR-OPS-003](../requisitos/00-no-funcionales.md#nfr-ops-003--concurrencia), [NFR-SEC-001](../requisitos/00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas), [NFR-UX-003](../requisitos/00-no-funcionales.md#nfr-ux-003--diseño-para-celular-y-con-conexión), [FR-ACC-009](../requisitos/01-acceso-sedes.md#fr-acc-009--administrador-inicial), [FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo)

Los términos técnicos de este documento se definen en el [glosario técnico](../GLOSARIO-TECNICO.md).

## Contexto

[PROJECT_RULES](../PROJECT_RULES.md) fija el stack (Angular 22; Java 25, Spring Boot 4.2 con WebFlux y Gradle) y deja abiertos la topología, la base de datos y el despliegue, que deben decidirse en ADR. `NFR-MNT-002` exige registrar partición, datos y despliegue antes de implementarlos, y `NFR-TST-001` espera este ADR para definir las pruebas con base de datos.

Lo que pesa en la decisión, según [SPEC](../SPEC.md) y los requisitos no funcionales:

- Una organización, una sede activa y otra en preparación; de 10 a 30 usuarios a la vez (`NFR-OPS-003`).
- Caja, inventario, saldos, estado y auditoría se confirman juntos o no se registra nada (`NFR-DATA-002`).
- Dinero en COP sin errores de redondeo (`NFR-DATA-001`) y fechas de negocio en `America/Bogota` (`NFR-DATA-005`).
- Reintentos sin duplicados con clave de idempotencia (`NFR-DATA-003`).
- Inventario FIFO por sede, recálculo de costos durante la migración e informes por sede o consolidados: consultas relacionales con agregados.
- Un equipo pequeño que debe operar el sistema sin personal de infraestructura.

## Decisión

### 1. Topología: monolito modular

- Una sola aplicación backend (`backend/`) desplegada como una unidad, y una sola aplicación frontend (`frontend/`) servida como archivos estáticos.
- El backend se divide en módulos de dominio, un paquete por módulo bajo `co.hielosgm`:

| Módulo | Paquete | Fichas de requisitos |
|---|---|---|
| Acceso y usuarios | `access` | [01](../requisitos/01-acceso-sedes.md) |
| Organización y sedes | `organization` | [01](../requisitos/01-acceso-sedes.md) |
| Catálogo | `catalog` | [02](../requisitos/02-catalogo-clientes.md) |
| Clientes | `customer` | [02](../requisitos/02-catalogo-clientes.md) |
| Compras y costos | `purchasing`, `costing` | [03](../requisitos/03-compras-costos.md) |
| Inventario y producción | `inventory`, `production` | [04](../requisitos/04-inventario-produccion.md) |
| Comercial | `sales` | [05](../requisitos/05-comercial.md) |
| Finanzas | `finance` | [06](../requisitos/06-finanzas.md) |
| Migración | `migration` | [07](../requisitos/07-migracion.md) |
| Informes | `reporting` | [08](../requisitos/08-informes.md) |
| Auditoría y utilidades comunes | `audit`, `shared` | transversal |
| Idempotencia (claves de reintento) | `idempotency` | transversal (`NFR-DATA-003`) |

- Reglas entre módulos:
  - Un módulo solo usa la API pública de otro, que son sus puertos de entrada (`port.in`, sección 2); el resto de sus paquetes no se importa desde fuera. *Reemplazada el 2026-12-14 por [ADR-004, sección 2](ADR-004-estructura-scaffold-backend.md#2-paquetes-y-módulos-de-negocio): la API pública son los casos de uso.*
  - Sin dependencias circulares.
  - Cada módulo es dueño de sus tablas; otro módulo no las escribe directamente.
  - Una operación que cruza módulos (por ejemplo, una venta que mueve inventario, caja y auditoría) se coordina en una sola transacción local llamando a las API públicas de los módulos, no mediante eventos asíncronos.
- Una prueba de arquitectura hace cumplir estas reglas y las de la sección 2 (`NFR-MNT-002`). La herramienta concreta (Spring Modulith o ArchUnit) se elige en el plan de ese requisito.
- En el frontend, cada módulo de dominio es una funcionalidad con carga diferida (`loadChildren`/`loadComponent`) bajo `src/app/features/<module>/`, con la misma regla de dependencias.

### 2. Capas dentro de cada módulo: Clean Architecture

El código de cada módulo se organiza con Clean Architecture: las reglas del negocio no dependen de Spring, de la base de datos, de la API ni de Angular, y se prueban sin infraestructura.

#### Backend

> **Reemplazada el 2026-12-14 por [ADR-004](ADR-004-estructura-scaffold-backend.md).** El backend sigue la estructura del scaffold de Bancolombia: proyecto Gradle multimódulo con `domain`, `infrastructure` y `applications`, gateways en lugar de puertos de salida, sin puertos de entrada, y `RouterRest` + `Handler` en lugar de controladores. Las reglas de transacción, reloj y `shared` de esta sección siguen vigentes con los paquetes nuevos. El texto siguiente se conserva como registro.

Cada módulo de la sección 1 (`co.hielosgm.<module>`) tiene los mismos paquetes:

```text
co/hielosgm/sales/
├── model/              entidades, objetos de valor y reglas del negocio
├── port/
│   ├── in/             interfaces de los casos de uso (API pública del módulo)
│   └── out/            interfaces que el caso de uso necesita: repositorios, correo, reloj
├── usecase/            implementación de cada caso de uso
├── adapter/
│   ├── persistence/    implementación de los puertos de salida con R2DBC
│   └── mail/ ...       otros adaptadores de salida, si el módulo los necesita
└── controller/         endpoints WebFlux y sus objetos de solicitud y respuesta (DTO)
```

| Capa | Contiene | Puede depender de | No puede depender de |
|---|---|---|---|
| `model` | Entidades, objetos de valor (`Money`, `Quantity`), reglas e invariantes | Solo Java | Spring, Reactor, R2DBC, ninguna otra capa |
| `port.in` | Una interfaz por caso de uso, con sus comandos y resultados | `model`, Reactor (`Mono`, `Flux`) | `usecase`, `adapter`, `controller` |
| `port.out` | Interfaces hacia lo externo (guardar, consultar, enviar correo, hora actual) | `model`, Reactor | `usecase`, `adapter`, `controller` |
| `usecase` | Implementa un `port.in`; coordina el modelo y los `port.out` y define la transacción | `model`, `port.in`, `port.out`, Reactor, anotación de transacción de Spring | `adapter`, `controller`, R2DBC, WebFlux |
| `adapter` | Implementa un `port.out` con tecnología concreta (R2DBC, correo, reloj) | `model`, `port.out`, Spring, R2DBC | `usecase`, `controller` |
| `controller` | Recibe la solicitud HTTP, la convierte en comando, llama al `port.in` y devuelve la respuesta | `port.in`, `model` solo para leer | `usecase`, `adapter`, `port.out` |

Reglas adicionales:

- Entre módulos solo se llama al `port.in` de otro módulo. Nunca a su `usecase`, `adapter`, `controller` ni a sus `port.out`. Esa es la API pública del módulo mencionada en la sección 1.
- Las tablas de la base (filas R2DBC) son clases del `adapter.persistence`, separadas de las entidades del `model`; el adaptador convierte entre ambas.
- Los DTO de la API viven en `controller` y siguen el contrato OpenAPI; el `model` no conoce JSON.
- `model` y `usecase` se prueban con dobles de los `port.out`, sin base de datos ni servidor. Los `adapter` y `controller` se cubren con pruebas de integración (Testcontainers y `WebTestClient`). La cobertura mínima es 80 % de líneas y ramas de todo el código, con el 100 % como meta (`NFR-TST-001`).
- Una prueba de arquitectura (por ejemplo, con ArchUnit) verifica la tabla anterior en todos los módulos (`NFR-MNT-002`).
- `co.hielosgm.shared` solo contiene tipos del modelo comunes (por ejemplo, `Money`, `BusinessTime` y `EventTime`) y utilidades sin dependencias de infraestructura.
- Reloj (precisión del 2026-12-07, `NFR-DATA-005`): el `java.time.Clock` del sistema y `BusinessTime` se registran en Spring en `co.hielosgm.TimeConfiguration`, junto a la clase principal, porque `shared` no puede usar Spring. Un módulo crea su `ClockPort` en `port.out` solo cuando un caso de uso lo necesite; mientras tanto, `BusinessTime` cumple la función de reloj inyectable.
- Transacción (precisión del 2026-12-09, `NFR-DATA-002`): cada clase `*UseCase` lleva `@Transactional` de Spring en la clase, y `adapter` y `controller` no lo usan nunca. Cuando un caso de uso llama al `port.in` de otro módulo, ese caso de uso se une a la transacción abierta, que viaja en el contexto de Reactor del flujo. Por eso ningún código de `src/main` se suscribe por su cuenta a un `Mono` o `Flux` (`subscribe`) ni lo espera (`block`, `blockOptional`, `blockFirst`, `blockLast`, `toFuture`, `toStream`, `toIterable`): quien se suscribe es WebFlux. Una excepción futura, como una tarea programada, se decide en el plan de su requisito. La regla `TransactionRules` (ArchUnit) lo verifica.

#### Frontend

Raíz de `frontend/src/` (precisión del 2026-12-07):

```text
src/
├── main.ts           punto de entrada
├── main.spec.ts
├── index.html
├── app/              la aplicación (estructura abajo)
├── styles/           estilos globales (styles.scss)
└── checks/<topic>/   pruebas que revisan el proyecto, no la aplicación
    ├── conventions/  nombres, idioma, capas y límites entre módulos
    ├── quality/      cobertura, Playwright y verificación automática
    ├── security/     manejo de contraseñas, almacenamiento del navegador y consola
    ├── setup/        configuración del proyecto
    └── contracts/    código frente al contrato OpenAPI
```

En la raíz de `src/` no hay otros archivos ni carpetas, y en `checks/` solo hay pruebas. Una prueba lo verifica (`src/checks/conventions/source-layout.spec.ts`). Las reglas de dependencias de esta sección solo se aplican a `src/app/`.

Estructura de `frontend/src/app/`:

```text
src/app/
├── core/             lo transversal y único: interceptores (errores, sesión, idempotencia, sede activa), guards (guards/), sesión en memoria y sede activa (session/), acceso al almacenamiento del navegador (storage/), estado de conexión (connection/), URL base de la API (http/), ambiente y título de la pestaña (config/) y configuración global (locale es-CO)
├── layouts/          marcos de pantalla (plantillas de atomic design), cada uno en su carpeta: main/main.layout.ts (menú y sede activa), auth/auth.layout.ts (pantallas sin sesión: contraseña e inicio de sesión)
├── shared/           lo reutilizable sin reglas de negocio de un módulo
│   ├── components/   piezas visuales genéricas por nivel de atomic design: atoms/, molecules/ y organisms/ (ADR-008)
│   ├── arguments/    argumentos de los componentes compartidos
│   ├── helpers/      funciones puras genéricas (formato COP, fechas en America/Bogota)
│   ├── interfaces/   contratos y DTO comunes (ApiErrorDto)
│   ├── model/        tipos comunes del negocio (Money)
│   ├── pipes/
│   └── directives/
└── features/<module>/   un módulo de dominio con carga diferida
    ├── <module>.routes.ts
    ├── config/       provee las implementaciones de los contratos y los valores del módulo
    ├── shared/       lo que usan dos o más páginas del módulo (precisión del 2026-12-17)
    │   ├── model/  interfaces/  mappers/  services/  components/organisms/  arguments/
    └── pages/
        └── <page>/   una pantalla y su caso de uso, con todas sus capas
            ├── <page>.page.ts   componente de ruta, con su .html, .scss y prueba
            ├── model/        tipos y reglas puras del negocio de la página
            ├── interfaces/   contratos de servicio (clases abstractas) y la vista del presentador (*.view.ts) en la raíz
            │   ├── requests/   DTO que van a la API (*-request.dto.ts)
            │   └── responses/  DTO que vuelven de la API (*-response.dto.ts)
            ├── mappers/      conversión entre DTO y modelo
            ├── services/     implementación HTTP de los contratos
            ├── use-cases/    acciones del usuario, cada una en su carpeta (<use-case>/)
            ├── presenters/   llama a los casos de uso y le dice a la página qué mostrar, sin plantilla
            ├── components/   organismos de la página (organisms/), solo con entradas y salidas (ADR-008)
            └── arguments/    objeto que agrupa las entradas de cada componente
```

| Carpeta | Contiene | Puede depender de |
|---|---|---|
| `model` | Tipos y funciones puras del negocio (`Sale`, cálculo de totales mostrados) | `shared/model` |
| `interfaces` | Contratos de servicio como clases abstractas, que sirven de token de inyección (`SalesService`), y tipos de la API (`SaleResponseDto`) | `model` |
| `mappers` | Funciones puras que convierten DTO ↔ modelo | `model`, `interfaces` |
| `services` | Implementan un contrato de `interfaces` con `HttpClient` (`SalesHttpService`) | `interfaces`, `mappers`, `model`, `core` |
| `use-cases` | Una clase por acción (registrar venta, listar pedidos); generan la clave de idempotencia y devuelven `Observable` o `signal` | `interfaces` (contratos), `model` |
| `presenters` | Una clase por pantalla que llama a los casos de uso, decide por el código de error y le dice a su página qué mostrar con los métodos de su interfaz de vista (`*.view.ts`); precisión del 2026-12-16 | `use-cases`, `model`, `arguments` |
| `pages` | Componente de ruta con plantilla; guarda el estado de la pantalla, valida lo que el usuario escribe e implementa la interfaz de vista de su presentador | `presenters`, `components`, `arguments`, `model`, `shared` |
| `components` | Componentes visuales que reciben un objeto `arguments` y emiten eventos; sin casos de uso ni servicios | `arguments`, `model`, `shared` |
| `arguments` | Objetos inmutables con todas las entradas de un componente | `model` |
| `config` | `provide<Module>Feature()`: enlaza cada contrato con su implementación y define valores del módulo (ruta base de la API, tamaño de página) mediante `InjectionToken` | `interfaces`, `services`, `use-cases` |
| `<module>.routes.ts` | Rutas del módulo; registra `provide<Module>Feature()` en `providers` y protege sus páginas con los guards de `core` | `pages`, `config`, `core/guards` |

Reglas adicionales:

- Los casos de uso dependen del contrato en `interfaces`, nunca de `services`; `config` es el único lugar que conoce la implementación HTTP. Es el equivalente de los puertos del backend.
- Un componente recibe sus entradas en un solo objeto (`input.required<SaleCardArgs>()`). Cada cambio crea un objeto nuevo; nunca se modifica el existente.
- Las funciones puras propias de un módulo van en su `model`; `shared/helpers` es solo para funciones genéricas.
- Un módulo no importa archivos de otro. `layouts` solo depende de `core` y `shared`; `shared` no depende de `features`.
- `model`, `mappers`, `use-cases` y `presenters` se prueban con Jest y dobles de los contratos de `interfaces`, sin renderizar. La cobertura mínima es la misma del backend (`NFR-TST-002`).
- Una regla automática de dependencias verifica la tabla anterior (`NFR-MNT-002`) con `eslint-plugin-boundaries`, elegido en el [plan de ese requisito](../planes/NFR-MNT-002-frontend.md). Lo que la tabla no permite se rechaza.
- Precisión del 2026-12-17 (revisión del responsable, [plan del cambio](../planes/REFACTOR-frontend-page-folders.md)):
  - **Una carpeta por página.** Cada página de un módulo es la carpeta raíz de su caso de uso (`features/access/pages/sign-in/`), con su componente de ruta (`sign-in.page.ts`) y las carpetas de la tabla que necesite. La tabla de dependencias vale **dentro de la misma página**: una página no importa nada de otra.
  - **El `shared` del módulo.** Lo que usan dos o más páginas de un módulo (un contrato y su servicio HTTP, un modelo, un organismo) va en `features/<module>/shared/`, con las carpetas `model`, `interfaces`, `mappers`, `services`, `components` y `arguments` y la misma tabla entre ellas. Cada capa de una página puede usar, además de sus capas permitidas, las mismas capas del `shared` de su módulo; el `shared` del módulo no usa páginas ni el `shared` de otro módulo, y `shared` de la aplicación no lo usa. No tiene páginas, presentadores ni casos de uso.
  - `config` y `<module>.routes.ts` quedan en la raíz del módulo: `config` enlaza los contratos de todas sus páginas y de su `shared`, y las rutas cargan cualquier página del módulo.
  - **Un caso de uso por carpeta** (`use-cases/sign-in/sign-in.use-case.ts`, con su prueba).
  - **DTO por dirección.** En `interfaces`, el contrato del servicio (`*.service.interface.ts`) queda en la raíz; el cuerpo que va a la API, en `requests/` (`*-request.dto.ts`, `…RequestDto`), y el que vuelve, en `responses/` (`*-response.dto.ts`, `…ResponseDto`).
  - **La vista es un contrato.** La interfaz de vista de un presentador (`sign-in.view.ts`, `SignInView`) vive en `interfaces` de su página, junto a los contratos de servicio, y no en la carpeta del presentador. ESLint la trata como un elemento aparte (`views`): el presentador y la página pueden usarla sin poder usar los contratos de servicio, y ella solo usa `model` y `arguments` de su página o del `shared` del módulo.
  - **Eventos de las plantillas.** Un evento de un `.html` solo llama a un método de su componente, con `$event` o un valor de la plantilla como argumento (`(submit)="submitForm($event)"`, `(click)="press()"`). La lógica, incluso `$event.preventDefault()` o emitir una salida, va en el `.ts`, donde una prueba unitaria la alcanza. Lo verifica `src/checks/conventions/template-events.spec.ts`.
  - Lo verifican `local/layer-naming` (carpetas cerradas de módulo, página y `shared`, `ownFolder` en los casos de uso) y `eslint-plugin-boundaries` (elementos por capa de página con su módulo y su página, y por capa del `shared` del módulo).
- Precisiones a la tabla (2026-12-07):
  - Cada carpeta puede usar archivos de su misma carpeta dentro del mismo módulo (por ejemplo, de `model` a `model`).
  - Toda carpeta que puede usar `model` también puede usar `shared/model`; `interfaces` también puede usar `shared/interfaces`.
  - `shared` solo depende de `shared`, y `shared/model` solo de `shared/model`; `core` depende de `core` y `shared`; `layouts`, de `layouts`, `core` y `shared`.
  - Los archivos raíz (`app.ts`, `app.config.ts`, `app.routes.ts`) usan `core`, `layouts` y `shared`, y entran a un módulo solo con un `import()` dinámico de su `<module>.routes.ts`. Un import estático de `features/` desde fuera del módulo es un error; así cada módulo se carga de forma diferida.
  - `model` (de un módulo y de `shared`) no importa paquetes externos como `@angular/*` o `rxjs`; las demás carpetas sí pueden.
  - Una prueba (`*.spec.ts`) puede usar cualquier carpeta de su propio módulo para armar dobles, pero nunca otro módulo.
  - Importar un archivo local que no pertenece a ninguna carpeta de la tabla es un error. `core` se trata como una sola carpeta mientras no se detallen sus subcarpetas.
- Precisión del 2026-12-14 (`NFR-SEC-001`): la aplicación no guarda ni registra contraseñas.
  - La contraseña escrita viaja como `RawPassword` (`features/access/shared/model`), que se imprime y se convierte a JSON como `***`; solo los servicios HTTP que arman el cuerpo de la solicitud (`PasswordsHttpService` y `SessionsHttpService`) llaman a `reveal()`.
  - El almacenamiento del navegador (`localStorage`, `sessionStorage`, IndexedDB, Cache Storage y cookies) se usa solo para datos no sensibles y solo desde un servicio único en `core/storage/` (`BrowserStorageService`), con una lista cerrada de claves declaradas. Nunca guarda contraseñas; el token de sesión vive en una cookie `HttpOnly` que el JavaScript no lee, así que tampoco lo guarda ([ADR-009](ADR-009-autenticacion-y-sesion.md#2-cookie-httponly)). El servicio lo crea la primera funcionalidad que necesite guardar algo.
  - `src/app` no escribe en la consola del navegador, salvo las pruebas.
  - ESLint lo verifica (`no-console`, `no-restricted-globals` y `no-restricted-properties`), y `src/checks/security/password-handling.spec.ts` prueba esas reglas.

- Precisión del 2026-12-14 (`NFR-UX-001`): `core/interceptors/api-error.interceptor.ts` (`apiErrorInterceptor`) convierte toda respuesta de error en `ApiError` (`shared/model`), con el código estable de [ADR-005](ADR-005-errores-api-y-shared-por-capa.md) (enum `ApiErrorCode`) y el `detail` en español del backend como mensaje; el cuerpo de error es `ApiErrorDto` (`shared/interfaces`). Casos de uso y presentadores solo ven `ApiError`. Los nombres de los conceptos de dinero de SPEC están en el enum `BusinessConceptLabel` (`shared/model`).
- Precisión del 2026-12-14 (`NFR-UX-003`): toda pantalla se muestra dentro de `MainLayout` (`layouts/main.layout.ts`), con encabezado, menú principal, franja sin conexión y `router-outlet`; `app.html` solo tiene `<router-outlet />`. Cada opción del menú tiene un ícono SVG en línea y su nombre. Un botón de hamburguesa en el encabezado abre y cierra el menú en cualquier pantalla. Por debajo de 768 px (punto de quiebre `md` de Bootstrap) el menú es una lista bajo el encabezado que empieza cerrada; desde 768 px es una barra lateral que empieza abierta y, contraída, queda angosta con solo los íconos (el nombre sigue disponible para lectores de pantalla y como texto emergente). El cambio de ancho es animado, salvo con `prefers-reduced-motion`. El botón y las opciones miden al menos 48 px (ajustes del responsable, 2026-12-14).
  - `ConnectionStatusService` (`core/connection/`) expone `online` como signal de solo lectura, a partir de `navigator.onLine` y los eventos `online` y `offline`. Mientras es falso, el layout muestra `OfflineNoticeComponent` (`shared/components`).
  - Excepción a la tabla: `pages` puede usar `core/connection`, y nada más de `core`, para desactivar Guardar con `!online() || saving`. Presentadores, componentes y `shared` no lo usan. ESLint lo verifica con el elemento `core-connection`.
  - Sin conexión nada se da por guardado: la solicitud llega como `NETWORK_ERROR` y el formulario conserva lo escrito. No hay modo sin conexión: ni service worker ni manifiesto, y nada se guarda en el navegador para enviarlo después (`src/checks/ux/online-only.spec.ts`).
- Precisión del 2026-12-15 (`FR-ACC-002`, [plan](../planes/FR-ACC-002-frontend.md)):
  - Las pantallas sin sesión (crear, restablecer y recuperar la contraseña, y el inicio de sesión de `FR-ACC-001` en `/auth/login`) se muestran dentro de `AuthLayout` (`layouts/auth.layout.ts`), con el nombre del negocio, la franja sin conexión de `NFR-UX-003` y una tarjeta centrada, sin el menú principal. `MainLayout` sigue siendo el marco de toda pantalla después de iniciar sesión. `app.routes.ts` carga el módulo `access` bajo `/auth`, con `AuthLayout`.
  - La URL base de la API (`/api/v1`) es el `InjectionToken` `API_BASE_URL` de `core/http/`, porque un servicio no puede depender de `config`. En desarrollo, `ng serve` envía `/api` al backend con `proxy.conf.json`, así que el navegador ve un solo origen y no hace falta CORS.
  - Los componentes se ordenan por niveles de atomic design: átomos y moléculas solo en `shared`, organismos en el módulo o en `shared` ([ADR-008](ADR-008-atomic-design-frontend.md)).
- Precisión del 2026-12-16 (`FR-ACC-002`, revisión del responsable, [plan](../planes/FR-ACC-002-frontend.md)):
  - **Presentador de vista pasiva (MVP).** Cada presentador tiene una interfaz de vista en su carpeta (`reset-password.view.ts`, `ResetPasswordView`) con métodos como `showSaving`, `showSaved` y `showError`. La página la implementa (`implements ResetPasswordView`) y crea su presentador pasándose a sí misma: `private readonly presenter = new ResetPasswordPresenter(this)`. El presentador no es `@Injectable`: obtiene su caso de uso con `inject()` en un campo, que funciona porque la página lo crea en su contexto de inyección. El presentador llama al caso de uso, decide por el código de error (ADR-005) y llama a los métodos de la vista; nunca toca la plantilla.
  - **La página valida mientras el usuario escribe.** Las reglas de la contraseña, si las dos contraseñas coinciden y la forma del correo se calculan en la página con `computed` y el `model` del módulo, que la página ahora puede usar. Al presentador solo le llegan los datos que se envían al backend.
  - **Una carpeta por pieza.** Cada presentador, página, componente y layout vive en una carpeta con su nombre (`pages/reset-password/reset-password.page.ts`, `layouts/auth/auth.layout.ts`), junto con su `.html`, su `.scss`, su prueba y, en los presentadores, su vista. La opción `ownFolder` de `local/layer-naming` lo verifica.
  - **Plantillas y estilos en su propio archivo.** Ningún componente tiene `template` ni `styles` en el `.ts`: usa `templateUrl` y `styleUrl`. Lo verifica `@angular-eslint/component-max-inline-declarations` con límite 0.
  - **Ambientes al compilar.** `core/config/environments/` tiene `environment.ts` (`dev`), `environment.qa.ts` y `environment.pdn.ts` con el nombre del ambiente y el nombre del negocio (`businessName`). `angular.json` los cambia con `fileReplacements`: `ng build --configuration qa` usa el de `qa` y `production`, el de `pdn`. El código lee el ambiente con el token `APP_ENVIRONMENT` (`core/config/app-environment.ts`), nunca con el archivo directamente, para que las pruebas lo cambien. Las plantillas no escriben el nombre del negocio: lo leen de `APP_ENVIRONMENT`.
  - `BusinessTitleStrategy` (`core/config/`) arma el título de la pestaña con el título de la ruta y el nombre del negocio (`Recupera tu contraseña · Hielos G&M`); las rutas solo declaran su parte.
  - Excepción a la tabla: `pages` puede usar `core/config`, además de `core/connection`. Presentadores, componentes y `shared` no lo usan. ESLint lo verifica con el elemento `core-config`.
- Precisión del 2026-12-17 (`FR-ACC-003`, [plan](../planes/FR-ACC-003-frontend.md)): la sesión del usuario es transversal.
  - `core/session/` tiene `CurrentSessionService`, que guarda en memoria, como signal, la sesión vigente (`UserSession`), la lee con `GET /auth/session`, la cierra con `POST /auth/logout` y vuelve al ingreso cuando termina. Vive en `core` porque la usan los guards, el interceptor de sesión y `MainLayout`, que no pueden importar un módulo. Nada de la sesión va al almacenamiento del navegador ([ADR-009](ADR-009-autenticacion-y-sesion.md#6-sesión-en-cada-solicitud-y-cierre-fr-acc-003)).
  - `core/guards/` tiene `sessionRequiredGuard` (en la ruta de `MainLayout`) y `noSessionGuard` (en el ingreso y la recuperación de la contraseña). Excepción a la tabla: `<module>.routes.ts` puede usar `core/guards`, y nada más de `core`, para proteger sus páginas. ESLint lo verifica con el elemento `core-guards`.
  - `core/interceptors/session-expired.interceptor.ts` (`sessionExpiredInterceptor`) atiende el 401 `SESSION_INVALID` de cualquier ruta. Va antes de `apiErrorInterceptor` en `app.config.ts`, así que recibe el error ya convertido en `ApiError`.
  - `UserSession`, `RoleAssignment` y `RoleScope` pasan de `features/access/pages/sign-in/model` a `shared/model`, porque los usan el ingreso y `core`. El cuerpo de `GET /auth/session` es `CurrentSessionResponseDto` (`shared/interfaces`).
- Precisión del 2026-12-18 (`FR-ORG-003`, [plan](../planes/FR-ORG-003-frontend.md)): opciones y rutas según el rol.
  - `UserSession.hasOrganizationRole(name)` (`shared/model`) dice si la sesión tiene un rol con alcance de organización; un rol de sede no cuenta. Los nombres de rol que el frontend revisa están en el enum `RoleName` (`shared/model`); hoy solo `ADMINISTRATOR`.
  - Una opción del menú de `MainLayout` puede pedir un rol: solo aparece mientras la sesión en memoria lo tiene. "Sedes" lo pide.
  - `core/guards/administrator-required.guard.ts` (`administratorRequiredGuard`) abre la ruta solo al Administrador de la organización; a cualquier otro lo devuelve a `/` sin llamar a la API. Corre después de `sessionRequiredGuard`, así que la sesión ya está en memoria. Es un guard sin argumentos porque `<module>.routes.ts` solo puede usar `core/guards`, no `shared/model`.
  - Ocultar no protege: el backend sigue respondiendo 403 `ACCESS_DENIED` a cualquier otro rol ([ADR-009, sección 7](ADR-009-autenticacion-y-sesion.md#7-quién-pide-en-cada-solicitud-fr-org-003)). Los permisos del catálogo llegan con `FR-ACC-007`.
  - El módulo `organization` se carga de forma diferida bajo `/sites`, como hijo de `MainLayout`.
- Precisión del 2026-12-19 (`FR-ORG-002`, [plan](../planes/FR-ORG-002-frontend.md)): la sede activa en el frontend ([ADR-011](ADR-011-sede-activa.md)).
  - `core/storage/browser-storage.service.ts` (`BrowserStorageService`) es el servicio único del almacenamiento del navegador que preveía la precisión de `NFR-SEC-001`. Usa solo `sessionStorage` y una lista cerrada de claves (enum `BrowserStorageKey`); hoy solo `ACTIVE_SITE_ID`. Si el navegador rechaza el almacenamiento, funciona como si estuviera vacío. `CurrentSessionService` borra todas las claves al olvidar la sesión.
  - `core/session/active-site.service.ts` (`ActiveSiteService`) tiene la sede activa de la pestaña como signal, elegida entre las `sites` de la sesión (`VisibleSite`, `shared/model`), y la publica como observable (`changes`) para que la sigan las páginas de una sede.
  - `core/interceptors/active-site.interceptor.ts` (`activeSiteInterceptor`) agrega `X-Site-Id` a las solicitudes que el servicio HTTP marca con `withActiveSite()`, igual que `withIdempotencyKey()`. Va después de `idempotencyInterceptor` en `app.config.ts`.
  - Una página no puede usar `core/session`. La página de una sede sigue la sede activa por su contrato de servicio (`activeSiteChanges()`), que el servicio HTTP implementa con `ActiveSiteService`; el presentador se suscribe y deja de hacerlo al cerrarse la página (`takeUntilDestroyed`).
  - El módulo `organization` declara sus rutas (`/sites` y `/storage-locations`) y se carga en la ruta vacía de `MainLayout`. Una ruta vacía con `pathMatch: 'full'` y sin hijos va antes, para que la pantalla principal no cargue el módulo.
- Precisión del 2026-12-14 (`NFR-UX-001`, revisión del responsable): cada archivo `*.model.ts` (de un módulo y de `shared`) exporta una sola clase o un solo enum y no tiene nada más fuera de esa declaración, salvo los `import`. Tipos, constantes y funciones que la clase necesita van dentro de ella como miembros `private static`; otro concepto público va en su propio archivo. La regla de ESLint `model/single-export` ([`eslint-rules/single-model-export.js`](../../frontend/eslint-rules/single-model-export.js)) lo verifica. Por eso `sameData` pasó a `SameData.compare` y el tipo `RandomBytes` quedó dentro de la firma de `IdempotencyKey.generate`.

#### Nombres

Los nombres de capas, paquetes y carpetas están en inglés, como pide `NFR-MNT-001`. Clases por sufijo:

> Los nombres del backend de esta tabla fueron reemplazados el 2026-12-14 por [ADR-004, sección 4](ADR-004-estructura-scaffold-backend.md#4-nombres).

| Backend | Sufijo | Ejemplo |
|---|---|---|
| Puerto de entrada (interfaz en `port.in`, con un único método `execute`) | `InPort` | `RegisterSaleInPort` |
| Datos de entrada y salida del caso de uso (en `port.in`) | `Command`, `Query`, `Result` | `RegisterSaleCommand` (cambia datos), `FindSalesQuery` (consulta), `SaleResult` (respuesta) |
| Caso de uso (en `usecase`, implementa su puerto de entrada) | `UseCase` | `RegisterSaleUseCase implements RegisterSaleInPort` |
| Puerto de salida (interfaz en `port.out`, nunca termina en `InPort`) | `Port` | `SaleRepositoryPort`, `MailSenderPort`, `ClockPort` |
| Adaptador (en `adapter`, implementa un puerto de salida) | `Adapter` | `SaleR2dbcAdapter`, `LogMailSenderAdapter`, `SmtpMailSenderAdapter` |
| Controlador (en `controller`, con `@RestController`) | `Controller` | `SaleController` |
| DTO de la API (en `controller`) | `Request`, `Response` | `RegisterSaleRequest`, `SaleResponse` |
| Fila de base de datos (en `adapter.persistence`) | `Row` | `SaleRow` |

En el backend no se usa el sufijo `Service`. Precisión del 2026-12-09: un puerto de entrada es una sola acción, así que termina en `InPort` y declara un único método abstracto llamado `execute`, sin métodos `default` ni `static`; su nombre ya dice la acción (`RegisterSaleInPort.execute(RegisterSaleCommand)`). Un puerto de salida termina en `Port`, nunca en `InPort`, y puede tener varios métodos (`SaleRepositoryPort.save`, `SaleRepositoryPort.findById`), porque su nombre ya dice qué representa. Así, dentro de un caso de uso, que usa los dos tipos, se distinguen sin mirar el paquete.

| Frontend | Archivo | Clase o tipo |
|---|---|---|
| Modelo | `sale.model.ts` | `Sale` |
| Contrato de servicio | `sales.service.interface.ts` | `SalesService` (clase abstracta) |
| DTO | `sale-response.dto.ts` | `SaleResponseDto` |
| Mapper | `sale.mapper.ts` | `SaleMapper` |
| Servicio | `sales-http.service.ts` | `SalesHttpService` |
| Caso de uso | `register-sale/register-sale.use-case.ts` | `RegisterSaleUseCase` |
| Presentador | `sale-list/sale-list.presenter.ts` | `SaleListPresenter` |
| Vista del presentador | `interfaces/sale-list.view.ts` | `SaleListView` (interfaz que implementa la página) |
| Página | `sale-list/sale-list.page.ts` | `SaleListPage` |
| Componente | `sale-card/sale-card.component.ts` | `SaleCardComponent` |
| Argumentos | `sale-card.args.ts` | `SaleCardArgs` |
| Configuración | `sales.config.ts` | `provideSalesFeature()` |
| Layout | `main/main.layout.ts` | `MainLayout` |
| Helper | `format-cop.helper.ts` | `formatCop()` |

### 3. Comunicación frontend–backend

- API HTTP con JSON bajo el prefijo `/api/v1`, descrita en OpenAPI en [`docs/openapi/hielos-gm.yaml`](../openapi/hielos-gm.yaml) antes de implementar cada endpoint.
- Identificadores, rutas, campos y enums en inglés; errores con código estable que la interfaz traduce (`NFR-UX-001`).
  - Precisión del 2026-12-14 (`NFR-UX-001`, decisión del responsable): la interfaz no traduce el código; muestra el `detail` en español del backend y usa `code` solo para decidir qué hacer. Solo escribe su propio texto cuando no hay una respuesta útil, por ejemplo sin conexión ([ADR-005](ADR-005-errores-api-y-shared-por-capa.md)).
  - Precisión del 2026-12-14 (`NFR-UX-001`): toda respuesta de error usa Problem Details (RFC 9457, `application/problem+json`) con la extensión `code`, un código estable en inglés del enum `ErrorCode`; `title` y `detail` van en español y nunca llevan el mensaje interno de la excepción. Lo traduce `ApiErrorHandler` en `entrypoint.api.shared` ([ADR-005](ADR-005-errores-api-y-shared-por-capa.md)).
  - Precisión del 2026-12-17 (`FR-ACC-001`, decisión del responsable): toda respuesta exitosa con cuerpo va dentro de un sobre `{ data }`, con un objeto para un recurso y un arreglo para una colección; una colección paginada agrega `meta`. Los errores siguen sin sobre ([ADR-010](ADR-010-sobre-de-respuesta.md)).
- Las operaciones que crean efectos (ventas, pagos, entregas, etc.) aceptan el encabezado `Idempotency-Key` (`NFR-DATA-003`).
  - Precisión del 2026-12-09 (`NFR-DATA-003`): el encabezado es obligatorio en esas operaciones y es un UUID; si falta o no es un UUID, la respuesta es 400. El contrato está en el parámetro `IdempotencyKey` de OpenAPI.
  - Precisión del 2026-12-09 (`NFR-DATA-003`, frontend): el caso de uso que guarda obtiene la clave de `SaveAttempt` (`shared/model`, TypeScript puro, porque es lo único compartido que un caso de uso puede importar): devuelve `null` mientras hay un guardado en curso, la misma clave para reintentar los mismos datos y una nueva si cambiaron o tras un éxito. La clave es un UUID v4 hecho con `crypto.getRandomValues` (`IdempotencyKey`). El servicio HTTP la pasa en el `HttpContext` con `withIdempotencyKey` y el interceptor `idempotencyInterceptor` de `core` pone el encabezado. El frontend no reintenta por su cuenta: tras una falla de red muestra el error y el usuario decide guardar de nuevo.
- Importes como cadenas decimales en JSON (por ejemplo, `"12500.00"`), nunca como número de punto flotante; la política de redondeo se documenta en el esquema `Money` de OpenAPI (`NFR-DATA-001`, [plan del backend](../planes/NFR-DATA-001-backend.md)).
- Fechas con zona explícita (ISO 8601); las fechas de negocio se interpretan en `America/Bogota`. Los formatos están en los esquemas `BusinessDate` e `Instant` del contrato OpenAPI (`NFR-DATA-005`, [plan del backend](../planes/NFR-DATA-005-backend.md)).
- La autenticación y la sesión se deciden en un ADR propio antes de `FR-ACC-001`: [ADR-009](ADR-009-autenticacion-y-sesion.md) (2026-12-17).

### 4. Datos: PostgreSQL con R2DBC

- Base de datos relacional PostgreSQL (versión mayor vigente soportada por el proveedor administrado que se elija), una sola base para todo el sistema.
- Acceso reactivo con Spring Data R2DBC y el controlador `r2dbc-postgresql`, para no bloquear los flujos de WebFlux (`NFR-BE-001`).
- Migraciones de esquema versionadas con Flyway. Flyway usa JDBC: el controlador JDBC se incluye solo para ejecutar las migraciones al arrancar, no para el acceso a datos de la aplicación.
- Un esquema de PostgreSQL por módulo (por ejemplo, `sales`, `inventory`) para que la propiedad de las tablas sea visible y la separación futura sea posible.
- Tipos y reglas:
  - Dinero y costos: `NUMERIC` con escala fija; en Java, `BigDecimal`.
  - Instantes: `timestamptz`; fechas de negocio: `date` calculada en `America/Bogota` con un reloj inyectable.
  - Transacciones con `TransactionalOperator` o `@Transactional` reactivo; concurrencia con bloqueo optimista (columna `version`) y, donde se descuenta inventario o caja, bloqueo de fila (`SELECT ... FOR UPDATE`) o restricciones `CHECK` que impidan saldos negativos fuera de la migración.
  - Claves de idempotencia en una tabla con restricción única por organización y clave.
  - Precisión del 2026-12-09 (`NFR-DATA-003`): la tabla es `idempotency.idempotency_record` del módulo `idempotency`, con clave primaria `(organization_id, idempotency_key)`, el nombre de la operación, la huella SHA-256 de los datos de la solicitud, el resultado en `jsonb` y `created_at`. El caso de uso que crea efectos llama a `ApplyIdempotencyInPort` (desde [ADR-004](ADR-004-estructura-scaffold-backend.md), `ApplyIdempotencyUseCase`) dentro de su transacción: la clave se reclama con `INSERT ... ON CONFLICT DO NOTHING` (una segunda solicitud con la misma clave espera a que la primera termine), y la operación y su resultado se confirman con la clave o se deshacen con ella. Un reintento con la misma operación y huella recibe el resultado guardado sin ejecutar nada; con otra operación u otra huella se rechaza con `IdempotencyKeyReusedException`, que la API responde con 409 y el código `IDEMPOTENCY_KEY_REUSED` (`NFR-UX-001`). Las claves no vencen en el MVP. Como aún no hay sesión, la organización llega en el comando; el requisito que traiga la sesión la tomará de ahí.
  - Auditoría en tablas de solo inserción escritas en la misma transacción que la acción (`NFR-SEC-004`).
  - Precisión del 2026-12-14 (`NFR-SEC-004`): la tabla es `audit.audit_log` del módulo `audit`, con los campos de `AuditLog` de [MODELO-LOGICO](../MODELO-LOGICO.md); `previous_value` y `new_value` son `jsonb` con solo los campos que cambiaron, nunca la entidad completa ni datos sensibles, y el `id` lo genera PostgreSQL con `gen_random_uuid()`. El caso de uso de la acción llama a `RecordAuditUseCase` dentro de su transacción. La tabla es de solo inserción por tres vías: el gateway `AuditLogRepository` solo tiene `append`, no hay endpoint y un trigger rechaza `UPDATE`, `DELETE` y `TRUNCATE`. Como aún no hay sesión, el actor llega en el comando.
- Pruebas de integración contra PostgreSQL real en contenedor con Testcontainers (`NFR-TST-001`), no con una base en memoria.
- Precisión del 2026-12-09 (`NFR-DATA-002`): todas las pruebas de Spring comparten un solo contenedor PostgreSQL de Testcontainers, conectado con `@ServiceConnection` (`PostgresTestConfiguration`). El criterio de `NFR-DATA-002` se prueba con un módulo de ejemplo que solo existe en las pruebas (`transactionfixture`), y cada requisito que escriba datos trae su propia prueba de éxito y de fallo intermedio con sus tablas reales. Un conflicto de versión llega como `OptimisticLockingFailureException`, que la API responde con 409 y el código `CONCURRENT_MODIFICATION` (`NFR-UX-001`).

### 5. Base de datos en desarrollo local

- En local la aplicación también apunta a un PostgreSQL real, de la misma versión mayor que producción; no se usa una base en memoria.
- El PostgreSQL local se levanta con Docker Compose desde un archivo `compose.yaml` en la raíz del repositorio (`docker compose up -d`), con un volumen para que los datos sobrevivan al reinicio del contenedor.
- La conexión se configura en un perfil `local` de Spring (`application-local.yml`) que lee URL, usuario y contraseña de variables de entorno (`DB_URL`, `DB_USER`, `DB_PASSWORD`), con valores por defecto que coinciden con `compose.yaml`. Ninguna contraseña real se guarda en el repositorio.
- Precisión del 2026-12-09 (`NFR-DATA-002`): `DB_URL` es la dirección sin el esquema, por ejemplo `//localhost:5432/hielos_gm`, porque R2DBC (`r2dbc:postgresql:`) y Flyway (`jdbc:postgresql:`) usan esquemas distintos para la misma base. `application.yml` exige las tres variables, sin valores por defecto; solo `application-local.yml` los tiene.
- Al arrancar con `./gradlew bootRun --args='--spring.profiles.active=local'`, Flyway aplica las migraciones pendientes, de modo que la base local siempre tiene el esquema del código.
- Quien prefiera un PostgreSQL instalado en Windows puede usarlo cambiando solo las variables de entorno.
- Docker ya es necesario para las pruebas con Testcontainers, así que no agrega una herramienta nueva al equipo.
- Precisión del 2026-12-15 (`FR-ACC-009`, [ADR-006](ADR-006-administrador-inicial-y-enlaces.md#4-ambientes-dev-qa-y-pdn)): hay tres perfiles, `dev`, `qa` y `pdn`. `dev` reemplaza a `local`: `application-dev.yml` tiene los valores por defecto de `compose.yaml` y se arranca con `--spring.profiles.active=dev`. `qa` y `pdn` leen todo de variables de entorno, sin valores por defecto.

### 6. Correo por entorno

- El backend envía correos (enlace de creación y recuperación de contraseña, `FR-ACC-009` y `FR-ACC-002`) a través de una interfaz propia del módulo `access`; el resto del código no conoce el proveedor.
- El envío real a buzones solo ocurre en los entornos productivos. El proveedor se decide en el ADR de despliegue.
- En local (perfil `local`) y en las pruebas, una implementación que no envía nada escribe en el log del backend el destinatario, el asunto y el enlace. Así se puede abrir el enlace a mano. De forma opcional, `compose.yaml` incluye Mailpit, un buzón de prueba con interfaz web, para ver los correos completos sin que salgan del equipo.
- El flujo del administrador inicial es el mismo en todos los entornos, como pide [SPEC](../SPEC.md): la instalación crea el usuario con rol `ADMINISTRATOR`, nombre y correo, y este crea su contraseña con el enlace. En local, el nombre y el correo vienen de variables de entorno y el enlace se toma del log. No existe una vía para fijar contraseñas por fuera del enlace, para que lo que se prueba en local sea lo que corre en producción.
- Precisión del 2026-12-15 (`FR-ACC-009`, [ADR-006](ADR-006-administrador-inicial-y-enlaces.md)): la propiedad `app.mail.mode` elige la implementación de `MailSenderService`. `log` (`LogMailSenderAdapter`) escribe el correo en el log: siempre en `dev`, y en `qa` mientras no haya servicio de correo. `smtp` es el envío real de `pdn`, que no arranca hasta que el ADR de despliegue elija el proveedor. Las pruebas también usan `log`. La provisión corre al arrancar, con `INITIAL_ADMIN_NAME`, `INITIAL_ADMIN_EMAIL` y `APP_PUBLIC_URL`. Mailpit no se agregó.

### 7. Despliegue

Fuera de este ADR. El alojamiento en AWS, las copias (`NFR-OPS-002`), la disponibilidad (`NFR-OPS-005`) y el trabajo programado de limpieza de cotizaciones se deciden en un ADR posterior, antes de la primera puesta en producción. Este ADR solo fija que el backend se empaqueta como una unidad desplegable y el frontend como archivos estáticos.

## Alternativas consideradas

| Alternativa | Por qué no |
|---|---|
| Microservicios por dominio | Una venta toca inventario, caja, cartera y auditoría en una sola transacción (`NFR-DATA-002`); repartirla exigiría sagas y consistencia eventual. Con 10 a 30 usuarios y un equipo pequeño, el costo de operación no se justifica. PROJECT_RULES pide no crear microservicios solo por cumplir una lista. |
| Monolito sin límites de módulo | Más rápido al inicio, pero impide cumplir `NFR-MNT-002` y la separación futura. |
| MySQL o MariaDB | Válidas, pero PostgreSQL tiene mejor soporte de `NUMERIC`, `timestamptz`, esquemas y restricciones, y un controlador R2DBC más maduro. |
| Base documental (DynamoDB, MongoDB) | Las reglas de FIFO, saldos, informes consolidados y transacciones entre varias entidades son relacionales; con DynamoDB se perderían consultas ad hoc y transacciones amplias. |
| JDBC/JPA bloqueante | Contradice el backend reactivo de `NFR-BE-001`; obligaría a aislar cada llamada en `boundedElastic`. |
| H2 u otra base en memoria para pruebas | Difiere de PostgreSQL en tipos, bloqueos y restricciones; las pruebas de concurrencia no serían confiables. |
| Liquibase | Equivalente a Flyway; Flyway es más simple con migraciones en SQL plano. |
| Capas técnicas globales (`controllers/`, `services/`, `repositories/` para todo el sistema) | Mezcla los dominios y contradice los módulos de la sección 1. |
| Capas simples sin puertos (controlador → servicio → repositorio de Spring Data) | Más rápido, pero el negocio queda atado a R2DBC y Spring, y probarlo a fondo exige base de datos. |
| Prohibir Reactor en puertos y casos de uso | Obligaría a convertir de y hacia tipos reactivos en cada capa; todo el backend es reactivo (`NFR-BE-001`), así que se permite en puertos y casos de uso, pero no en `model`. |
| Frontend solo con componentes y servicios (estilo Angular por defecto) | La lógica de negocio terminaría dentro de los componentes, más difícil de probar. |
| Presentador y página en un solo componente | La lógica de pantalla solo se podría probar renderizando la plantilla. |
| Casos de uso que llaman directamente al servicio HTTP | Ataría los casos de uso a `HttpClient`; con un contrato en `interfaces` se prueban con dobles y se cambia la implementación desde `config`. |

## Consecuencias

**Positivas**

- Las reglas del negocio se prueban rápido, sin Spring, base ni navegador; cambiar R2DBC, el proveedor de correo o la forma de la API afecta solo a un adaptador o controlador.
- Una venta, su entrega, el movimiento de caja y la auditoría se confirman en una sola transacción de base de datos.
- Un solo despliegue y una sola base: menos costo y menos operación.
- Los límites de módulo, verificados por prueba, permiten separar un módulo más adelante si la escala o el despliegue independiente lo justifican.

**Negativas y riesgos**

- Clean Architecture agrega archivos y conversiones (DTO ↔ modelo ↔ fila de base) frente a un diseño por capas simple, y un caso de uso trivial también pasa por puerto, caso de uso y adaptador.
- Los planes de `NFR-MNT-001` deben alinear su revisión automática de nombres con los paquetes y sufijos de la sección 2.
- R2DBC no ofrece relaciones automáticas como JPA: las consultas con varias tablas se escriben a mano.
- Flyway necesita el controlador JDBC además del de R2DBC.
- Un fallo de la aplicación afecta a todos los módulos a la vez; la disponibilidad se trata en el ADR de despliegue.
- Las pruebas de integración y la base local necesitan Docker en el equipo; las pruebas también en la verificación automática (`NFR-TST-003`).

## Seguimiento

- Índice y plantilla en [docs/adr/README.md](README.md).
- ADR pendientes: despliegue en AWS (alojamiento, copias, monitoreo, proveedor de correo y tarea programada).
- PROJECT_RULES y el README de la raíz se actualizaron al aceptar este ADR. Los pasos concretos de `compose.yaml` y del perfil `local` (desde el 2026-12-15, `dev`) están en el [README del backend](../../backend/README.md) desde `NFR-DATA-002`.
