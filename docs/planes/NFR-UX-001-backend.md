# Plan ejecutado — NFR-UX-001 · Interfaz en español y conceptos separados

**Requisito:** [NFR-UX-001](../requisitos/00-no-funcionales.md#nfr-ux-001--interfaz-en-español-y-conceptos-separados)  
**Parte:** backend  
**Fecha:** 2026-12-14  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Interfaz, mensajes y comprobantes en español, distinguiendo ventas, cobros, caja, créditos y utilidad.

Parte backend: errores con código estable que la interfaz traduce. Pruebas: códigos de error.

## Dependencias

- [NFR-MNT-001](../requisitos/00-no-funcionales.md#nfr-mnt-001--idioma-técnico-y-de-documentación), backend: hecho. Los códigos se escriben en inglés y los textos para el usuario en español.
- Todavía no hay endpoints funcionales. Este requisito deja la base que cumplirán los futuros endpoints, como se hizo con `NFR-SEC-001` frontend.

## Decisiones aprobadas (responsable, 2026-12-14)

| Tema | Decisión | Motivo |
|---|---|---|
| Formato | Toda respuesta de error usa Problem Details (RFC 9457, `application/problem+json`): `type`, `title`, `status`, `detail`, `instance` y la extensión `code`. `title` y `detail` van en español y nunca llevan el mensaje interno de la excepción. | Es el estándar que Spring ya trae (`ProblemDetail`); el frontend traduce por `code` y el texto en español queda como respaldo. |
| Códigos iniciales | `INVALID_REQUEST` (400), `RESOURCE_NOT_FOUND` (404), `IDEMPOTENCY_KEY_REUSED` (409), `CONCURRENT_MODIFICATION` (409) e `INTERNAL_ERROR` (500). | Cubren los errores que ya existen; hoy la clave reutilizada y el conflicto de versión responden 500. |
| Dominio | `ErrorCode` (enum) y la excepción base `BusinessRuleException` en `model.shared`, solo Java. `IdempotencyKeyReusedException` hereda de ella. Cada regla de negocio que traigan los funcionales agrega su código. | El código es parte del contrato y nace donde se rompe la regla; el dominio no conoce HTTP. |
| Traductor | Un `WebExceptionHandler` global, `ApiErrorHandler`, en `entrypoint.api.shared` (subproyecto `reactive-web`), con la tabla código → estado HTTP y texto en español. Un error inesperado se escribe en el log y responde `INTERNAL_ERROR`. | El estado HTTP y los textos son asunto de la API, no del dominio. |
| `shared` por capa | Cada capa puede tener su `shared` (`model.shared`, `usecase.shared`, `drivenadapter.<tech>.shared`, `entrypoint.<tech>.shared`) para reutilizar piezas dentro de esa capa. Sigue la dirección de las capas y nunca usa un módulo de negocio. Sus clases no están obligadas a los sufijos de la capa (`UseCase`, `Handler`, …), pero sí a no usar los sufijos de otra capa. Se registra en ADR-005. | Lo pidió el responsable: reutilizar componentes y funciones dentro de cada capa sin crear ciclos entre módulos. |
| Evento de auditoría inválido (pendiente de `NFR-SEC-004`) | Sigue siendo 500, ahora como `INTERNAL_ERROR` con texto en español y sin detalle interno. El motivo de una corrección lo valida antes el caso de uso funcional con su propio código. | Lo arma el propio caso de uso: es un error de programación, no un dato que el usuario pueda corregir. |

Fuera de alcance: errores por campo y textos de cada concepto (ventas, cobros, caja, créditos y utilidad), que llegan con sus endpoints y pantallas funcionales; la parte frontend de este requisito.

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama local `feat/NFR-UX-001-backend` desde `main`.
3. [x] Escribir primero las pruebas y comprobar que fallan: `shared` por capa en `ModuleBoundaryRulesTests` y `LayerNamingRulesTests`, `ErrorCodeTests`, `BusinessRuleExceptionTests`, `ApiErrorHandlerTests` y `ApiErrorTests` (integración en `app-service`).
4. [x] Ajustar `ModuleBoundaryRules` y `LayerNamingRules`; implementar `ErrorCode`, `BusinessRuleException` y `ApiErrorHandler`, y hacer que `IdempotencyKeyReusedException` herede de `BusinessRuleException`.
5. [x] Escribir ADR-005 y actualizar el índice de ADR, ADR-001 (sección 3), ADR-004, OpenAPI, el glosario, la guía senior, el README del backend y la ficha.
6. [x] Ejecutar `./gradlew clean build` completo.

## Diseño

```text
domain/model/.../model/shared/
├── ErrorCode.java                 códigos estables en inglés (UPPER_SNAKE)
└── BusinessRuleException.java     base de los errores de negocio; lleva su ErrorCode
domain/model/.../model/idempotency/
└── IdempotencyKeyReusedException.java  hereda de BusinessRuleException (IDEMPOTENCY_KEY_REUSED)
infrastructure/entry-points/reactive-web/.../entrypoint/api/shared/
└── ApiErrorHandler.java           WebExceptionHandler: excepción → código → estado y texto en español
```

Traducción:

| Error | Código | Estado |
|---|---|---|
| `ServerWebInputException` (encabezado faltante, UUID inválido, cuerpo mal formado) | `INVALID_REQUEST` | 400 |
| `ResponseStatusException` con 404 (ruta inexistente) | `RESOURCE_NOT_FOUND` | 404 |
| `IdempotencyKeyReusedException` | `IDEMPOTENCY_KEY_REUSED` | 409 |
| `OptimisticLockingFailureException` | `CONCURRENT_MODIFICATION` | 409 |
| `ResponseStatusException` con otro 4xx (por ejemplo 405 o 415) | `INVALID_REQUEST` | el mismo 4xx |
| Cualquier otro error, incluido un evento de auditoría inválido y un 5xx de WebFlux | `INTERNAL_ERROR` | 500 |

## Pasos ejecutados

1. Desde la carpeta local no se llega a GitHub (el proxy rechaza `git fetch`). `origin/main` (`c153f0d`, merge del PR #17) se revisó desde la nube: su contenido es idéntico a `edef360`, que ya estaba en la carpeta local, así que `feat/NFR-UX-001-backend` se creó desde `edef360`. El `main` local queda por actualizar con `git pull`.
2. El build y las pruebas se ejecutaron en un contenedor Linux con Java 25 (OpenJDK 25) y Docker, sobre una copia de la misma rama; los archivos se copiaron después a la carpeta local. El build de partida estaba en verde.
3. Se escribieron primero las pruebas y los ejemplos de `shared`, con clases de relleno de firmas definitivas (`ErrorCode` sin contrato en OpenAPI, `BusinessRuleException` sin validar el código, `IdempotencyKeyReusedException` con un código equivocado y `ApiErrorHandler` que devolvía el error sin traducir). `./gradlew test --continue`: **39 fallos** esperados (24 de `ApiErrorHandlerTests`, 4 de `ApiErrorTests`, 5 de `ModuleBoundaryRulesTests`, 2 de `LayerNamingRulesTests`, 3 del modelo y 1 de Checkstyle por una línea de 124 caracteres en `IdempotencyKeyReusedException`, que se corrigió).
4. Se ajustaron `ModuleBoundaryRules` y `LayerNamingRules` y se implementaron `ErrorCode`, `BusinessRuleException`, `ApiErrorHandler` y los esquemas de OpenAPI. Todo pasó.
5. La primera versión de `ApiErrorHandler` escribía con `ServerResponse.writeTo`, que pide un contexto con `viewResolvers()` que nunca se usaba (una línea sin cubrir). Se cambió por el `HttpMessageWriter` de JSON de la aplicación, sin código muerto.
6. `./gradlew clean build` completo, en verde.

## Decisiones tomadas durante la ejecución

Ninguna cambia una regla del negocio. Quedan para la revisión del responsable:

| Tema | Decisión | Motivo |
|---|---|---|
| Otros 4xx de WebFlux | 405, 415 y demás 4xx responden `INVALID_REQUEST` con su propio estado. | Son solicitudes mal formadas para la ruta; no hace falta un código por cada estado. |
| 5xx de WebFlux | Responden `INTERNAL_ERROR` con 500. | Ninguno lo causa el usuario. |
| Textos | Título y detalle en español por código, en `ApiErrorHandler`. El de `INTERNAL_ERROR` no promete que no se guardó nada, porque un error después de confirmar la transacción también llega ahí. | La interfaz tiene la última palabra en la parte frontend. |
| Log | `INTERNAL_ERROR` en nivel `ERROR` con la traza; los demás en `DEBUG`. | Un error del usuario no es una falla del sistema. |
| Regla de nombres en `shared` | Sus clases no necesitan el sufijo de la capa, pero si una se llama `UseCase` sigue necesitando un único `execute`, y ninguna puede llevar el sufijo de otra capa. | Concreta "reutilizar componentes y funciones" sin abrir una puerta a casos de uso sin módulo. |
| Ejemplo `sharedoutsidemodel` | Se quitó de `ModuleBoundaryRulesTests`: lo que rechazaba (un `shared` en `usecase`) ahora está permitido. Lo reemplazan `sharedlayerdirection`, `usecasesharedtomodule` y `entrypointsharedtomodule`. | La regla cambió por decisión aprobada; no se debilitó la prueba. |
| `spring-tx` en `reactive-web` | Se agregó para reconocer `OptimisticLockingFailureException`. | Es donde vive esa excepción; el dominio no la conoce. |

## Archivos creados o modificados

```text
backend/domain/model/src/main/java/co/hielosgm/model/shared/ErrorCode.java                    nuevo
backend/domain/model/src/main/java/co/hielosgm/model/shared/BusinessRuleException.java        nuevo
backend/domain/model/src/main/java/co/hielosgm/model/idempotency/IdempotencyKeyReusedException.java
backend/domain/model/src/test/java/co/hielosgm/model/shared/ErrorCodeTests.java                nuevo
backend/domain/model/src/test/java/co/hielosgm/model/shared/BusinessRuleExceptionTests.java    nuevo
backend/domain/model/src/test/java/co/hielosgm/model/idempotency/IdempotencyKeyReusedExceptionTests.java  nuevo
backend/infrastructure/entry-points/reactive-web/build.gradle.kts
backend/infrastructure/entry-points/reactive-web/src/main/java/co/hielosgm/entrypoint/api/shared/ApiErrorHandler.java  nuevo
backend/infrastructure/entry-points/reactive-web/src/test/java/co/hielosgm/entrypoint/api/shared/ApiErrorHandlerTests.java  nuevo
backend/applications/app-service/src/test/java/co/hielosgm/ApiErrorTests.java                 nuevo
backend/applications/app-service/src/test/java/co/hielosgm/conventions/ModuleBoundaryRules.java
backend/applications/app-service/src/test/java/co/hielosgm/conventions/ModuleBoundaryRulesTests.java
backend/applications/app-service/src/test/java/co/hielosgm/conventions/LayerNamingRules.java
backend/applications/app-service/src/test/java/co/hielosgm/conventions/LayerNamingRulesTests.java
backend/applications/app-service/src/test/java/modulesfixture/valid/...                        shared de usecase y entrypoint
backend/applications/app-service/src/test/java/modulesfixture/invalid/sharedlayerdirection/    nuevo
backend/applications/app-service/src/test/java/modulesfixture/invalid/usecasesharedtomodule/   nuevo
backend/applications/app-service/src/test/java/modulesfixture/invalid/entrypointsharedtomodule/ nuevo
backend/applications/app-service/src/test/java/modulesfixture/invalid/sharedoutsidemodel/      eliminado
backend/applications/app-service/src/test/java/conventionsfixture/valid/...                    shared de usecase, entrypoint y r2dbc
backend/applications/app-service/src/test/java/conventionsfixture/invalid/sharedwithforeignsuffix/     nuevo
backend/applications/app-service/src/test/java/conventionsfixture/invalid/sharedusecasewithtwomethods/ nuevo
backend/README.md
docs/adr/ADR-005-errores-api-y-shared-por-capa.md                                              nuevo
docs/adr/README.md
docs/adr/ADR-001-arquitectura-base.md
docs/adr/ADR-004-estructura-scaffold-backend.md
docs/openapi/hielos-gm.yaml
docs/GLOSARIO-TECNICO.md
docs/GUIA-SENIOR.md
docs/requisitos/00-no-funcionales.md
docs/planes/NFR-UX-001-backend.md                                                               nuevo
```

## Resultado

`./gradlew clean build` (Java 25, Docker): **BUILD SUCCESSFUL**, 371 pruebas aprobadas y ninguna fallida (`app-service` 185, `model` 139, `reactive-web` 25, `usecase` 12, `password-hasher` 7, `request-fingerprint` 3). Checkstyle sin violaciones. Cobertura agregada de JaCoCo: **100 %** de líneas (318/318) y de ramas (124/124).

## Criterio de aceptación → pruebas

| Criterio (parte backend) | Prueba |
|---|---|
| Los errores llevan un código estable en inglés | `ErrorCodeTests.codesAreUpperSnakeCase`, `ErrorCodeTests.initialCodes` |
| El código es parte del contrato | `ErrorCodeTests.contractListsEveryCode` (enum = esquema `ErrorCode` de OpenAPI) |
| Cada error responde su código y su estado con Problem Details | `ApiErrorHandlerTests.translatesError` (9 casos) |
| Cada código tiene su texto en español | `ApiErrorHandlerTests.translatesEveryCodeToSpanish`, `everyCodeHasSpanishTexts` |
| Ningún error muestra el mensaje interno | `ApiErrorHandlerTests.hidesInternalMessage` (9 casos), `ApiErrorTests.unexpectedErrorAnswersInternalError` |
| Las reglas de negocio llevan su código | `BusinessRuleExceptionTests`, `IdempotencyKeyReusedExceptionTests` |
| Clave reutilizada → 409 `IDEMPOTENCY_KEY_REUSED` de punta a punta | `ApiErrorTests.reusedKeyAnswersConflict` |
| Encabezado faltante → 400 `INVALID_REQUEST` de punta a punta | `ApiErrorTests.missingHeaderAnswersBadRequest` |
| Ruta inexistente → 404 `RESOURCE_NOT_FOUND` de punta a punta | `ApiErrorTests.unknownRouteAnswersNotFound` |
| Error inesperado → 500 `INTERNAL_ERROR` de punta a punta | `ApiErrorTests.unexpectedErrorAnswersInternalError` |
| Conflicto de versión → 409 `CONCURRENT_MODIFICATION` | `ApiErrorHandlerTests.translatesError` (`OptimisticLockingFailureException`) |
| `shared` por capa (ADR-005) | `ModuleBoundaryRulesTests` (`validModulesPass`, `sharedlayerdirection`, `usecasesharedtomodule`, `entrypointsharedtomodule`), `LayerNamingRulesTests` (`validModulePasses`, `sharedwithforeignsuffix`, `sharedusecasewithtwomethods`) |

## Pendientes

- Parte frontend de `NFR-UX-001`: traducir cada `code` a su texto en español y los textos de cada concepto (ventas, cobros, caja, créditos y utilidad).
- Errores por campo (qué dato del formulario falló): con el primer endpoint funcional que los necesite.
- Cada regla de negocio de los funcionales agrega su código, su estado y sus textos.
- El conflicto de versión se prueba de punta a punta cuando exista un endpoint que actualice con `@Version`; hoy se prueba en `ApiErrorHandlerTests`.
- Actualizar el `main` local con `git pull` (no se pudo desde la sesión).
- Precisión del 2026-12-14 (revisión del responsable, parte frontend): el `detail` es el texto que muestra la interfaz y el backend es su único dueño. Se ajustaron el javadoc de `ErrorCode`, las descripciones de OpenAPI y ADR-005 ([plan frontend](NFR-UX-001-frontend.md)).

## Commit sugerido

```
git add -A backend docs
git commit -m "feat(NFR-UX-001): answer API errors with stable codes and Spanish texts"
```
