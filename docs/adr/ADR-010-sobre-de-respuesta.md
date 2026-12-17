# ADR-010 · Sobre de las respuestas exitosas de la API

**Estado:** aceptado  
**Fecha:** 2026-12-17  
**Amplía:** [ADR-001, sección 3](ADR-001-arquitectura-base.md#3-comunicación-frontendbackend) (forma de las respuestas de la API) y [ADR-005](ADR-005-errores-api-y-shared-por-capa.md) (los errores no cambian).  
**Requisitos relacionados:** [FR-ACC-001](../requisitos/01-acceso-sedes.md#fr-acc-001--inicio-de-sesión), [NFR-UX-001](../requisitos/00-no-funcionales.md#nfr-ux-001--interfaz-en-español-y-conceptos-separados)

Los términos técnicos de este documento se definen en el [glosario técnico](../GLOSARIO-TECNICO.md).

## Contexto

Los errores de la API ya tienen una forma fija: Problem Details con la extensión `code` ([ADR-005](ADR-005-errores-api-y-shared-por-capa.md)). Las respuestas exitosas no tenían ninguna: cada endpoint devolvía su recurso directamente. El responsable pidió una estructura común para los datos de respuesta, de modo que el frontend los mapee siempre igual y haya un lugar para agregar información sin romper el contrato, por ejemplo la paginación de los listados.

Hoy la única respuesta exitosa con cuerpo es `POST /auth/login` (`FR-ACC-001`), y la pantalla de ingreso todavía no la consume, así que cambiarla ahora cuesta poco.

## Decisión

### 1. Sobre con `data`

- Toda respuesta exitosa con cuerpo va dentro de un objeto con la llave `data`.
- `data` tiene la forma natural de lo que devuelve la ruta: un **objeto** para un recurso (`POST /auth/login`, `GET /sales/{id}`) y un **arreglo** para una colección (`GET /sales`). Un recurso nunca se envía como arreglo de un elemento.
- Ejemplo: `{ "data": { "user": { … }, "roles": [ … ], "expiresAt": "…" } }`.

### 2. `meta` solo cuando hace falta

- Una colección paginada agrega `meta` con los datos de la página (por ejemplo `page`, `size` y `total`). Su forma exacta se decide con el primer listado paginado y se registra en el contrato OpenAPI.
- Hoy no se envía `meta`.

### 3. Lo que no lleva sobre

- Los errores siguen siendo Problem Details (`application/problem+json`), sin sobre.
- Las respuestas sin cuerpo (202, 204) siguen sin cuerpo.
- El sobre no repite lo que ya dice HTTP: no lleva `success`, `status`, `code` ni la versión de la API, que ya están en el código de estado y en la ruta `/api/v1`.

### 4. Dónde vive

- Backend: el `record` genérico `ApiResponse<T>` en `co.hielosgm.entrypoint.api.shared` ([ADR-005, sección 4](ADR-005-errores-api-y-shared-por-capa.md#4-un-shared-por-capa)), con `ApiResponse.of(data)`. Cada `Handler` envuelve su `*Response`, y los `*Response` de cada módulo no cambian.
- Contrato: cada respuesta exitosa del OpenAPI describe el objeto con `data` que apunta al esquema del recurso.
- Frontend: la interfaz `ApiResponse<T>` y el operador `unwrapData()` en `core/http/api-response.ts`. Cada `*-http.service.ts` desenvuelve `data` con `unwrapData()` antes de su mapper, así que los mappers y los casos de uso nunca ven el sobre.

## Alternativas consideradas

| Alternativa | Por qué no |
|---|---|
| Sin sobre, el recurso directo | No deja un lugar para la paginación ni otros datos sin cambiar el contrato de cada endpoint que los necesite. |
| Sobre también para los errores (`{ data, error }`) | Rompe Problem Details (RFC 9457), que ya es la forma decidida en ADR-005; el frontend distingue el error por el código HTTP y el `Content-Type`. |
| Campos como `success`, `status` o `api` | Repiten el código de estado y la ruta; dos datos que dicen lo mismo terminan contradiciéndose. |
| `data` siempre como arreglo | Obliga a leer `data[0]` en cada recurso, y el tipo deja de decir si se espera uno o varios. |

## Consecuencias

- Cada respuesta exitosa con cuerpo pesa unos bytes más.
- Agregar `meta` a un listado no rompe a quien solo lee `data`.
- Cada endpoint nuevo con cuerpo usa el sobre desde su primera versión; una prueba del `Handler` o de integración lo comprueba con rutas `$.data.…`.

## Seguimiento

- Hecho (2026-12-17, [plan de FR-ACC-001, backend](../planes/FR-ACC-001-backend.md)): `ApiResponse` en el backend, `POST /auth/login` responde `{ data: SignInResponse }` y el contrato OpenAPI lo describe; `ApiResponse<T>` y `unwrapData()` quedan en el frontend para la pantalla de ingreso.
- El primer listado paginado define la forma de `meta`.
