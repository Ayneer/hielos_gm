# Plan ejecutado — NFR-DATA-003 · Reintentos sin duplicados

**Requisito:** [NFR-DATA-003](../requisitos/00-no-funcionales.md#nfr-data-003--reintentos-sin-duplicados)  
**Parte:** frontend  
**Fecha:** 2026-12-09  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Una solicitud repetida con la misma clave de idempotencia produce un solo efecto y devuelve el resultado original.

Parte frontend: clave única por intento de guardado y bloqueo del doble toque. Pruebas: doble toque y reintento por red.

## Dependencias

- [NFR-DATA-003, backend](NFR-DATA-003-backend.md): terminado e integrado en `main` (PR #12). El encabezado `Idempotency-Key` es obligatorio en las operaciones que crean efectos y es un UUID (parámetro `IdempotencyKey` de [OpenAPI](../openapi/hielos-gm.yaml)). La misma clave con datos distintos se rechaza.

## Ejemplo

Un vendedor registra una venta de 10 bolsas y toca "Guardar" con mala señal. La venta llega al servidor, pero la respuesta se pierde. Si vuelve a tocar "Guardar" con los mismos datos, la solicitud lleva la misma clave y el backend devuelve la venta original sin registrar otra. Si el dedo rebota y toca dos veces seguidas, solo sale una solicitud. Si cambia 10 por 12 bolsas antes de reintentar, es otra venta y lleva otra clave.

## Alcance aprobado

- `src/app/shared/model/idempotency-key.model.ts`: clase `IdempotencyKey` con `IdempotencyKey.generate()`, que crea un UUID v4 con `crypto.getRandomValues`.
- `src/app/shared/model/save-attempt.model.ts`: clase `SaveAttempt<T>`, la regla de un intento de guardado.
- `src/app/shared/model/same-data.model.ts`: función `sameData`, que compara datos en profundidad. Va en su propio archivo por decisión del responsable (paso 5 de "Pasos ejecutados").
  - `start(data)` devuelve la clave del intento, o `null` si ya hay un guardado en curso (doble toque).
  - Si el intento anterior falló y los datos son iguales, devuelve la misma clave (reintento); si cambiaron, una nueva.
  - `succeeded()` olvida la clave: el siguiente guardado lleva una nueva. `failed()` la conserva para el reintento. `saving` dice si hay un guardado en curso.
- `src/app/core/interceptors/idempotency.interceptor.ts`: el token `IDEMPOTENCY_KEY` de `HttpContext`, la función `withIdempotencyKey` y el interceptor `idempotencyInterceptor`, que pone el encabezado `Idempotency-Key` cuando la solicitud trae una clave.
- `src/app/app.config.ts`: `provideHttpClient(withInterceptors([idempotencyInterceptor]))`.

## Decisiones aprobadas (responsable, 2026-12-09)

| Tema | Decisión | Motivo |
|---|---|---|
| Reintento automático | No hay. Si la red falla, la pantalla muestra el error y el usuario decide volver a tocar "Guardar", con la misma clave. | El usuario debe saber lo que está pasando. |
| Quién genera la clave | El caso de uso, con `SaveAttempt`, como pide ADR-001. | Es el que conoce el intento de guardado. |
| Dónde vive `SaveAttempt` | En `shared/model`, en TypeScript puro, sin Angular ni RxJS. | Es lo único compartido que un caso de uso puede importar según ADR-001. |
| Cómo llega la clave al encabezado | El servicio la pasa en el `HttpContext` y el interceptor de `core` pone el encabezado. | El nombre del encabezado vive en un solo lugar. |
| Generador | `crypto.getRandomValues`, no `crypto.randomUUID`. | `randomUUID` solo existe en HTTPS o `localhost`, y fallaría al probar desde un celular en la red local. |
| Datos iguales | `sameData` compara en profundidad objetos, listas, `Date` y objetos de valor como `Money` (`bigint`), sin `JSON.stringify`. Los datos del intento no se modifican después de enviarlos. | `JSON.stringify` falla con `bigint` y depende del orden de los campos. ADR-001 pide objetos inmutables. |
| Cancelación | Si la solicitud se cancela (el usuario sale de la pantalla), cuenta como fallida. | El botón no queda bloqueado para siempre. |
| Prueba de principio a fin | No en este requisito. | Aún no hay pantalla con botón "Guardar"; llegará con la primera que guarde. |

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama `feat/NFR-DATA-003-frontend` desde `origin/main`.
3. [x] Escribir primero las pruebas y verlas fallar: `idempotency-key.model.spec.ts`, `save-attempt.model.spec.ts`, `same-data.model.spec.ts`, `idempotency.interceptor.spec.ts` (con un caso de uso de ejemplo: doble toque y reintento por red), `app.config.spec.ts` y `src/checks/contracts/idempotency-contract.spec.ts`.
4. [x] Implementar el modelo, el interceptor y su registro hasta que pasen.
5. [x] Actualizar la ficha, ADR-001, el README del frontend, el glosario y la guía senior.
6. [x] Ejecutar `npm run verify` completo.

## Pasos ejecutados

1. Se creó la rama `feat/NFR-DATA-003-frontend` desde `origin/main`, que ya tenía la parte backend (PR #12).
2. Se escribieron primero los 5 archivos de prueba nuevos, con implementaciones vacías: 25 pruebas fallaron.
3. Se implementaron `IdempotencyKey`, `SaveAttempt` con `sameData`, `idempotencyInterceptor` con `withIdempotencyKey` y su registro en `app.config.ts`. La revisión de tipos pidió `Uint8Array<ArrayBuffer>` en el tipo `RandomBytes`, que es el que acepta `crypto.getRandomValues` en TypeScript 6.
4. Prueba de las pruebas: con la comprobación de guardado en curso desactivada en `SaveAttempt`, fallaron las 2 pruebas de doble toque; se restauró.
5. Revisión del responsable: `sameData` salió de `save-attempt.model.ts` a su propio archivo, `same-data.model.ts`, con sus pruebas en `same-data.model.spec.ts`. No va en `shared/helpers` porque `shared/model` solo puede importar `shared/model` (ADR-001), ni en una subcarpeta `utils`, nombre que el proyecto evita.
6. Se actualizaron la ficha, ADR-001 (sección 3), la guía senior (tema 3.6), el glosario y el README del frontend.

## Criterio de aceptación → pruebas

| Criterio | Prueba |
|---|---|
| Clave única por intento de guardado | `save-attempt.model.spec.ts`: "gives a key to the first save", "uses a new key for the next save after a success", "gives separate keys to separate attempts"; `idempotency-key.model.spec.ts`: "generates a different key every time" |
| Bloqueo del doble toque | "blocks a double tap while the save is in progress"; `idempotency.interceptor.spec.ts`: "sends a single request when the user taps Save twice" |
| Reintento por red con la misma clave | "reuses the key when the same data is retried after a network failure", "keeps the same key through several failed retries"; `idempotency.interceptor.spec.ts`: "sends the same key when the user retries after a network failure", "keeps the key after an error answered by the server", "lets the user save again with the same key after leaving a save in progress" |
| Sin reintento automático (decisión B) | "does not retry by itself after a network failure" |
| Datos cambiados, clave nueva | "uses a new key when the data changed before the retry", "sends a new key when the data changed before the retry", `same-data.model.spec.ts` (campos anidados, `Money`, listas, fechas, orden de los campos) |
| Encabezado y contrato | "sends the key of the request in the Idempotency-Key header", "adds no header to a request without a key", `app.config.spec.ts`, `idempotency-contract.spec.ts` (nombre, ubicación, obligatorio y formato UUID) |
| Formato UUID v4 | "generates a key in the UUID v4 format", "sets the version 4 and the variant bits whatever the random bytes are", "writes the 16 random bytes as hexadecimal groups of 8-4-4-4-12" |

## Resultados

En el equipo del desarrollador (Windows, Node 26), desde `frontend/`, `npm run verify` dio código de salida 0:

- Lint completo: ESLint (con nombres por capa y límites entre módulos), cspell (53 archivos, sin problemas), Prettier y `typecheck`, sin errores.
- Build de producción correcto.
- `ng test --coverage`: 24 suites y 384 pruebas aprobadas, con cobertura de 100 % en sentencias, ramas, funciones y líneas.
- Playwright: 4 aprobadas.

## Pendientes

- Recordatorio acordado con el responsable (2026-12-09): `sameData` es una función genérica y pura, no un concepto del negocio. Cuando `shared/model` tenga 2 o más funciones así, se propone un ADR para una carpeta compartida de funciones puras (por ejemplo `shared/pure`), sin dependencias externas y que el modelo sí pueda importar, separada de `shared/helpers`, que puede usar `Intl` y otras bibliotecas. No se llamará `utils`.
- Precisión del 2026-12-14 (`NFR-UX-001`, revisión del responsable): cada `*.model.ts` exporta una sola clase o un solo enum (regla `model/single-export`, ADR-001). `sameData` pasó a `SameData.compare`, una clase abstracta con miembros estáticos en el mismo archivo, y el tipo `RandomBytes` quedó dentro de la firma de `IdempotencyKey.generate` ([plan](NFR-UX-001-frontend.md)).

- La primera pantalla que guarde usará `SaveAttempt` en su caso de uso, deshabilitará su botón con `saving` y traerá su prueba de principio a fin del doble toque.
- El texto del error de red y del rechazo por clave reutilizada es de [NFR-UX-001](../requisitos/00-no-funcionales.md#nfr-ux-001--interfaz-en-español-y-conceptos-separados).

## Commits sugeridos

```
git add frontend/src/app/shared/model/idempotency-key.model.ts frontend/src/app/shared/model/idempotency-key.model.spec.ts frontend/src/app/shared/model/save-attempt.model.ts frontend/src/app/shared/model/save-attempt.model.spec.ts frontend/src/app/shared/model/same-data.model.ts frontend/src/app/shared/model/same-data.model.spec.ts frontend/src/app/core frontend/src/app/app.config.ts frontend/src/app/app.config.spec.ts frontend/src/checks/contracts/idempotency-contract.spec.ts
git commit -m "feat(NFR-DATA-003): send one idempotency key per save attempt"
git add docs/planes/NFR-DATA-003-frontend.md docs/requisitos/00-no-funcionales.md docs/adr/ADR-001-arquitectura-base.md docs/GUIA-SENIOR.md docs/GLOSARIO-TECNICO.md frontend/README.md
git commit -m "docs(NFR-DATA-003): document frontend idempotency keys"
```
