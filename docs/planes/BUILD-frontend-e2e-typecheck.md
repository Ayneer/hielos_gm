# Plan ejecutado — Verificación de tipos de las pruebas de principio a fin

**Requisito:** [NFR-TST-002](../requisitos/00-no-funcionales.md#nfr-tst-002--pruebas-del-frontend)  
**Parte:** frontend  
**Fecha:** 2026-12-07  
**Estado:** terminado; todas las pruebas pasan.

## Objetivo

Que un error de tipos en `e2e/*.e2e.ts` o en `playwright.config.ts` haga fallar `npm run verify`. Era el pendiente que dejó el [plan de verificación de tipos de las pruebas](BUILD-frontend-spec-typecheck.md): esos archivos no están en `tsconfig.spec.json`, y Playwright los compila sin revisar tipos.

## Decisiones aprobadas

| Tema | Decisión | Motivo |
|---|---|---|
| Configuración | `frontend/tsconfig.e2e.json`: hereda de `tsconfig.json` (estricto), tipos de `node`, `noEmit`, incluye `e2e/**/*.ts` y `playwright.config.ts`. | Separada de `tsconfig.spec.json`, que lleva los tipos de Jest; las pruebas de Playwright no los usan. |
| Comando | El script `typecheck` pasa a ser `tsc -p tsconfig.spec.json --noEmit && tsc -p tsconfig.e2e.json --noEmit`. | Sigue corriendo al final de `npm run lint`, así que `npm run verify` y la verificación automática lo ejecutan sin cambios en el flujo. |
| Rama | `build/frontend-e2e-typecheck`, desde `main` con el PR #7 integrado. | |
| Protección | Se amplía `src/checks/quality/spec-typecheck.spec.ts`. | Que nadie quite el segundo paso ni deje archivos de `e2e/` fuera de la configuración sin que falle el build. |

## Tareas

1. [x] Crear la rama desde `main` actualizado.
2. [x] Ampliar primero `spec-typecheck.spec.ts` y verlo fallar.
3. [x] Crear `tsconfig.e2e.json` y listar los errores reales.
4. [x] Agregar el segundo paso al script `typecheck`.
5. [x] Comprobar con errores de tipos temporales en `e2e/app-shell.e2e.ts` y en `playwright.config.ts` que `npm run typecheck` falla.
6. [x] Actualizar el README del frontend, el glosario, la guía senior y el plan anterior.
7. [x] Ejecutar `npm run verify` completo.

## Pasos ejecutados

1. Se amplió `spec-typecheck.spec.ts` (`NFR-TST-002`), que ahora tiene 4 pruebas:
   - el script `typecheck` es exactamente `tsc -p tsconfig.spec.json --noEmit && tsc -p tsconfig.e2e.json --noEmit`;
   - `lint` termina con `&& npm run typecheck` y `verify` empieza con `npm run lint`;
   - `tsconfig.spec.json` se lee sin errores, tiene `strict` y su lista de archivos contiene todos los `*.spec.ts` de `src/`;
   - `tsconfig.e2e.json` se lee sin errores, tiene `strict` y su lista de archivos contiene todos los `.ts` de `e2e/` y `playwright.config.ts`.

   Antes del cambio fallaron la primera y la cuarta; las otras dos pasaron.
2. Se creó `tsconfig.e2e.json`. `npx tsc -p tsconfig.e2e.json --noEmit` dio código de salida 0, **ningún error**; con `--listFilesOnly` se confirmó que incluye `e2e/app-shell.e2e.ts` y `playwright.config.ts`. No hubo que corregir nada, ni usar `any` ni `@ts-ignore`.
3. Se agregó el segundo paso al script `typecheck`. Las 4 pruebas pasaron.
4. Prueba del chequeo: se añadió `export const typeProbe: number = 'text';` a cada archivo, de uno en uno.
   - `e2e/app-shell.e2e.ts`: `npm run typecheck` falló (código 2, `e2e/app-shell.e2e.ts(35,14): error TS2322: Type 'string' is not assignable to type 'number'.`).
   - `playwright.config.ts`: falló igual (código 2, `playwright.config.ts(32,14): error TS2322`).

   Se restauraron los dos archivos; `git status` no los muestra cambiados y `npm run typecheck` volvió a dar código 0.

`tsconfig.e2e.json` no afecta a otras herramientas: ESLint no usa `parserOptions.project`, `ng build` usa `tsconfig.app.json` y Jest usa `tsconfig.spec.json`.

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `frontend/tsconfig.e2e.json` | Nuevo |
| `frontend/package.json` | Segundo paso en el script `typecheck` |
| `frontend/src/checks/quality/spec-typecheck.spec.ts` | Cuarta prueba y ayudantes compartidos |
| `frontend/README.md` | Tabla de comandos y viñeta de la sección de idioma y estilo |
| `docs/GLOSARIO-TECNICO.md` | Entrada `tsc` |
| `docs/GUIA-SENIOR.md` | Tema 4.3: Playwright tampoco verifica tipos |
| `docs/planes/BUILD-frontend-spec-typecheck.md` | El pendiente apunta a este plan |
| `docs/planes/BUILD-frontend-e2e-typecheck.md` | Este plan |

## Resultados

En el equipo del desarrollador (Windows, Node 26), desde `frontend/`, `npm run verify` dio código de salida 0:

- Lint completo: ESLint, cspell (40 archivos, sin problemas), Prettier y los dos pasos de `typecheck`, todos sin errores.
- Build de producción correcto.
- `ng test --coverage`: 16 suites y 312 pruebas aprobadas (311 anteriores y la nueva de `spec-typecheck.spec.ts`), con cobertura de 100 % en sentencias, ramas, funciones y líneas.
- Playwright: 4 aprobadas.

El backend no cambia.

## Riesgos y pendientes

- Ninguno nuevo. `npm run lint` tarda un poco más, porque compila también las pruebas de principio a fin.

## Commit sugerido

```
git commit -m "build(NFR-TST-002): type-check e2e tests and Playwright config"
```
