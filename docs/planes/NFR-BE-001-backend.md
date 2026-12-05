# Plan ejecutado — NFR-BE-001 · Creación del proyecto backend

**Requisito:** [NFR-BE-001](../requisitos/00-no-funcionales.md#nfr-be-001--creación-del-proyecto-backend)  
**Parte:** backend  
**Fecha:** 2026-12-05  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Proyecto en `backend/` con Java 25, Spring Boot 4.2.x, WebFlux y Gradle 9.1 o superior con su wrapper. Compila y prueba con un solo comando en un equipo limpio.

## Decisiones aprobadas antes de empezar

| Tema | Decisión | Motivo |
|---|---|---|
| Dependencia `NFR-MNT-001` | Se implementa `NFR-BE-001` primero y `NFR-MNT-001` (parte backend) justo después. | La revisión automática de nombres de `NFR-MNT-001` necesita que el proyecto backend exista. |
| Paquete raíz y `group` de Gradle | `co.hielosgm` | Ningún documento lo definía. |
| Lenguaje del script de Gradle | Kotlin DSL (`*.gradle.kts`) | Tipado y autocompletado en el IDE. |
| Descarga de Gradle | Gradle 9.9.3 desde services.gradle.org, con suma SHA-256 verificada, solo para generar el wrapper. | Gradle no estaba instalado en el equipo. |
| OpenAPI y ADR | No se requieren. | El stack ya está acordado en [PROJECT_RULES](../PROJECT_RULES.md) y no se expone ningún endpoint. |

## Versiones fijadas

| Componente | Versión |
|---|---|
| Java (toolchain) | 25 |
| Spring Boot | 4.2.0 |
| Plugin `io.spring.dependency-management` | 1.1.7 |
| Gradle (wrapper) | 9.9.3 |
| BlockHound y `blockhound-junit-platform` (solo pruebas) | 1.0.19.RELEASE |

## Pasos ejecutados

1. Se leyeron `PROJECT_RULES.md`, la ficha del requisito y las secciones relacionadas de `SPEC.md`, `MODELO-DOMINIO.md` y `MODELO-LOGICO.md`.
2. Se revisó la dependencia `NFR-MNT-001` y se pidió una decisión (ver tabla anterior).
3. Se crearon `settings.gradle.kts`, `build.gradle.kts` y `.gitignore` en `backend/`, y se generó el wrapper de Gradle 9.9.3 con verificación de la suma SHA-256.
4. Se escribieron las pruebas antes que la aplicación y se comprobó que fallaban:
   - Sin `HielosGmApplication`, la compilación de las pruebas falló.
   - Sin el listener de BlockHound, las dos pruebas de llamadas bloqueantes fallaron (8 pruebas, 2 fallidas).
5. Se creó `HielosGmApplication` y `application.yml` con `web-application-type: reactive`.
6. Se ejecutó `./gradlew clean build`: compilación correcta y 8 de 8 pruebas aprobadas.
7. Se creó el `README.md` de la raíz y se marcó `[x] hecho` en la parte backend de la ficha.

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `backend/settings.gradle.kts` | Nuevo |
| `backend/build.gradle.kts` | Nuevo |
| `backend/gradlew`, `backend/gradlew.bat`, `backend/gradle/wrapper/*` | Nuevos (wrapper) |
| `backend/.gitignore` | Nuevo |
| `backend/src/main/java/co/hielosgm/HielosGmApplication.java` | Nuevo |
| `backend/src/main/resources/application.yml` | Nuevo |
| `backend/src/test/java/co/hielosgm/BackendStartupTests.java` | Nuevo |
| `backend/src/test/java/co/hielosgm/BlockingCallDetectionTests.java` | Nuevo |
| `README.md` | Nuevo |
| `docs/requisitos/00-no-funcionales.md` | Parte backend de `NFR-BE-001` marcada `[x] hecho` |

## Criterio de aceptación y pruebas

| Criterio | Prueba |
|---|---|
| Java 25 | `BackendStartupTests.runsOnJava25` |
| Spring Boot con WebFlux reactivo | `BackendStartupTests.startsAsReactiveWebApplication`, `embeddedServerAnswersRequests` (404 en una ruta inexistente), `servletStackIsAbsent` |
| Sin llamadas bloqueantes en flujos reactivos | `BlockingCallDetectionTests`: bloqueo en hilo no bloqueante y en `parallel` (error), flujo sin bloqueos (correcto), bloqueo en `boundedElastic` (límite permitido) |
| Gradle 9.1 o superior con wrapper y un solo comando | `./gradlew build` con el wrapper 9.9.3; sin prueba automática propia |

BlockHound se instala en todas las ejecuciones de pruebas mediante `blockhound-junit-platform`, de modo que cualquier prueba futura falla si bloquea un hilo no bloqueante.

## Resultados

- `./gradlew clean build`: BUILD SUCCESSFUL; 8 pruebas, 0 fallos, 0 omitidas.
- Cobertura medida con JaCoCo aplicado temporalmente, sin agregarlo al proyecto: 1 de 3 líneas y 0 ramas. Las líneas sin cubrir son el método `main()`. No hay lógica de negocio, por lo que el 100 % aún no aplica; el umbral se configura en `NFR-TST-001`.

## Riesgos y pendientes

- En Windows, si `TEMP` tiene espacios o un nombre corto con `~`, Gradle falla con `Unable to establish loopback connection`. Se resuelve apuntando `TEMP` y `TMP` a una carpeta sin espacios; está documentado en el [README](../../README.md).
- BlockHound 1.0.19 funciona en Java 25, pero muestra avisos de opciones obsoletas de la JVM y podría romperse en un JDK futuro.
- No se verificó en un equipo limpio distinto al del desarrollador.
- Siguientes requisitos: `NFR-MNT-001` (parte backend) y `NFR-TST-001`.
- Fuera de alcance: falta `docs/adr/`, falta el `.gitignore` de la raíz que menciona PROJECT_RULES y la carpeta no es un repositorio git.
