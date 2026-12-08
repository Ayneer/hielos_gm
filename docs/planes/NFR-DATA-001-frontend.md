# Plan ejecutado — NFR-DATA-001 · Importes en COP con decimales

**Requisito:** [NFR-DATA-001](../requisitos/00-no-funcionales.md#nfr-data-001--importes-en-cop-con-decimales)  
**Parte:** frontend  
**Fecha:** 2026-12-07  
**Estado:** terminado; todas las pruebas pasan.  
**Nota posterior:** `src/money-contract.spec.ts` ahora está en `src/checks/contracts/money-contract.spec.ts` ([reorganización de `src/`](REFACTOR-frontend-src-layout.md)). Las rutas de abajo son las de cuando se ejecutó este plan.

## Criterio de aceptación

Sin errores de redondeo binario; la política de redondeo se documenta en OpenAPI.

Parte frontend: formato en pesos sin recalcular en punto flotante. Pruebas: presentación y captura de importes.

## Alcance aprobado

1. Una clase `Money` en `src/app/shared/model/money.model.ts`, basada en `bigint` de centavos, sin paquetes externos ([ADR-001, sección 2](../adr/ADR-001-arquitectura-base.md#frontend)).
2. `formatCop(money)` en `shared/helpers/format-cop.helper.ts` para mostrar importes, y `parseCop(text)` en `shared/helpers/parse-cop.helper.ts` para leer lo que digita el usuario.
3. Una prueba que comprueba que `toApi()` cumple el patrón del esquema `Money` de `docs/openapi/hielos-gm.yaml`, creado en la [parte backend](NFR-DATA-001-backend.md).

Fuera de alcance: el campo de importe en pantalla (`shared/components`) y el total a cobrar (`FR-COST-006`).

## Decisiones aprobadas

| Tema | Decisión | Motivo |
|---|---|---|
| Representación | Centavos en `bigint`. Ningún importe pasa por `number` (sin `parseFloat`, `Number` ni `toFixed`). | `number` es punto flotante binario. |
| Operaciones | `parse`, `zero`, `plus`, `minus`, `times` (cantidad entera), `dividedBy` (divisor entero, al centavo con `HALF_UP`), `roundToPeso()` (`HALF_UP`, la mitad se aleja de cero), `toApi()` y `equals`. | La misma política del backend y del contrato. |
| Lectura API | `Money.parse` solo acepta `^-?\d+\.\d{2}$`; más de 2 decimales se rechaza. | Igual que el backend. |
| Presentación | `formatCop`: `$12.333,33`; `$12.500` cuando los centavos son `,00`; negativos `-$1.500`. Formato manual con `.` de miles y `,` decimal, sin `Intl` sobre `number`. | Formato colombiano sin pasar por punto flotante. |
| Captura | `parseCop` acepta `12.333,5`, `12333,50`, `$ 12.500`, `1.000.000` y el signo `-` inicial; rechaza `12,345`, `abc`, vacío, `12.33` (punto que no agrupa miles) y más de 2 decimales con un error claro. | Lo que digita el usuario en formato colombiano. |
| Prueba del contrato | `src/money-contract.spec.ts`, fuera de `src/app`, lee el YAML con el paquete `yaml`. | `shared/model` no puede importar paquetes externos ni en sus pruebas. |

## Tareas

1. [x] Registrar este plan.
2. [x] Escribir primero las pruebas de `Money`, `formatCop`, `parseCop` y del contrato, y comprobar que fallan.
3. [x] Implementar `money.model.ts`, `format-cop.helper.ts` y `parse-cop.helper.ts`.
4. [x] Actualizar el README del frontend, el glosario y la guía senior.
5. [x] Ejecutar `npm run verify` completo.
6. [x] Marcar la ficha y completar este plan con los resultados y el commit sugerido.

## Pasos ejecutados

1. Se revisaron `eslint.config.js` (tabla de capas y `eslint-plugin-boundaries`), `cspell.json` y las pruebas de nombres. `shared/model` solo puede usar `shared/model`, incluso en sus pruebas; por eso la prueba del contrato, que usa `node:fs` y `yaml`, vive en `src/money-contract.spec.ts`, fuera de `src/app`, como las demás pruebas de configuración.
2. Se escribieron las cuatro pruebas con versiones de `Money`, `formatCop` y `parseCop` que solo lanzaban un error: `ng test --test-name-pattern=NFR-DATA-001` dio 102 pruebas, 102 fallos.
3. Se implementaron los tres archivos: las 102 pasaron.
4. `npm run lint` encontró dos cosas: cspell no conocía `hielos` en un comentario (se reescribió el comentario, sin agregar palabras a `cspell.json`) y Prettier pidió formato en dos archivos nuevos (`npx prettier --write`).
5. Prettier también marcó `src/continuous-verification.spec.ts`, que no cambia: al avanzar `main`, git lo escribió con fin de línea CRLF (`core.autocrlf=true`). Se volvió a LF en la copia de trabajo; `git diff` no muestra cambios de contenido en ese archivo.
6. Ajustes pedidos en la revisión:
   - Las funciones privadas del archivo (`toInteger` y `divideHalfUp`) y sus constantes (`API_FORMAT` y `CENTS_PER_PESO`) pasan a ser miembros `private static` de `Money`. La API pública no cambia; `ng test --test-name-pattern=NFR-DATA-001` siguió con 102 de 102 aprobadas.
   - `InvalidMoneyError` pasa a su propio archivo, `src/app/shared/model/invalid-money-error.model.ts`, para atraparlo sin importar `Money`. Se eligió ese nombre porque la regla de capas solo acepta `*.model.ts` en `model/` (`invalid-money.error.ts` habría exigido cambiar la tabla de nombres de ADR-001). Se agregó `invalid-money-error.model.spec.ts` y se actualizaron los imports de `money.model.ts`, `parse-cop.helper.ts` y sus pruebas.
   - `npm run verify` completo otra vez: código de salida 0, 14 suites y 304 pruebas (una nueva), cobertura de 100 % y Playwright con 4 aprobadas.
7. Aviso de ts-jest al correr las pruebas: `The "ts-jest" config option "isolatedModules" is deprecated`.
   - Origen: no estaba en la configuración del proyecto. Lo agrega `@angular-builders/jest` 22.0.1 en `node_modules/@angular-builders/jest/dist/default-config.resolver.js` (línea 91, `isolatedModules: true` en las opciones de `jest-preset-angular`), y ts-jest 29.4.15 avisa en `dist/legacy/config/config-set.js` (líneas 217 a 226). `tsconfig.json` ya tenía `"isolatedModules": true`, y `tsconfig.spec.json` lo hereda.
   - El builder combina `jest.config.js` con sus valores por defecto mediante `lodash.mergeWith` (`jest-configuration-builder.js`, línea 37), así que la opción no se puede quitar, solo cambiar. Se agregó a `jest.config.js` un `transform` con la misma clave y `isolatedModules: false`, la vía de anulación que indica el propio comentario del builder.
   - Comportamiento sin cambios: ts-jest calcula su modo con `parsedTsConfig.options.isolatedModules` (`config-set.js`, línea 228), que sigue en `true` por el `tsconfig`. Se comprobó con una prueba temporal con un error de tipos: pasó antes y después del cambio, y se borró al terminar. Las pruebas siguen sin verificación de tipos, como antes; `ng build` verifica los tipos del código de la aplicación.
   - La última versión estable de `@angular-builders/jest` es la 22.0.1 (la instalada). Hay betas 22.0.2 sin revisar; la entrada se borra cuando el builder deje de enviar la opción.
   - `npm run verify` completo: código de salida 0, sin ningún aviso de `isolatedModules` en la salida, 14 suites y 304 pruebas aprobadas, cobertura de 100 % y Playwright con 4 aprobadas.

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `src/app/shared/model/money.model.ts` | Nuevo: `Money`, con sus auxiliares como miembros `private static` |
| `src/app/shared/model/money.model.spec.ts` | Nuevo |
| `src/app/shared/model/invalid-money-error.model.ts` y su `.spec.ts` | Nuevos: `InvalidMoneyError` |
| `src/app/shared/helpers/format-cop.helper.ts` y su `.spec.ts` | Nuevos |
| `src/app/shared/helpers/parse-cop.helper.ts` y su `.spec.ts` | Nuevos |
| `src/money-contract.spec.ts` | Nuevo: lee `docs/openapi/hielos-gm.yaml` |
| `frontend/README.md` | Nueva sección "Dinero: `Money`, `formatCop` y `parseCop`"; explicación de la entrada `transform` |
| `frontend/jest.config.js` | `transform` con `isolatedModules: false` para quitar el aviso de ts-jest |
| `docs/GLOSARIO-TECNICO.md`, `docs/GUIA-SENIOR.md`, `docs/requisitos/00-no-funcionales.md` | Compartidos con la parte backend ([plan](NFR-DATA-001-backend.md#archivos-creados-o-modificados)) |
| `docs/planes/NFR-DATA-001-frontend.md` | Este plan |

## Criterio de aceptación y pruebas

| Criterio | Prueba |
|---|---|
| Sin recalcular en punto flotante | `money.model.spec.ts`: `adds 0.10 and 0.20 to exactly 0.30`, `adds 0.10 a thousand times to exactly 100.00`, `subtracts exactly and allows negative amounts`, `divides 37000.00 by 3 to 12333.33`, `divides %s by %s rounding half up to %s` (8 casos), `divides 100.00 by 3 and multiplies by 3 without binary error`, `multiplies %s by the quantity %s to %s` (4 casos), `keeps very large amounts exact` |
| Redondeo al peso con mitades hacia arriba | `rounds %s to the peso as %s` (11 casos); `never writes a negative zero` |
| Presentación de importes | `format-cop.helper.spec.ts`: `shows %s as %s` (13 casos: `$12.333,33`, `$12.500`, `-$1.500`, cero, miles y valores muy grandes); `shows a computed amount without recalculating in floating point` |
| Captura de importes | `parse-cop.helper.spec.ts`: `reads %s as %s` (14 casos); `rejects the typed text [%s]` (16 casos); `explains the expected format when the text is rejected`; `reads back what formatCop shows for %s` (5 casos) |
| Errores y límites del modelo | `rejects the API text [%s]` (11 casos); `explains why an API text is rejected`; `rejects the non-integer or unsafe quantity %s` (3 casos); `rejects dividing by %s` (2 casos); `invalid-money-error.model.spec.ts`: `is an Error with its own name and the given message` |
| Política documentada en OpenAPI | `money-contract.spec.ts`: `writes every amount in the pattern of the schema`; `reads and writes back the examples of the schema`; `applies the HALF_UP policy that the schema documents` |

## Resultados

En el equipo del desarrollador (Windows, Node 26), desde `frontend/`:

- Con las versiones vacías: `ng test --test-name-pattern=NFR-DATA-001`, 102 pruebas, 102 fallos.
- `npm run verify` al final, después de los ajustes de la revisión: código de salida 0. Lint (ESLint, cspell sin problemas en 38 archivos, Prettier), build de producción, `ng test --coverage` con 14 suites y 304 pruebas aprobadas (201 anteriores y 103 nuevas), cobertura de 100 % en sentencias, ramas, funciones y líneas, y Playwright con 4 pruebas aprobadas.

## Riesgos y pendientes

- `times` solo acepta cantidades enteras; los cálculos con fracciones de kilo, si llegan a hacer falta en pantalla, necesitarán otra operación aprobada.
- Los mensajes de `InvalidMoneyError` están en inglés, como los de cualquier error técnico. Cuando exista el campo de importe (`shared/components`), la interfaz mostrará su propio texto en español.
- No hay todavía una pantalla que use `formatCop` ni `parseCop`; el total a cobrar llega con `FR-COST-006`.

## Commit sugerido

Un solo commit para las dos partes, el mismo del [plan del backend](NFR-DATA-001-backend.md#commit-sugerido):

```
git commit -m "feat(NFR-DATA-001): add exact Money type for COP amounts"
```
