# Plan ejecutado — NFR-DATA-005 · Fechas de negocio en `America/Bogota`

**Requisito:** [NFR-DATA-005](../requisitos/00-no-funcionales.md#nfr-data-005--fechas-de-negocio-en-americabogota)  
**Parte:** backend  
**Fecha:** 2026-12-07  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Se conservan fecha efectiva y fecha de captura; los límites de día respetan la zona del negocio.

Parte backend: reloj y zona horaria inyectables. Pruebas: casos cercanos a medianoche.

## Alcance aprobado

1. `co.hielosgm.shared.BusinessTime`: recibe un `java.time.Clock` y usa la zona fija `America/Bogota`. Da el instante actual, la fecha de negocio de hoy y de cualquier instante, y el inicio y el fin (exclusivo) de un día de negocio. Solo depende de Java, como exige la regla del módulo `shared` ([ADR-001, sección 2](../adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture)).
2. `co.hielosgm.shared.EventTime`: guarda juntas la fecha efectiva (`effectiveAt`) y la de captura (`recordedAt`). `BusinessTime.capture(effectiveAt)` lo crea con `recordedAt` tomado del reloj.
3. `co.hielosgm.TimeConfiguration`, junto a `HielosGmApplication`: registra en Spring el `Clock` del sistema y `BusinessTime`. No va en `shared` porque `shared` no puede usar Spring. Las pruebas usan `Clock.fixed`.
4. Los esquemas `BusinessDate` e `Instant` en el contrato [OpenAPI](../openapi/hielos-gm.yaml), compartidos con la parte frontend.

La parte frontend tiene su propio plan: [NFR-DATA-005, frontend](NFR-DATA-005-frontend.md).

Fuera de alcance: las columnas `timestamptz` y `date`, que llegan con la primera migración (PostgreSQL, R2DBC y Flyway llegan con [FR-ACC-009](../requisitos/01-acceso-sedes.md#fr-acc-009--administrador-inicial)); los `ClockPort` de cada módulo, que se crean con el primer caso de uso que los necesite.

## Decisiones aprobadas

| Tema | Decisión | Motivo |
|---|---|---|
| Zona | Fija, `America/Bogota`, en una sola constante (`BusinessTime.ZONE`). | SPEC y ADR-001 la fijan; la organización no tiene zona configurable. |
| Reloj | `java.time.Clock` inyectado; en producción, `Clock.systemUTC()`. | La zona del negocio la aplica `BusinessTime`, no el reloj ni la zona por defecto de la JVM. |
| Fin de día | `endOfDay(fecha)` es exclusivo: el inicio del día siguiente. | Evita perder el último instante del día al comparar rangos. |
| Fechas efectivas futuras o retroactivas | Ninguna regla aquí: `EventTime` solo guarda las dos fechas. | Cada requisito decide (migración, pedidos programados). |
| Formato API | `BusinessDate`: `AAAA-MM-DD`, interpretada en `America/Bogota`. `Instant`: ISO 8601 con desfase obligatorio (`Z` o `±hh:mm`); las respuestas salen con `-05:00`. | [ADR-001, sección 3](../adr/ADR-001-arquitectura-base.md#3-comunicación-frontendbackend). |
| Errores | Los nulos lanzan `IllegalArgumentException`, como `Money`. | Un solo tipo de error de entrada. |

## Tareas

1. [x] Registrar este plan.
2. [x] Escribir primero `BusinessTimeTests`, `EventTimeTests` y `TimeConfigurationTests`, y verlas fallar.
3. [x] Implementar `BusinessTime`, `EventTime` y `TimeConfiguration`.
4. [x] Agregar los esquemas `BusinessDate` e `Instant` a OpenAPI, con prueba que lea el YAML.
5. [x] Actualizar ficha, ADR-001, glosario, guía senior y README del backend.
6. [x] Ejecutar `./gradlew clean build` completo.

## Pasos ejecutados

1. Se escribieron primero `BusinessTimeTests`, `EventTimeTests` y `TimeConfigurationTests`; no compilaban porque las clases no existían.
2. Se implementaron `BusinessTime`, `EventTime` y `TimeConfiguration`. Pasaron todas salvo las 2 pruebas del contrato, que fallaron porque los esquemas aún no existían.
3. Se agregaron `BusinessDate` e `Instant` a OpenAPI; las 40 pruebas nuevas pasaron.
4. Además de lo planeado, `BusinessTime` lee y escribe los formatos de la API (`parseInstant`, `parseDate`, `toApiString`), para que el contrato se pruebe contra el código.

## Criterio de aceptación → pruebas

| Criterio | Prueba |
|---|---|
| Se conservan fecha efectiva y fecha de captura | `BusinessTimeTests`: "capture keeps a retroactive effective instant and records the clock instant"; `EventTimeTests`: las 3 pruebas |
| Los límites de día respetan la zona del negocio | `BusinessTimeTests`: "the business date of an instant changes at midnight in Bogota, not in UTC" (medianoche, fin de mes, fin de año, 29 de febrero), "a business day starts at 00:00 in Bogota…", "the last instant before midnight belongs to the day…" |
| Reloj y zona horaria inyectables | `BusinessTimeTests`: "now and today come from the injected clock", "today ignores the zone of the injected clock", "the result does not depend on the default zone of the JVM"; `TimeConfigurationTests` |
| Formato de la API | `BusinessTimeTests`: lectura y escritura de instantes y fechas, rechazo sin desfase, y las 2 pruebas del contrato OpenAPI |

## Resultados

En el equipo del desarrollador (Windows), desde `backend/`, `./gradlew clean build` con `TEMP` y `TMP` sin espacios dio `BUILD SUCCESSFUL`: Checkstyle, ArchUnit y 197 pruebas sin fallos, con cobertura de JaCoCo de 100 % en líneas (84) y ramas (26).

## Pendientes anotados

- Qué hora se guarda en `effectiveAt` cuando la pantalla captura solo el día de un movimiento retroactivo: se decide en los requisitos de migración (`FR-MIG`).
- Qué día empieza la semana en los informes: se decide en `FR-REP`.

## Commit sugerido

```
git commit -m "feat(NFR-DATA-005): add business time in America/Bogota"
```
