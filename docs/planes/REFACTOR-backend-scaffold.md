# Plan propuesto — Estructura del backend según el scaffold de Bancolombia

**Requisito:** [NFR-MNT-002](../requisitos/00-no-funcionales.md#nfr-mnt-002--módulos-con-límites-de-dominio-claros) (módulos y capas) y [NFR-MNT-001](../requisitos/00-no-funcionales.md#nfr-mnt-001--idioma-técnico-y-de-documentación) (sufijos por capa)  
**Parte:** backend  
**Fecha:** 2026-12-14  
**Estado:** propuesto; espera la aprobación del responsable.

## Objetivo

Reorganizar el backend con la estructura del [scaffold de Clean Architecture de Bancolombia](https://bancolombia.github.io/scaffold-clean-architecture/docs/intro): `domain` (modelo, gateways y casos de uso), `infrastructure` (adaptadores de salida y puntos de entrada) y `applications` (arranque y configuración). Las rutas HTTP se declaran con `RouterFunction` y las atiende un `Handler`. El cambio se hace ahora porque solo existen los módulos `idempotency` y `shared`; no agrega reglas de negocio ni cambia el comportamiento.

## Decisiones aprobadas (responsable, 2026-12-14)

| Tema | Decisión | Motivo |
|---|---|---|
| Proyecto | Gradle multimódulo real con las carpetas del scaffold, armado a mano y sin el plugin `co.com.bancolombia.cleanArchitecture`. | El compilador impide que `domain` dependa de `infrastructure`; se conserva el control de Spring Boot 4.2 y Java 25. |
| Módulos de negocio | Los módulos de ADR-001, sección 1 (`sales`, `finance`, …) pasan a ser subpaquetes dentro de cada capa (`model.sales`, `usecase.sales`). | Es la forma del scaffold; las reglas entre módulos (sin ciclos, solo API pública) se mantienen sobre esos subpaquetes. |
| Puertos de entrada | Se eliminan los `InPort`. El `Handler` llama directamente al `UseCase`, y la API pública de un módulo pasa a ser sus `UseCase`. | El scaffold no tiene puertos de entrada. |
| Transacción | `@Transactional` sigue en la clase de cada `UseCase`; `domain/usecase` solo depende de `spring-tx`. | Ya lo permite ADR-001; `TransactionRules` casi no cambia. |
| Nombres | `XxxRepository` o `XxxGateway` en `gateways`, `XxxAdapter` en `driven-adapters`, `XxxRouterRest` + `XxxHandler` con DTO `Request`/`Response` en `entry-points`. | Nombres del scaffold. |
| Documentación | ADR-003 nuevo que reemplaza la sección 2 (backend) de ADR-001; este plan registra la ejecución. | Un ADR aceptado no se edita para revertir su decisión. |

## Decisiones de detalle que propone este plan

Se aplican si el responsable no indica otra cosa al aprobar el plan.

| Tema | Propuesta | Motivo |
|---|---|---|
| Paquetes | `co.hielosgm.model.<module>`, `co.hielosgm.model.<module>.gateways`, `co.hielosgm.usecase.<module>`, `co.hielosgm.drivenadapter.<technology>.<module>`, `co.hielosgm.entrypoint.<technology>.<module>` y `co.hielosgm.config`. | El segundo segmento dice la capa, y así ArchUnit la reconoce sin una lista de tecnologías. El scaffold usa `co.com.bancolombia.r2dbc` o `.api` directamente, pero esa lista crecería con cada adaptador. |
| Nombre de cada router | `<Module>RouterRest` y `<Module>Handler` (por ejemplo `SalesRouterRest`), uno por módulo. | Dos clases `@Configuration` llamadas `RouterRest` en paquetes distintos chocan como beans de Spring con el mismo nombre. |
| Comandos y resultados | Los `Command`, `Query` y `Result` viven junto a su `UseCase`, en `usecase.<module>`. | Sin `port.in` necesitan otro lugar, y el `model` no debe conocer los datos de entrada de un caso de uso. |
| Método del caso de uso | Cada `UseCase` expone un único método público, `execute`. | Conserva la idea del cambio del 2026-12-09 ([plan](REFACTOR-backend-input-ports.md)): un caso de uso es una sola acción. |
| Registro de beans | `UseCasesConfig` en `app-service` registra como beans las clases `*UseCase` con `@ComponentScan` filtrado; los casos de uso ya no llevan `@Component`. | Es el mecanismo del scaffold, y deja en `usecase` solo la anotación de transacción. |
| `shared` | Pasa a `co.hielosgm.model.shared` (`Money`, `BusinessTime`, `EventTime`) y sigue dependiendo solo de Java. | Son tipos del modelo comunes. |
| `TimeConfiguration` y clase principal | Pasan a `applications/app-service`: `co.hielosgm.MainApplication` y `co.hielosgm.config.TimeConfiguration`. | Es la capa que arma la aplicación. |
| Migraciones Flyway y `application*.yml` | Pasan a `applications/app-service/src/main/resources`. | Se cargan al arrancar la aplicación. |
| `helpers` | No se crea hasta que haga falta. | No hay código que vaya ahí. |
| Pruebas transversales | Las pruebas de convenciones, BlockHound, arranque e integración de punta a punta (`IdempotencyTests`, `TransactionalConsistencyTests`) y sus fixtures pasan a `applications/app-service/src/test`, que tiene todos los módulos en el classpath. Las pruebas unitarias van al módulo de lo que prueban. | ArchUnit necesita ver todas las clases. |
| Cobertura | Un reporte agregado de JaCoCo (`jacoco-report-aggregation`) en `app-service` aplica el mínimo de 80 % a todo el código de producción. | `NFR-TST-001` mide todo el código, no cada módulo por separado. |
| Checkstyle | Se configura una vez en el `build.gradle.kts` raíz para todos los subproyectos, con el mismo `config/checkstyle/checkstyle.xml`. | Una sola regla de estilo. |
| CI | `verify.yml` sigue ejecutando `./gradlew build` en `backend/`; no cambia. | El build raíz construye todos los subproyectos. |
| Traslado | `git mv`, para conservar el historial. | |

## Estructura resultante

```text
backend/
├── settings.gradle.kts           incluye los subproyectos
├── build.gradle.kts              Java 25, Checkstyle y repositorios comunes
├── config/checkstyle/
├── gradle/coverage.gradle.kts
├── domain/
│   ├── model/                    co.hielosgm.model.<module>[.gateways], co.hielosgm.model.shared
│   └── usecase/                  co.hielosgm.usecase.<module>
├── infrastructure/
│   ├── driven-adapters/
│   │   ├── r2dbc-postgresql/     co.hielosgm.drivenadapter.r2dbc.<module>
│   │   └── request-fingerprint/  co.hielosgm.drivenadapter.fingerprint.<module>
│   └── entry-points/
│       └── reactive-web/         co.hielosgm.entrypoint.api.<module> (RouterRest + Handler)
└── applications/
    └── app-service/              MainApplication, config, application*.yml, db/migration
```

Dependencias entre subproyectos (las demás no compilan):

| Subproyecto | Depende de | Bibliotecas |
|---|---|---|
| `model` | — | Reactor (solo en `gateways`) |
| `usecase` | `model` | Reactor, `spring-tx` (solo `@Transactional`) |
| `r2dbc-postgresql`, `request-fingerprint` | `model` | Spring, R2DBC, Jackson |
| `reactive-web` | `model`, `usecase` | Spring WebFlux |
| `app-service` | todos | Spring Boot, Flyway |

El módulo `idempotency` queda así:

| Antes | Después |
|---|---|
| `idempotency/model/*` | `model/idempotency/*` |
| `idempotency/port/out/IdempotencyRecordRepositoryPort` | `model/idempotency/gateways/IdempotencyRecordRepository` |
| `idempotency/port/out/RequestFingerprintPort` | `model/idempotency/gateways/RequestFingerprintGateway` |
| `idempotency/port/in/ApplyIdempotencyInPort` | se elimina |
| `idempotency/port/in/ApplyIdempotencyCommand` | `usecase/idempotency/ApplyIdempotencyCommand` |
| `idempotency/usecase/ApplyIdempotencyUseCase` | `usecase/idempotency/ApplyIdempotencyUseCase` (sin `@Component`) |
| `idempotency/adapter/persistence/*` | `drivenadapter/r2dbc/idempotency/*` (`IdempotencyRecordR2dbcAdapter`, `IdempotencyRecordRow`) |
| `idempotency/adapter/fingerprint/JsonRequestFingerprintAdapter` | `drivenadapter/fingerprint/idempotency/JsonRequestFingerprintAdapter` |

## Reglas de arquitectura

`LayerNamingRules` y `ModuleBoundaryRules` se reescriben para la nueva estructura. La capa se lee del segundo segmento del paquete y el módulo de negocio del siguiente.

| Regla | Ahora |
|---|---|
| `layerPackages` | Toda clase vive en `model`, `usecase`, `drivenadapter.<technology>`, `entrypoint.<technology>` o `config`. |
| `knownModules` | El módulo de negocio está en la lista de ADR-001, sección 1. |
| `gatewaySuffix` | Toda interfaz de `model.<module>.gateways` termina en `Repository` o `Gateway`, y solo ahí. Reemplaza a `inPortSuffix` y `outPortSuffix`. |
| `useCaseNaming` | Las clases de `usecase` terminan en `UseCase`, `Command`, `Query` o `Result`; cada `UseCase` tiene un único método público `execute`. Reemplaza a `inPortSingleExecute` y `portDataSuffix`. |
| `adapterNaming` | Las implementaciones de un gateway terminan en `Adapter` y viven en `drivenadapter`; en `drivenadapter.r2dbc` solo hay `Adapter` y `Row`. |
| `entryPointNaming` | En `entrypoint` solo hay `RouterRest`, `Handler`, `Request` y `Response`; ya no hay `@RestController`. Reemplaza a `controllerNaming` y `controllerDataSuffix`. |
| `suffixPlacement`, `noServiceSuffix` | Se mantienen con los sufijos nuevos. |
| `modulePublicApi` | Desde otro módulo de negocio solo se usan sus `UseCase` con sus datos, y los tipos de su `model` que no son `gateways`, y solo desde `usecase` y `entrypoint`. `model.<module>` no usa el `model` de otro módulo, salvo `model.shared`. |
| `moduleCycles` | Sin ciclos entre módulos de negocio, sumando todas las capas. |
| `layerDependencies` | Repite la tabla de dependencias anterior entre capas, para los fixtures que viven en un solo source set. |
| `layerLibraries` | Las entidades del `model` y `model.shared` solo usan Java; los `gateways` además Reactor; `usecase` no usa WebFlux ni R2DBC. |
| `sharedIndependence` | `model.shared` no depende de ningún módulo de negocio. |

`TransactionRules` cambia de paquetes: la anotación va en las clases `*UseCase` de `usecase`, y `drivenadapter` y `entrypoint` no la usan.

## Tareas

1. [ ] Registrar este plan y obtener la aprobación.
2. [ ] Ejecutar `./gradlew clean build` antes del cambio y anotar el número de pruebas.
3. [ ] Escribir ADR-003 en estado propuesto y marcar la sección 2 (backend) de ADR-001 como reemplazada por él.
4. [ ] Crear `settings.gradle.kts`, el build raíz y los `build.gradle.kts` de cada subproyecto, con el reporte de cobertura agregado.
5. [ ] Mover el código de producción con `git mv` y renombrar puertos, adaptadores y paquetes según la tabla de `idempotency`.
6. [ ] Rehacer los fixtures (`conventionsfixture`, `modulesfixture`, `transactionrulesfixture`, `idempotencyfixture`, `transactionfixture`) con la nueva estructura y `RouterRest` + `Handler` en lugar de `@RestController`.
7. [ ] Escribir primero los casos de `LayerNamingRulesTests`, `ModuleBoundaryRulesTests` y `TransactionRulesTests` para las reglas nuevas y comprobar que fallan.
8. [ ] Cambiar las tres reglas hasta que pasen.
9. [ ] Ajustar las rutas relativas de las pruebas que leen archivos (`CoverageGateTests`, `LanguageAndStyleRulesTests`, `ContinuousVerificationRulesTests`, `DatabaseConfigurationTests`, contratos OpenAPI).
10. [ ] Actualizar la documentación: ADR README, guía senior, glosario, `PROJECT_RULES.md`, `00-no-funcionales.md` (`NFR-MNT-001` y `NFR-MNT-002`) y README del backend.
11. [ ] Ejecutar `./gradlew clean build` completo y registrar los resultados aquí.

## Pruebas

| Caso | Prueba |
|---|---|
| Módulo de ejemplo correcto con la nueva estructura | "NFR-MNT-001: a module that follows every layer naming rule passes" |
| Gateway sin `Repository` ni `Gateway`, o fuera de `gateways` | `gatewaySuffix` |
| `UseCase` con dos métodos públicos, o sin `execute` | `useCaseNaming` |
| `@RestController` en `entrypoint` | `entryPointNaming` |
| Clase en un paquete de capa desconocido | `layerPackages` |
| Caso de uso que usa el gateway de otro módulo | `modulePublicApi` |
| `model.sales` que usa `model.inventory` | `modulePublicApi` |
| Ciclo `usecase.sales` ↔ `usecase.inventory` | `moduleCycles` |
| Entidad del `model` con Spring o Reactor | `layerLibraries` |
| Caso de uso con WebFlux | `layerLibraries` |
| `UseCase` sin `@Transactional`, o adaptador con `@Transactional` | `TransactionRules` |
| Código de producción | "the production code of the backend follows every …" de cada regla |

Las pruebas de idempotencia y de consistencia transaccional se mantienen y deben seguir pasando sin cambiar lo que verifican.

## Riesgos y pendientes

- Es el cambio más grande del backend hasta ahora en número de archivos movidos; el historial se conserva con `git mv`.
- `CoverageGateTests` crea un proyecto Gradle de ejemplo para probar el umbral; con el reporte agregado puede necesitar otro script de ejemplo.
- Los planes ya ejecutados mencionan `port.in`, `InPort` y `controller`, y no se cambian, porque registran lo que se hizo entonces.
- El frontend no cambia.
