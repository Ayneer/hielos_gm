# Plan ejecutado — NFR-TST-001 · Pruebas del backend

**Requisito:** [NFR-TST-001](../requisitos/00-no-funcionales.md#nfr-tst-001--pruebas-del-backend)  
**Parte:** backend  
**Fecha:** 2026-12-07  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Pruebas unitarias y de integración; al menos 80 % de líneas y ramas de todo el código del backend, con el 100 % como meta. Cada criterio de aceptación tiene al menos una prueba.

Parte backend: JUnit, `StepVerifier` y `WebTestClient`; reporte de cobertura que falla por debajo de 80 %. Pruebas: el propio reporte de cobertura.

## Cambio de regla aprobado antes de empezar

El 2026-12-07 el responsable del proyecto cambió la regla de cobertura: el mínimo pasa de 100 % de la lógica de negocio a **80 % de líneas y ramas de todo el proyecto**, y el 100 % queda como meta. Se ajustan en el mismo cambio la ficha de `NFR-TST-001`, `NFR-TST-002` y `NFR-TST-003`, el [README de requisitos](../requisitos/README.md), [PROJECT_RULES](../PROJECT_RULES.md), [MODELO-REQ](../MODELO-REQ.md), [ADR-001](../adr/ADR-001-arquitectura-base.md), el glosario y la guía senior. La parte frontend de la regla se configura en `NFR-TST-002`.

## Decisiones aprobadas

| Tema | Decisión | Motivo |
|---|---|---|
| Herramienta de cobertura | JaCoCo 0.8.16, la última versión, compatible con Java 25. | Plugin estándar de Gradle; reporte HTML y XML. |
| Alcance de la cobertura | Todo el código de producción del backend (`src/main/java`), sin exclusiones por clase ni anotaciones. | Cambio de regla: la cobertura aplica a todo el proyecto. |
| Umbral | El build falla si las líneas o las ramas quedan por debajo de 80 %. Si quedan por debajo de 100 %, el build pasa, pero muestra una advertencia con los porcentajes. | 80 % mínimo; 100 % como meta. |
| Dónde vive la regla | En un solo archivo, `backend/gradle/coverage.gradle.kts`, aplicado por el build. | La prueba de la regla usa el mismo archivo y no una copia. |
| Prueba de la regla | `CoverageGateTests` construye, con el wrapper de Gradle del proyecto y en otro proceso, un proyecto de ejemplo (`src/test/resources/nfr-tst-001/coverage-fixture`) que aplica el mismo archivo, y comprueba que falla por debajo de 80 % en líneas y en ramas, que pasa justo en 80 % y que pasa sin advertencia en 100 %. | El criterio pide un reporte que falle; hay que demostrar que falla. |
| Trazabilidad | `TestTraceabilityRules` (ArchUnit) rechaza todo método de prueba cuyo nombre visible no empiece con el ID de un requisito que exista en `docs/requisitos/`, por ejemplo `NFR-TST-001: ...`. | Cada criterio de aceptación tiene al menos una prueba identificada con su ID. |
| Ejemplos de trazabilidad | Viven en `src/test/java/traceabilityfixture` y la tarea `test` los excluye, para que JUnit no los ejecute como pruebas reales. | Son datos de entrada de la regla, no pruebas. |
| Método `main` | Se cubre con una prueba que arranca la aplicación por `main` y la cierra. | Con la cobertura sobre todo el proyecto, `main()` sin probar deja el backend en 33 % de líneas. |
| Pruebas con base de datos | Se dejan para el primer requisito con persistencia (`NFR-DATA-002`). Hoy no hay R2DBC ni tablas. ADR-001 ya fija Testcontainers con PostgreSQL. | Montar Testcontainers sin nada que probar sería código muerto. |
| Unitarias e integración | En la misma tarea `test`. JUnit, `StepVerifier` y `WebTestClient` ya están en el build. | No hace falta separarlas para cumplir el criterio. |
| OpenAPI y ADR | No hay endpoints; no se necesita OpenAPI. ADR-001 se actualiza solo por el cambio de regla de cobertura. | — |

## Tareas

1. Registrar este plan.
2. Ajustar los documentos de la regla de cobertura (80 % mínimo, 100 % como meta, todo el proyecto).
3. Escribir primero `CoverageGateTests`, el proyecto de ejemplo, `TestTraceabilityRulesTests`, sus ejemplos y la prueba de `main`, y comprobar que fallan.
4. Implementar `backend/gradle/coverage.gradle.kts`, aplicarlo en `build.gradle.kts` e implementar `TestTraceabilityRules`.
5. Ejecutar `./gradlew clean build` completo.
6. Actualizar el README, el glosario técnico, la guía senior y la ficha (`[x] hecho` solo si todo pasa).
7. Completar este plan con los resultados reales.

## Pasos ejecutados

1. Se leyeron `PROJECT_RULES.md`, la ficha, ADR-001, el README de requisitos, la guía senior, el glosario, los planes de `NFR-BE-001` y `NFR-MNT-002` y el código del backend. La dependencia `NFR-BE-001` está terminada.
2. Se ajustaron los documentos de la regla de cobertura según el cambio aprobado.
3. Se escribieron primero `CoverageGateTests`, el proyecto de ejemplo, `TestTraceabilityRulesTests` con sus ejemplos y `ApplicationMainTests`, con `TestTraceabilityRules` y `coverage.gradle.kts` vacíos. 14 de 74 pruebas fallaron: las 5 de `CoverageGateTests`, 7 de 9 de `TestTraceabilityRulesTests` (las 2 que pasaron solo comprueban que no haya violaciones), 1 de Checkstyle por una línea larga y `ApplicationMainTests`.
4. Ajustes encontrados al implementar:
   - Gradle TestKit (`gradleTestKit()`) trae su propio enlace de SLF4J y rompía el arranque de Spring Boot en las demás pruebas (`LoggerFactory is not a Logback LoggerContext`). Se reemplazó por el wrapper de Gradle en otro proceso, sin dependencias nuevas.
   - La propiedad `context.initializer.classes` no permitía capturar el contexto que arranca `main`; se usó `SpringApplication.withHook`, la vía pública de Spring Boot.
5. Se implementaron `coverage.gradle.kts` y `TestTraceabilityRules`, y se aplicó la regla en `build.gradle.kts`.
6. Se comprobó la regla en el build real: ejecutando solo `BlockingCallDetectionTests`, la verificación falla con `lines covered ratio is 0.00, but expected minimum is 0.80`.
7. Se ejecutó el build completo.

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `backend/build.gradle.kts` | Aplica `gradle/coverage.gradle.kts`; la tarea `test` excluye `traceabilityfixture` |
| `backend/gradle/coverage.gradle.kts` | Nuevo: JaCoCo 0.8.16, reporte HTML y XML, mínimo 80 % de líneas y ramas, resumen y advertencia por debajo de 100 % |
| `backend/src/test/java/co/hielosgm/ApplicationMainTests.java` | Nuevo |
| `backend/src/test/java/co/hielosgm/conventions/CoverageGateTests.java` | Nuevo |
| `backend/src/test/java/co/hielosgm/conventions/TestTraceabilityRules.java` | Nuevo (reglas de ArchUnit) |
| `backend/src/test/java/co/hielosgm/conventions/TestTraceabilityRulesTests.java` | Nuevo |
| `backend/src/test/java/traceabilityfixture/**` | Nuevos (un ejemplo válido y 6 incorrectos) |
| `backend/src/test/resources/nfr-tst-001/coverage-fixture/**` | Nuevo proyecto de ejemplo (3 clases y 4 escenarios de pruebas) |
| `README.md` | Sección "Pruebas y cobertura" y JaCoCo en la tabla de versiones |
| `docs/GLOSARIO-TECNICO.md` | Nuevos: cobertura de líneas, cobertura de ramas, display name, script de Gradle, trazabilidad, umbral de cobertura; actualizados: cobertura, JaCoCo |
| `docs/GUIA-SENIOR.md` | Tema 5.4 reescrito; temas 1.x sin la exigencia de 100 % |
| `docs/requisitos/00-no-funcionales.md` | Regla de cobertura en `NFR-TST-001`, `002` y `003`; `[x] hecho` en la parte backend de `NFR-TST-001` |
| `docs/requisitos/README.md`, `docs/PROJECT_RULES.md`, `docs/MODELO-REQ.md` | Regla de cobertura |
| `docs/adr/ADR-001-arquitectura-base.md` | Regla de cobertura y línea de cambios |
| `docs/planes/NFR-TST-001-backend.md` | Este plan |

## Criterio de aceptación y pruebas

| Criterio | Prueba |
|---|---|
| Pruebas unitarias y de integración con JUnit, `StepVerifier` y `WebTestClient` | `BlockingCallDetectionTests` (unitarias con `StepVerifier`), `BackendStartupTests` y `ApplicationMainTests` (integración con la aplicación arrancada y `WebTestClient`) |
| El reporte falla por debajo de 80 % de líneas | `CoverageGateTests.lineCoverageBelowMinimumFails` (73 %) |
| El reporte falla por debajo de 80 % de ramas | `CoverageGateTests.branchCoverageBelowMinimumFails` (78 %) |
| 80 % justo pasa, con advertencia por estar bajo la meta | `CoverageGateTests.coverageAtMinimumPassesWithWarning` |
| 100 % pasa sin advertencia | `CoverageGateTests.fullCoveragePasses` |
| Todo el código se mide, sin exclusiones | `CoverageGateTests.realBuildAppliesCoverageRule` |
| El backend cumple el mínimo | `jacocoTestCoverageVerification` dentro de `./gradlew build`: 3 de 3 líneas (100 %), sin ramas |
| Cada prueba está identificada con su requisito | `TestTraceabilityRulesTests.invalidSampleIsRejected` (`missingdisplayname`, `noid`, `lowercaseid`, `parameterizedwithoutid`, `unknownid`, `secondidunknown`), `validSamplePasses`, `requirementIdsAreReadFromDocs` y `backendTestsPass` |

## Resultados

En una copia del repositorio con OpenJDK 25.0.5.1 en Linux:

- `./gradlew clean build`: BUILD SUCCESSFUL en 1 min 19 s; `checkstyleMain` y `checkstyleTest` sin violaciones; 74 pruebas, 0 fallos, 0 omitidas (`ApplicationMainTests` 1, `BackendStartupTests` 4, `BlockingCallDetectionTests` 4, `CoverageGateTests` 5, `LanguageAndStyleRulesTests` 15, `LayerNamingRulesTests` 17, `ModuleBoundaryRulesTests` 19, `TestTraceabilityRulesTests` 9).
- Cobertura: `Coverage: lines 100.0 %, branches none (minimum 80 %, target 100 %)`. Líneas 3 de 3; no hay ramas. `CoverageGateTests` tarda unos 45 s.
- En el equipo del desarrollador (Windows, `TEMP` y `TMP` en `C:\Temp`), `.\gradlew.bat clean build`: BUILD SUCCESSFUL en 1 min 1 s; 74 pruebas, 0 fallos, 0 omitidas; la misma línea de cobertura. `CoverageGateTests` tardó 32,5 s ejecutando `gradlew.bat` en otro proceso.

## Riesgos y pendientes

- `CoverageGateTests` ejecuta `gradlew.bat` en Windows y `gradlew` en Linux o macOS; se probó en ambos, pero no en macOS. La primera ejecución necesita conexión para descargar JUnit en el proyecto de ejemplo.
- La trazabilidad comprueba que cada prueba nombre un requisito que existe, no que cada criterio de aceptación tenga una prueba. Eso sigue en la tabla de cada plan.
- Las pruebas con base de datos (Testcontainers) quedan para `NFR-DATA-002`.
- La parte frontend de la nueva regla (80 % de todo el código) se configura en `NFR-TST-002`.
- La skill `implementar-requisito` todavía dice "100 % de líneas y ramas en la lógica de negocio"; conviene actualizarla.
