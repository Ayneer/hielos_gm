# ADR-004 · Estructura del backend según el scaffold de Bancolombia

**Estado:** aceptado  
**Fecha:** 2026-12-14  
**Reemplaza:** la parte backend de la sección 2 de [ADR-001](ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture) (paquetes por capa, tabla de dependencias y nombres del backend) y la regla de la sección 1 que hace de `port.in` la API pública de un módulo.  
**Cambios:** 2026-12-14, [ADR-005](ADR-005-errores-api-y-shared-por-capa.md#4-un-shared-por-capa) permite un paquete `shared` en cada capa, no solo en el modelo. 2026-12-15, [ADR-006](ADR-006-administrador-inicial-y-enlaces.md#2-única-excepción-a-no-suscribirse) agrega los subproyectos `:password-token` y `:mail-log`, y permite esperar un flujo solo en un `ApplicationRunner` de `config`. 2026-12-15, [ADR-007](ADR-007-modelo-por-tipo-de-pieza.md) divide el modelo y los gateways de cada módulo por tipo de pieza, cambia el sufijo `Gateway` por `Service` y lo permite solo en `gateways.service`. 2026-12-17, `:password-token` también genera los tokens de sesión ([ADR-009](ADR-009-autenticacion-y-sesion.md)). 2026-12-17, cada caso de uso vive en su propia carpeta, `usecase.<module>.<useCase>`, con su `Command`, `Query` y `Result`, y la regla `useCaseFolder` lo verifica (revisión del responsable, plan de [FR-ACC-001, backend](../planes/FR-ACC-001-backend.md)). 2026-12-17, en cada módulo de `entrypoint` los `Request` van en `request`, los `Response` en `response` y en la raíz solo quedan el `RouterRest` y el `Handler`; la regla `entryPointFolders` lo verifica (revisión del responsable, mismo plan). 2026-12-19, la sección 3 precisa cómo un módulo consulta a otro que ya lo usa, con un puerto propio que implementa `config` (plan de [FR-CAT-004, backend](../planes/FR-CAT-004-backend.md)).  
**Requisitos relacionados:** [NFR-MNT-001](../requisitos/00-no-funcionales.md#nfr-mnt-001--idioma-técnico-y-de-documentación), [NFR-MNT-002](../requisitos/00-no-funcionales.md#nfr-mnt-002--módulos-con-límites-de-dominio-claros), [NFR-TST-001](../requisitos/00-no-funcionales.md#nfr-tst-001--pruebas-del-backend), [NFR-DATA-002](../requisitos/00-no-funcionales.md#nfr-data-002--consistencia-transaccional), [NFR-DATA-003](../requisitos/00-no-funcionales.md#nfr-data-003--reintentos-sin-duplicados)

Los términos técnicos de este documento se definen en el [glosario técnico](../GLOSARIO-TECNICO.md).

## Contexto

ADR-001 organizó cada módulo del backend con puertos y adaptadores en un solo proyecto Gradle: `co.hielosgm.<module>` con las capas `model`, `port.in`, `port.out`, `usecase`, `adapter` y `controller`. Las reglas de dependencias solo las vigilaba ArchUnit, después de compilar.

El responsable quiere trabajar con la estructura del [scaffold de Clean Architecture de Bancolombia](https://bancolombia.github.io/scaffold-clean-architecture/docs/intro), muy usada en la industria colombiana: `domain` (modelo, gateways y casos de uso), `infrastructure` (adaptadores de salida y puntos de entrada) y `applications` (arranque), con las rutas HTTP declaradas en un `RouterRest` y atendidas por un `Handler`. El cambio se hace el 2026-12-14, cuando solo existen los módulos `idempotency` y `shared`, para que el primer requisito funcional nazca con la estructura nueva.

## Decisión

### 1. Proyecto Gradle multimódulo

El backend es un proyecto Gradle con un subproyecto por carpeta del scaffold, armado a mano y sin el plugin `co.com.bancolombia.cleanArchitecture`, para mantener el control de las versiones de Spring Boot y Java:

```text
backend/
├── domain/
│   ├── model/                 entidades, objetos de valor y gateways de cada módulo
│   └── usecase/               casos de uso, uno por carpeta, con sus comandos, consultas y resultados
├── infrastructure/
│   ├── driven-adapters/
│   │   ├── r2dbc-postgresql/  gateways de repositorio con R2DBC
│   │   ├── request-fingerprint/  huella de las solicitudes (NFR-DATA-003)
│   │   ├── password-hasher/      hash Argon2id de las contraseñas (NFR-SEC-001)
│   │   ├── password-token/       tokens de los enlaces de contraseña (FR-ACC-009) y de las sesiones (FR-ACC-001)
│   │   └── mail-log/             correo escrito en el log, sin enviarlo (FR-ACC-009)
│   └── entry-points/
│       └── reactive-web/      RouterRest y Handler por módulo, con sus carpetas request y response (WebFlux)
└── applications/
    └── app-service/           clase principal, configuración, application*.yml y migraciones Flyway
```

| Subproyecto | Depende de | Bibliotecas |
|---|---|---|
| `model` | — | Solo Java en las entidades; Reactor en los `gateways` |
| `usecase` | `model` | Reactor y `spring-tx` (solo `@Transactional`) |
| `driven-adapters/*` | `model` | Spring, R2DBC, Jackson y lo que la tecnología pida |
| `entry-points/*` | `model`, `usecase` | Spring WebFlux |
| `app-service` | todos | Spring Boot, Flyway |

Gradle no compila una dependencia que la tabla no permite, así que la dirección de las capas se comprueba antes de ejecutar cualquier prueba. Un adaptador o un punto de entrada nuevo con otra tecnología es un subproyecto nuevo dentro de `driven-adapters` o `entry-points`. `helpers` se crea cuando haya código que lo necesite.

### 2. Paquetes y módulos de negocio

Los módulos de negocio de [ADR-001, sección 1](ADR-001-arquitectura-base.md#1-topología-monolito-modular) (`sales`, `finance`, `inventory`, …) pasan a ser subpaquetes dentro de cada capa. El segundo segmento del paquete dice la capa, y el siguiente el módulo:

| Capa | Paquete |
|---|---|
| Modelo | `co.hielosgm.model.<module>.<piece>`, con `entity`, `value`, `enums` y `exception` ([ADR-007](ADR-007-modelo-por-tipo-de-pieza.md)) |
| Gateways | `co.hielosgm.model.<module>.gateways.repository` y `.gateways.service` ([ADR-007](ADR-007-modelo-por-tipo-de-pieza.md)) |
| Casos de uso | `co.hielosgm.usecase.<module>.<useCase>`: una carpeta por caso de uso, con su nombre sin el sufijo y en minúsculas (`usecase.access.signin.SignInUseCase`), que guarda solo ese `UseCase` y sus `Command`, `Query` y `Result` (precisión del 2026-12-17) |
| Adaptadores de salida | `co.hielosgm.drivenadapter.<technology>.<module>` |
| Puntos de entrada | `co.hielosgm.entrypoint.<technology>.<module>` con el `RouterRest` y el `Handler`, y sus carpetas `.request` y `.response` con los DTO (precisión del 2026-12-17) |
| Configuración | `co.hielosgm.config` |
| Compartido de cada capa ([ADR-005](ADR-005-errores-api-y-shared-por-capa.md#4-un-shared-por-capa)) | `co.hielosgm.model.shared`, `co.hielosgm.usecase.shared`, `co.hielosgm.drivenadapter.<technology>.shared`, `co.hielosgm.entrypoint.<technology>.shared` |

El scaffold usa directamente `co.com.bancolombia.r2dbc` o `.api`; aquí se agrega el segmento de capa (`drivenadapter`, `entrypoint`) para que ArchUnit reconozca la capa sin mantener una lista de tecnologías. `co.hielosgm.model.shared` reemplaza a `co.hielosgm.shared` y sigue dependiendo solo de Java; la clase principal (`co.hielosgm.MainApplication`) y `co.hielosgm.config` viven en `app-service`.

Reglas entre módulos, que reemplazan la regla de `port.in` de ADR-001, sección 1:

- La API pública de un módulo son sus casos de uso (`usecase.<module>`) con sus `Command`, `Query` y `Result`, y las entidades de su `model` que esos casos de uso devuelven. Solo los casos de uso y los puntos de entrada de otro módulo pueden usarlos.
- Los `gateways`, los adaptadores y los puntos de entrada de un módulo nunca se usan desde otro módulo. Un adaptador solo implementa gateways de su propio módulo, porque cada módulo es dueño de sus tablas.
- El `model` de un módulo no usa el `model` de otro, salvo `model.shared`.
- Sin dependencias circulares entre módulos, sumando todas las capas.
- Siguen vigentes las demás reglas de ADR-001, sección 1: tablas propias por módulo y una sola transacción local para las operaciones que cruzan módulos.

### 3. Capas

| Capa | Contiene | Puede depender de |
|---|---|---|
| `model` | Entidades, objetos de valor, reglas e invariantes | `model`, `model.shared`, solo Java |
| `gateways` | Interfaces hacia lo externo (guardar, consultar, enviar correo) | `model`, `gateways`, Java y Reactor |
| `usecase` | Un caso de uso por clase, con sus datos; coordina el modelo y los gateways y define la transacción | `model`, `gateways`, `usecase`, Java, Reactor y `@Transactional` |
| `drivenadapter` | Implementa un gateway con una tecnología concreta | `model`, `gateways`, `drivenadapter`, cualquier biblioteca |
| `entrypoint` | Rutas HTTP (`RouterRest`) y su atención (`Handler`), con sus DTO | `model`, `usecase`, `entrypoint`, cualquier biblioteca |
| `config` | Arma la aplicación | Todo |

- **Sin puertos de entrada.** El `Handler` llama directamente al `UseCase`. Cada `UseCase` es una clase con un único método público, `execute`, porque un caso de uso es una sola acción; esto conserva la idea de la [precisión del 2026-12-09](../planes/REFACTOR-backend-input-ports.md).
- **Registro de los casos de uso.** Los `UseCase` no llevan estereotipos de Spring (`@Component`); `UseCasesConfig` en `app-service` los registra como beans con un `@ComponentScan` filtrado por el sufijo `UseCase`, como hace el scaffold.
- **Transacción.** Cada clase `*UseCase` lleva `@Transactional` en la clase; `drivenadapter` y `entrypoint` no lo usan nunca. Cuando un caso de uso llama al caso de uso de otro módulo, este se une a la transacción abierta, que viaja en el contexto de Reactor. Siguen prohibidas las suscripciones propias (`subscribe`, `block`, …) en el código de producción. Se mantiene sin cambios la decisión de ADR-001, sección 2 (`NFR-DATA-002`). *Precisión del 2026-12-15 ([ADR-006](ADR-006-administrador-inicial-y-enlaces.md#2-única-excepción-a-no-suscribirse)):* la única clase que puede esperar un flujo (`block`) es un `ApplicationRunner` de `config`, que corre una vez al arrancar, antes de atender solicitudes.
- **Consulta hacia un módulo que ya nos usa.** *Precisión del 2026-12-19 (plan de [FR-CAT-004, backend](../planes/FR-CAT-004-backend.md)):* si el módulo A necesita una respuesta del módulo B y B ya usa a A, A no llama a B, porque habría un ciclo. A declara un puerto en `model.<A>.gateways.service` (por ejemplo `MeasurementUnitUsageService` de `catalog`) y una clase `*Config` de `config` lo implementa con un caso de uso de B (`ModuleBridgesConfig`). Así solo la aplicación conoce los dos módulos.
- **Rutas.** Cada módulo declara sus rutas en un `<Module>RouterRest` (`@Configuration` con un `@Bean` de `RouterFunction`) y las atiende un `<Module>Handler`. El nombre lleva el módulo porque dos clases `@Configuration` llamadas `RouterRest` chocan como beans de Spring con el mismo nombre.
- Las filas R2DBC (`*Row`) viven en `drivenadapter.r2dbc.<module>` y los DTO de la API en `entrypoint.<technology>.<module>.request` (`*Request`) y `.response` (`*Response`), separados de las entidades del `model`.
- `model` y `usecase` se prueban con dobles de los gateways, sin base de datos ni servidor, en su propio subproyecto. Las pruebas de integración de punta a punta y las de convenciones viven en `app-service`, que tiene todos los subproyectos en el classpath.

### 4. Nombres

| Backend | Sufijo | Ejemplo |
|---|---|---|
| Puerto hacia la base (interfaz en `model.<module>.gateways.repository`) | `Repository` | `SaleRepository` |
| Puerto hacia otro servicio (interfaz en `model.<module>.gateways.service`, [ADR-007](ADR-007-modelo-por-tipo-de-pieza.md)) | `Service` | `MailSenderService` |
| Objeto de valor (`record` en `model.<module>.value`, [ADR-007](ADR-007-modelo-por-tipo-de-pieza.md)) | `Value` | `MoneyValue`, `EmailAddressValue` |
| Caso de uso (clase en `usecase.<module>.<useCase>`, un único método público `execute`) | `UseCase` | `RegisterSaleUseCase` |
| Datos del caso de uso (en la carpeta de su caso de uso) | `Command`, `Query`, `Result` | `RegisterSaleCommand`, `FindSalesQuery`, `SaleResult` |
| Adaptador de salida (en `drivenadapter`, implementa un gateway) | `Adapter` | `SaleR2dbcAdapter`, `SmtpMailSenderAdapter` |
| Fila de base de datos (en `drivenadapter.r2dbc`) | `Row` | `SaleRow` |
| Rutas (en `entrypoint`, `@Configuration`) | `RouterRest` | `SalesRouterRest` |
| Atención de las rutas (en `entrypoint`) | `Handler` | `SalesHandler` |
| Filtro de las solicitudes (en la raíz de un módulo de `entrypoint`, implementa `WebFilter`) | `WebFilter` | `SessionWebFilter` |
| DTO de la API (en `entrypoint.<technology>.<module>.request` y `.response`) | `Request`, `Response` | `RegisterSaleRequest`, `SaleResponse` |

No se usan `@RestController`, el sufijo `Controller` ni el sufijo `Gateway`. El sufijo `Service` solo se usa en una interfaz de `gateways.service` ([ADR-007](ADR-007-modelo-por-tipo-de-pieza.md)). Cada sufijo solo se usa en su capa.

*Precisión del 2026-12-16 (`FR-ACC-002`, revisión del responsable):* el sufijo también se conserva en el nombre de la referencia. Un campo que guarda un `Repository`, un `Service`, un `UseCase`, un `Adapter`, un `Handler` o un `RouterRest` termina con ese mismo sufijo: `UserRepository usersRepository`, `PasswordTokenService tokensService`, `RecordAuditUseCase recordAuditUseCase`. Así conviven `tokensRepository` y `tokensService` y cada nombre dice qué es. Los métodos se nombran por lo que hacen y sobre qué, de modo que se entiendan sin abrirlos: `hashReceivedToken` y no `read`, `markUsedIfStillValid` y no `use`, `saveKeyIfAbsent` y no `claim`. La regla `referenceNaming` de `LayerNamingRules` verifica los campos (muestra `referencewithoutsuffix`); los nombres de los métodos se revisan en la revisión de código, porque una regla automática no juzga si un nombre es claro.

*Precisión del 2026-12-17 (`FR-ACC-001`, revisión del responsable):* cada caso de uso tiene su propia carpeta dentro de su módulo, con su nombre sin el sufijo y en minúsculas: `usecase.access.signin` guarda `SignInUseCase`, `SignInCommand` y `SignInResult`. Una carpeta tiene un solo `UseCase`, y sus `Command`, `Query` y `Result` viven junto a él. `usecase.shared` sigue sin carpetas. Así, abrir una carpeta muestra un caso de uso completo y nada más. `ScaffoldLocation` solo reconoce `usecase.<module>.<useCase>` (o `usecase.shared`), y la regla `useCaseFolder` de `LayerNamingRules` exige el nombre de la carpeta y un solo caso de uso en ella (muestras `usecaseoutsidefolder`, `usecasefolderwrongname`, `twousecasesinfolder` y `datawithoutusecase`).

*Precisión del 2026-12-17 (`FR-ACC-001`, revisión del responsable):* dentro de cada módulo de `entrypoint`, los `Request` van en la carpeta `request` y los `Response` en `response`; en la raíz del módulo solo quedan el `RouterRest` y el `Handler`. Así la raíz muestra las rutas y su atención, y los DTO del contrato OpenAPI quedan aparte: `entrypoint.api.access` guarda `AccessRouterRest` y `AccessHandler`, `entrypoint.api.access.request` guarda `SignInRequest` y `entrypoint.api.access.response` guarda `SignInResponse`. `entrypoint.<technology>.shared` no cambia. `ScaffoldLocation` solo reconoce esas dos carpetas dentro de un módulo, y la regla `entryPointFolders` de `LayerNamingRules` exige que cada clase esté en la suya (muestras `requestinroot`, `responseinrequest`, `handlerinresponse` y `entrypointunknownfolder`).

*Precisión del 2026-12-17 (`FR-ACC-003`):* un módulo de `entrypoint` puede tener, junto a su `RouterRest` y su `Handler`, un filtro de WebFlux que actúa antes de todas las rutas, con el sufijo `WebFilter`. `entrypoint.api.access.SessionWebFilter` exige la sesión en las rutas de la API ([ADR-009, sección 6](ADR-009-autenticacion-y-sesion.md#6-sesión-en-cada-solicitud-y-cierre-fr-acc-003)). Las reglas `entryPointNaming` y `entryPointFolders` de `LayerNamingRules` aceptan el sufijo en la raíz del módulo, y `suffixPlacement` lo limita a `entrypoint` (muestras `valid/.../SalesWebFilter`, `webfilterinresponse` y `webfilteroutsidelayer`).

### 5. Verificación

- Gradle impide las dependencias entre subproyectos que la tabla de la sección 1 no permite.
- ArchUnit (`LayerNamingRules`, `ModuleBoundaryRules` y `TransactionRules`, en `app-service`) verifica los paquetes, los sufijos (también en los campos que guardan un colaborador), las reglas entre módulos, las bibliotecas por capa y la transacción. Como los ejemplos de esas pruebas viven en un solo conjunto de fuentes, `ModuleBoundaryRules` también repite la dirección de las capas.
- La cobertura de JaCoCo se mide con un reporte agregado en `app-service` (`jacoco-report-aggregation`), que incluye el código de producción de todos los subproyectos; el mínimo sigue siendo 80 % de líneas y ramas (`NFR-TST-001`).
- Checkstyle usa el mismo `config/checkstyle/checkstyle.xml` en todos los subproyectos (`NFR-MNT-001`).
- `.github/workflows/verify.yml` no cambia: `./gradlew build` en `backend/` construye y prueba todos los subproyectos (ADR-002).

## Alternativas consideradas

| Alternativa | Por qué no |
|---|---|
| Mantener la estructura de ADR-001 | Funciona, pero el responsable prefiere la del scaffold, que es la que se usa en su entorno profesional; además, solo ArchUnit vigilaba la dirección de las capas. |
| Usar el plugin `co.com.bancolombia.cleanArchitecture` | Trae generadores útiles, pero fija sus propias versiones de Gradle, Spring Boot y plantillas; se puede adoptar más adelante. |
| Solo carpetas en un proyecto Gradle | Menos archivos de build, pero la dirección de las capas solo se comprobaría con ArchUnit. |
| Conservar los puertos de entrada (`InPort`) | El scaffold no los tiene; el `Handler` llama al caso de uso. La frontera del módulo se mantiene con la regla de API pública de la sección 2. |
| Abrir la transacción en el `Handler` con `TransactionalOperator` | Dejaría el límite de la transacción en la infraestructura; con `@Transactional` en el caso de uso, `usecase` solo depende de `spring-tx`. |
| Paquetes del scaffold sin segmento de capa (`co.hielosgm.r2dbc`) | ArchUnit necesitaría una lista de tecnologías para saber la capa de cada clase. |
| Un `RouterRest` y un `Handler` para todo el backend | Mezclaría los módulos en una sola clase. |

## Consecuencias

**Positivas**

- La estructura coincide con la del scaffold de Bancolombia, conocida por el equipo.
- El compilador rechaza una dependencia prohibida entre capas antes de ejecutar las pruebas.
- Hay menos archivos por caso de uso: ya no hay una interfaz de entrada por cada uno.
- La cobertura sigue midiéndose sobre todo el código, sin exclusiones.

**Negativas y riesgos**

- Más archivos de build y un reporte de cobertura agregado.
- Sin puertos de entrada, otro módulo y el `Handler` dependen de la clase concreta del caso de uso; sus pruebas usan dobles de la clase (por ejemplo, con Mockito) en lugar de una interfaz.
- Las entidades del `model` de un módulo pueden aparecer en la API pública de otro; la regla `modulePublicApi` limita quién puede usarlas.
- Los planes ya ejecutados mencionan `port.in`, `InPort` y `controller`, y no se cambian, porque registran lo que se hizo entonces.

## Seguimiento

- Plan de la reorganización: [REFACTOR-backend-scaffold.md](../planes/REFACTOR-backend-scaffold.md).
- ADR-001 conserva la sección 1 (salvo la regla de `port.in`), la parte frontend de la sección 2 y las secciones 3 a 7.
- La guía senior, el glosario, `PROJECT_RULES.md`, las fichas `NFR-MNT-001` y `NFR-MNT-002` y el README del backend se actualizaron con este ADR.
