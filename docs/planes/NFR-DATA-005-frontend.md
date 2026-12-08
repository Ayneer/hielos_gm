# Plan ejecutado — NFR-DATA-005 · Fechas de negocio en `America/Bogota`

**Requisito:** [NFR-DATA-005](../requisitos/00-no-funcionales.md#nfr-data-005--fechas-de-negocio-en-americabogota)  
**Parte:** frontend  
**Fecha:** 2026-12-07  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Se conservan fecha efectiva y fecha de captura; los límites de día respetan la zona del negocio.

Parte frontend: fechas mostradas y enviadas en la zona del negocio. Pruebas: dispositivo configurado en otra zona.

## Alcance aprobado

`src/app/shared/helpers/business-date.helper.ts`, con funciones puras que usan `Intl.DateTimeFormat` con `timeZone: 'America/Bogota'` y nunca la zona del dispositivo:

- `businessDateOf(instant)`: la fecha de negocio, por ejemplo `"2026-12-07"` (esquema `BusinessDate` de [OpenAPI](../openapi/hielos-gm.yaml)).
- `formatBusinessDateTime(instant)`: fecha y hora en español de Colombia, para mostrar.
- `toApiInstant(instant)`: el instante para la API con el desfase de Bogotá, por ejemplo `"2026-12-07T23:59:00-05:00"` (esquema `Instant`).
- `startOfBusinessDay(date)`: el instante en que empieza ese día de negocio.

Las funciones reciben el instante; no leen la hora actual por dentro, así se pueden probar.

La parte backend tiene su propio plan, con el contrato: [NFR-DATA-005, backend](NFR-DATA-005-backend.md).

## Decisiones aprobadas

| Tema | Decisión | Motivo |
|---|---|---|
| Ubicación | Solo el helper en `shared/helpers`; sin un tipo `business-date.model.ts` por ahora. | Se crea cuando un formulario lo necesite. |
| Zona | Fija, `America/Bogota`, en una constante. | Igual que en el backend. |
| Desfase | Se calcula con `Intl` (`timeZoneName: 'longOffset'`), no se escribe a mano. | No depende de que Colombia mantenga `-05:00`. |
| Prueba de otra zona | Cada zona se prueba en otro proceso de Node con su `TZ` (ver paso 3). | Jest no deja cambiar la zona dentro del proceso de pruebas. |
| Errores | Instantes inválidos y fechas que no cumplen `AAAA-MM-DD` o no existen lanzan `RangeError`. | Igual que el resto de JavaScript con fechas inválidas. |

## Tareas

1. [x] Registrar este plan.
2. [x] Escribir primero `business-date.helper.spec.ts` y verlo fallar, incluido el bloque con el dispositivo en Tokio y Los Ángeles (y UTC).
3. [x] Implementar `business-date.helper.ts`.
4. [x] Actualizar README del frontend y agregar la prueba del contrato.
5. [x] Ejecutar `npm run verify` completo.

## Pasos ejecutados

1. Se escribió primero `business-date.helper.spec.ts` con un helper vacío: 30 pruebas fallaron.
2. Se implementó el helper. El bloque que cambiaba `process.env.TZ` dentro de la prueba falló en su comprobación de que la zona cambió (`getTimezoneOffset` siguió en 300): Jest da a cada archivo una copia de `process.env`, y cambiar `TZ` ahí no cambia la zona del proceso.
3. Cambio frente al plan: cada zona (Tokio, Los Ángeles y UTC) ejecuta el helper en otro proceso de Node iniciado con esa `TZ`. La prueba comprueba la zona y el desfase del dispositivo y que los resultados siguen en Bogotá. Prueba del chequeo: con `timeZone: undefined` en el helper, las 3 pruebas de resultados fallaron; se restauró.
4. Además de lo planeado, `src/checks/contracts/business-date-contract.spec.ts` comprueba las salidas contra los esquemas `BusinessDate` e `Instant` de OpenAPI, como `money-contract.spec.ts`.
5. El cálculo del desfase se reescribió sin ramas que la zona fija no puede recorrer, para mantener la cobertura de ramas en 100 %.

## Criterio de aceptación → pruebas

| Criterio | Prueba |
|---|---|
| Fechas mostradas en la zona del negocio | "NFR-DATA-005 shows … as …", "the business date of … is …" (medianoche, fin de mes y de año) |
| Fechas enviadas en la zona del negocio | "NFR-DATA-005 sends … to the API as …", "the instant sent to the API keeps the same moment", `business-date-contract.spec.ts` |
| Límites de día | "the business day … starts at …", "the last millisecond before midnight belongs to the day…" |
| Dispositivo configurado en otra zona | "NFR-DATA-005 with the device in Asia/Tokyo / America/Los_Angeles / UTC": "the device zone really changed" y "shows and sends dates in the business zone" |
| Errores | "rejects the business date …", "rejects an invalid instant" |

## Resultados

En el equipo del desarrollador (Windows, Node 26), desde `frontend/`, `npm run verify` dio código de salida 0:

- Lint completo: ESLint, cspell (43 archivos, sin problemas), Prettier y `typecheck`, sin errores.
- Build de producción correcto.
- `ng test --coverage`: 18 suites y 347 pruebas aprobadas (312 anteriores y 35 nuevas), con cobertura de 100 % en sentencias, ramas, funciones y líneas.
- Playwright: 4 aprobadas.

## Commit sugerido

```
git commit -m "feat(NFR-DATA-005): add business time in America/Bogota"
```
