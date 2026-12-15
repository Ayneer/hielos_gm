# Plan ejecutado — NFR-UX-001 · Interfaz en español y conceptos separados

**Requisito:** [NFR-UX-001](../requisitos/00-no-funcionales.md#nfr-ux-001--interfaz-en-español-y-conceptos-separados)  
**Parte:** frontend  
**Fecha:** 2026-12-14  
**Estado:** terminado y ajustado tras la revisión del responsable (2026-12-14); todas las pruebas pasan.

## Criterio de aceptación

Interfaz, mensajes y comprobantes en español, distinguiendo ventas, cobros, caja, créditos y utilidad.

Parte frontend: textos en español sin identificadores técnicos. Pruebas: mensajes y etiquetas de cada concepto.

## Dependencias

- [NFR-UX-001](../requisitos/00-no-funcionales.md#nfr-ux-001--interfaz-en-español-y-conceptos-separados), backend: hecho en la rama `feat/NFR-UX-001-backend` (commit local `30bcfcd`), con los códigos de [ADR-005](../adr/ADR-005-errores-api-y-shared-por-capa.md) y los esquemas `Problem` y `ErrorCode` de [OpenAPI](../openapi/hielos-gm.yaml). Esta rama parte de ese commit porque `main` aún no lo tiene.
- [NFR-MNT-001](../requisitos/00-no-funcionales.md#nfr-mnt-001--idioma-técnico-y-de-documentación), frontend: hecho. cspell ya revisa en español el texto de las plantillas.
- Todavía no hay pantallas funcionales. Este requisito deja la base que cumplirán las futuras pantallas, como se hizo con `NFR-SEC-001` frontend.

## Decisiones aprobadas (responsable, 2026-12-14)

| Tema | Decisión | Motivo |
|---|---|---|
| Errores de la API | `ApiErrorDto` (`shared/interfaces`) es el cuerpo de error del contrato. `ApiError` (`shared/model`, TypeScript puro) lleva el `code` y, como mensaje, el `detail` en español del backend. El código solo sirve para decidir qué hacer. *Cambiado en la revisión: ver abajo.* | El backend es el único dueño del texto (ADR-005); dos textos para el mismo error podían divergir. |
| Códigos solo del frontend | `NETWORK_ERROR` (no hubo respuesta del servidor) y `UNKNOWN_ERROR` (la respuesta no es Problem Details o trae un código desconocido). | El texto del error de red quedó pendiente de `NFR-DATA-003` frontend. |
| Interceptor | `apiErrorInterceptor` en `core/interceptors` convierte todo `HttpErrorResponse` en `ApiError`; se registra en `app.config.ts`. Casos de uso y presentadores solo ven `ApiError`, nunca un estado HTTP. | Una sola traducción para todas las pantallas; `core` ya está previsto para el interceptor de errores (ADR-001). |
| Conceptos separados | Etiquetas de SPEC en `shared/model`: Ventas, Cobros, Caja, Cuentas por cobrar, Saldo a favor, Utilidad de ventas entregadas y Utilidad cobrada. | Las pantallas toman los nombres de un solo lugar y no los mezclan. |
| "Créditos" | La interfaz no usa "Créditos" sola: lo que deben los clientes es **Cuentas por cobrar** y lo que el negocio le debe al cliente es **Saldo a favor**. | SPEC usa "crédito" para las dos cosas; el criterio 7 de SPEC las separa así. |
| Sin identificadores técnicos | Una prueba revisa que el texto de las plantillas `.html` no tenga identificadores en `UPPER_SNAKE_CASE` (como `PENDING` o `IDEMPOTENCY_KEY_REUSED`). | cspell revisa el idioma, pero un código en mayúsculas con guion bajo podría pasar. |

Fuera de alcance: etiquetas de estados (pedido, entrega, pago) y textos de cada pantalla, que llegan con sus requisitos funcionales porque SPEC no los fija; errores por campo; diseño del aviso de error en pantalla.

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama local `feat/NFR-UX-001-frontend`.
3. [x] Escribir primero las pruebas y comprobar que fallan: `api-error.model.spec.ts`, `business-concept.model.spec.ts`, `api-error.interceptor.spec.ts`, `app.config.spec.ts`, `api-error-contract.spec.ts` y `checks/ux/interface-text.spec.ts`.
4. [x] Implementar `ApiErrorDto`, `ApiError`, las etiquetas de los conceptos y `apiErrorInterceptor`, y registrarlo en `app.config.ts`.
5. [x] Actualizar la ficha, ADR-001 (sección 2, frontend), ADR-005, el glosario, la guía senior y el README del frontend.
6. [x] Ejecutar `npm run verify` completo.
7. [x] Revisión del responsable: mostrar el `detail` del backend, un solo export por archivo `*.model.ts` y la regla de ESLint que lo verifica.

## Diseño

```text
src/app/shared/interfaces/api-error.dto.ts       ApiErrorDto: cuerpo de error (esquema Problem)
src/app/shared/model/api-error-code.model.ts     enum ApiErrorCode: códigos del contrato + los del frontend
src/app/shared/model/api-error.model.ts          clase ApiError: código y mensaje en español
src/app/shared/model/business-concept.model.ts   enum BusinessConceptLabel: conceptos de SPEC
eslint-rules/single-model-export.js              un solo export (clase o enum) por *.model.ts
src/app/core/interceptors/api-error.interceptor.ts  HttpErrorResponse → ApiError
src/checks/contracts/api-error-contract.spec.ts  códigos = enum ErrorCode de OpenAPI + los del frontend
src/checks/ux/interface-text.spec.ts             plantillas sin identificadores técnicos
```

Traducción del interceptor:

| Respuesta | `ApiError.code` | Texto |
|---|---|---|
| Problem Details con un código conocido | ese código | el `detail` del backend, o el genérico si viene vacío |
| Problem Details con un código desconocido | `UNKNOWN_ERROR` | el `detail` del backend, o el genérico si viene vacío |
| Sin respuesta (estado 0) | `NETWORK_ERROR` | el de sin conexión |
| Otra respuesta de error (sin Problem Details) | `UNKNOWN_ERROR` | el genérico |
| Un error que no es HTTP | sin cambios | — |

## Pasos ejecutados

1. La rama local `feat/NFR-UX-001-frontend` se creó sobre el commit del backend (`30bcfcd`), porque `origin/main` (`c153f0d`) aún no tiene el contrato de errores.
2. Las pruebas se ejecutaron en un contenedor Linux con Node 26.15.0, sobre una copia de la misma rama; los archivos se copiaron después a la carpeta local. Playwright 1.65.2 no pudo descargar su navegador (el host está bloqueado en la sesión), así que las pruebas de principio a fin usaron el Chromium headless ya instalado (revisión 1243) con `PLAYWRIGHT_BROWSERS_PATH`. En la verificación automática de GitHub se usa el navegador propio de la versión.
3. Se escribieron primero las pruebas, con archivos de relleno de firmas definitivas (listas de códigos vacías, textos vacíos y un interceptor que no traducía). `npx ng test`: **33 fallos** esperados en 6 suites (`api-error.model.spec.ts`, `business-concept.model.spec.ts`, `api-error.interceptor.spec.ts`, `app.config.spec.ts`, `api-error-contract.spec.ts` y el lint de `naming-review.spec.ts`).
4. Se implementaron `ApiErrorDto`, `ApiError`, las etiquetas de los conceptos (entonces `BUSINESS_CONCEPT_LABELS`) y `apiErrorInterceptor`, registrado en `app.config.ts` después de `idempotencyInterceptor`. Se corrigieron dos avisos de ESLint (parámetros `_name` y `_case`) y cinco de cspell (las clases de letras con tildes pasaron a cadenas). La rama de un `detail` ausente quedó sin cubrir y se agregó su prueba.
5. El DTO se llama `ApiErrorDto` (`api-error.dto.ts`), el nombre que ADR-001 ya preveía para `shared/interfaces`, en vez de `ProblemDto`.
6. `npm run verify` completo, en verde.
7. Revisión del responsable (2026-12-14), con dos observaciones:
   - **Quién es dueño del texto.** El backend ya manda `code` y un `detail` en español, y el frontend ponía otro texto para el mismo código. El responsable eligió **el backend**: `ApiError.fromProblem(code, detail)` conserva el código y usa el `detail` como mensaje; el frontend solo tiene dos textos propios (`private static`): el de sin conexión (`ApiError.network()`) y el genérico (`ApiError.unknown()`), que también cubre un `detail` vacío. Un código que el backend no debería mandar, como `NETWORK_ERROR`, se trata como desconocido.
   - **Un solo export por modelo.** Un archivo `*.model.ts` exporta una sola clase o un solo enum y nada más fuera de esa declaración. Los códigos pasaron al enum `ApiErrorCode` (`api-error-code.model.ts`), las etiquetas al enum `BusinessConceptLabel`, y la ayuda interna de `ApiError` a miembros `private static`. Se pidió además dejarlo como regla: `eslint-rules/single-model-export.js` (`model/single-export`), probada en `src/checks/conventions/single-model-export.spec.ts`. La regla obligó a ajustar tres modelos que ya existían: `sameData` pasó a `SameData.compare` (clase abstracta con miembros estáticos, `NFR-DATA-003`), el tipo `RandomBytes` quedó dentro de la firma de `IdempotencyKey.generate` y su prueba lo deriva con `Parameters`, y `RawPassword` guarda su `WeakMap` y su máscara como `private static` (`NFR-SEC-001`). También se cambiaron dos ejemplos de `layer-naming.spec.ts` que usaban `interface` en un modelo.
   - Las pruebas del ajuste se escribieron junto con el cambio; la de la regla falló primero con la configuración real porque los ejemplos de modelo con `interface` la rompían.

## Decisiones tomadas durante la ejecución

Ninguna cambia una regla del negocio. Quedan para la revisión del responsable:

| Tema | Decisión | Motivo |
|---|---|---|
| Textos | *Reemplazada en la revisión: el texto es el `detail` del backend.* El de sin conexión, que sí es del frontend, dice "No se pudo confirmar el guardado", sin afirmar que no se guardó. | Sin respuesta no se sabe si el servidor guardó; con la misma clave de idempotencia, reintentar no duplica. |
| Orden de los interceptores | `idempotencyInterceptor` y después `apiErrorInterceptor`. | El de errores ve la respuesta final; el orden no cambia el encabezado. |
| Errores que no son HTTP | Pasan sin cambios. | Son errores de programación del frontend, no respuestas del servidor. |
| Carpeta `src/checks/ux` | Nueva, con la prueba de las plantillas; `source-layout.spec.ts` la incluye. | El tema es la interfaz, no las convenciones del código. |

## Archivos creados o modificados

```text
frontend/src/app/shared/interfaces/api-error.dto.ts                 nuevo
frontend/src/app/shared/model/api-error-code.model.ts               nuevo
frontend/src/app/shared/model/api-error-code.model.spec.ts          nuevo
frontend/src/app/shared/model/api-error.model.ts                    nuevo
frontend/src/app/shared/model/api-error.model.spec.ts               nuevo
frontend/src/app/shared/model/business-concept.model.ts             nuevo
frontend/src/app/shared/model/business-concept.model.spec.ts        nuevo
frontend/src/app/core/interceptors/api-error.interceptor.ts         nuevo
frontend/src/app/core/interceptors/api-error.interceptor.spec.ts    nuevo
frontend/src/app/app.config.ts
frontend/src/app/app.config.spec.ts
frontend/src/checks/contracts/api-error-contract.spec.ts            nuevo
frontend/src/checks/ux/interface-text.spec.ts                       nuevo
frontend/src/checks/conventions/source-layout.spec.ts
frontend/src/checks/conventions/single-model-export.spec.ts        nuevo
frontend/src/checks/conventions/layer-naming.spec.ts
frontend/eslint-rules/single-model-export.js                       nuevo
frontend/eslint.config.js
frontend/src/app/shared/model/same-data.model.ts
frontend/src/app/shared/model/same-data.model.spec.ts
frontend/src/app/shared/model/save-attempt.model.ts
frontend/src/app/shared/model/idempotency-key.model.ts
frontend/src/app/shared/model/idempotency-key.model.spec.ts
frontend/src/app/features/access/model/raw-password.model.ts
frontend/README.md
backend/README.md
backend/domain/model/src/main/java/co/hielosgm/model/shared/ErrorCode.java   (solo javadoc)
docs/openapi/hielos-gm.yaml                                         (solo descripciones)
docs/planes/NFR-UX-001-backend.md
docs/planes/NFR-DATA-003-frontend.md
docs/adr/ADR-001-arquitectura-base.md
docs/adr/ADR-005-errores-api-y-shared-por-capa.md
docs/GLOSARIO-TECNICO.md
docs/GUIA-SENIOR.md
docs/requisitos/00-no-funcionales.md
docs/planes/NFR-UX-001-frontend.md                                  nuevo
```

## Resultado

`npm run verify` (Node 26.15.0): lint completo sin errores (ESLint, cspell con 67 archivos y 0 problemas, Prettier y `typecheck`), build de producción correcto, `ng test --coverage` con 31 suites y **485 pruebas** aprobadas y cobertura de **100 %** en sentencias, ramas, funciones y líneas, y Playwright con 8 aprobadas.

Tras la revisión: `npm run verify` con código de salida 0: cspell con 71 archivos y 0 problemas, build correcto, **33 suites y 502 pruebas** aprobadas, cobertura de **100 %** en sentencias, ramas, funciones y líneas, y Playwright con 8 aprobadas. El backend (`./gradlew clean build`) se volvió a ejecutar por el cambio en el javadoc de `ErrorCode` y en las descripciones de OpenAPI.

## Criterio de aceptación → pruebas

| Criterio (parte frontend) | Prueba |
|---|---|
| Cada error muestra su mensaje en español, el `detail` del backend, y conserva su código | `api-error.model.spec.ts` ("keeps the code %s and shows its detail", "trims the spaces around the detail", "keeps a known code and uses the generic message…"), `api-error-contract.spec.ts` ("shows the detail of the Problem schema…") |
| El frontend conoce los códigos del contrato | `api-error-code.model.spec.ts`, `api-error-contract.spec.ts` ("knows exactly the error codes of the contract, plus its own two") |
| Toda respuesta de error llega a la pantalla como `ApiError` | `api-error.interceptor.spec.ts` (400, 404, 409 ×2, 500 con su `detail`, sin red, código desconocido con y sin detalle, `detail` que no es texto, cuerpos que no son Problem Details) y `app.config.spec.ts` |
| Sin conexión no se da por guardado | `api-error.model.spec.ts` ("does not present a request without connection as saved"), `api-error.interceptor.spec.ts` |
| Ningún mensaje técnico llega al usuario | `api-error.model.spec.ts` ("never shows a code in its own texts"); el backend garantiza que `detail` nunca lleva el mensaje interno (`ApiErrorHandlerTests`) |
| Cada archivo de modelo exporta un solo concepto (revisión) | `single-model-export.spec.ts` y `naming-review.spec.ts` (lint de todo el proyecto) |
| Etiquetas de ventas, cobros, caja, créditos y utilidad, distintas y en español | `business-concept.model.spec.ts` (5 pruebas, incluida "never uses the ambiguous word crédito alone") |
| Plantillas sin identificadores técnicos | `checks/ux/interface-text.spec.ts` |

## Pendientes

- Etiquetas de estados (pedido, entrega, pago) y textos de cada pantalla: con sus requisitos funcionales.
- El aviso visual del error (dónde y cómo se muestra) llega con la primera pantalla; el estado sin conexión, con `NFR-UX-003`.
- Errores por campo: con el primer endpoint que los necesite.
- Esta rama depende del commit del backend; conviene integrar primero `feat/NFR-UX-001-backend`.

## Commit sugerido

```
git add -A frontend backend docs
git commit -m "feat(NFR-UX-001): show backend error details and money concepts in Spanish"
```
