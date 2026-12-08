# Plan ejecutado — Verificación de tipos de las pruebas del frontend

**Requisito:** [NFR-TST-002](../requisitos/00-no-funcionales.md#nfr-tst-002--pruebas-del-frontend)  
**Parte:** frontend  
**Fecha:** 2026-12-07  
**Estado:** terminado; todas las pruebas pasan.

## Objetivo

Que un error de tipos dentro de un `*.spec.ts` haga fallar `npm run verify`. Hasta ahora no fallaba en ninguna parte, por dos motivos:

- Jest compila cada archivo por separado y sin revisar tipos: `isolatedModules` viene de `tsconfig.json` (ver el paso 7 del [plan de NFR-DATA-001, frontend](NFR-DATA-001-frontend.md)).
- `ng build` usa `tsconfig.app.json`, que excluye las pruebas.

El riesgo se detectó durante `NFR-DATA-001`, y el responsable aprobó tratarlo después de [reorganizar `src/`](REFACTOR-frontend-src-layout.md).

## Decisiones aprobadas

| Tema | Decisión | Motivo |
|---|---|---|
| Comando | Script `typecheck`: `tsc -p tsconfig.spec.json --noEmit`, con el TypeScript local. | Usa la misma configuración estricta de las pruebas y no genera archivos. |
| Dónde corre | Al final de `npm run lint` (`... && npm run typecheck`), así que `npm run verify` y el job `frontend` de la verificación automática lo ejecutan. | No agrega un comando nuevo al flujo. |
| Rama | `build/frontend-spec-typecheck`, desde `main` con la reorganización integrada (PR #6). | |
| Protección | `src/checks/quality/spec-typecheck.spec.ts`. | Que nadie quite el paso ni deje pruebas fuera del `tsconfig` sin que falle el build. |

## Tareas

1. [x] Comprobar que `origin/main` contiene la reorganización (`731a7bc`, PR #6), avanzar `main` y crear la rama.
2. [x] Ejecutar el chequeo y listar los errores reales.
3. [x] Escribir primero `spec-typecheck.spec.ts` y verlo fallar.
4. [x] Agregar el script y llamarlo desde `lint`.
5. [x] Comprobar con un error de tipos temporal que `npm run lint` falla.
6. [x] Actualizar el README del frontend, el glosario y la guía senior.
7. [x] Ejecutar `npm run verify` completo.

## Pasos ejecutados

1. `npx tsc -p tsconfig.spec.json --noEmit`, antes de cualquier cambio: código de salida 0, **ningún error**. Con `--listFilesOnly` se confirmó que el programa incluye los 15 `*.spec.ts` de `src/` (los de `app/` y los de `checks/`), `main.spec.ts` y los archivos de la aplicación que importan. `tsconfig.spec.json` ya incluía `src/**/*.spec.ts` con los tipos de `jest` y `node`, y hereda `strict` de `tsconfig.json`; no se cambió.
2. Se escribió `spec-typecheck.spec.ts` (`NFR-TST-002`), con 3 pruebas:
   - el script `typecheck` es exactamente `tsc -p tsconfig.spec.json --noEmit`;
   - `lint` termina con `&& npm run typecheck` y `verify` empieza con `npm run lint`;
   - `tsconfig.spec.json` se lee sin errores, tiene `strict` y su lista de archivos contiene todos los `*.spec.ts` de `src/`.

   Antes de agregar el script fallaron las 2 primeras; la tercera pasó porque la configuración ya era correcta.
3. Se agregó `typecheck` a `package.json` y se llamó al final de `lint`.
4. Prueba del chequeo: se añadió a `main.spec.ts` un `const typeProbe: number = 'text';`. `npm run typecheck` falló (código 2, `src/main.spec.ts(34,7): error TS2322: Type 'string' is not assignable to type 'number'.`) y `npm run lint` también (código 2). Se restauró el archivo; `git diff` no muestra cambios en él.

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `frontend/package.json` | Script `typecheck` y su llamada al final de `lint` |
| `frontend/src/checks/quality/spec-typecheck.spec.ts` | Nuevo |
| `frontend/README.md` | Tabla de comandos, sección "Revisar idioma, estilo, capas y tipos de las pruebas" y viñeta en la sección de idioma y estilo |
| `docs/GLOSARIO-TECNICO.md` | Nuevos: `tsc` e `isolatedModules` |
| `docs/GUIA-SENIOR.md` | Tema 4.3: Jest no verifica tipos y `tsc` sí |
| `docs/planes/BUILD-frontend-spec-typecheck.md` | Este plan |

## Resultados

En el equipo del desarrollador (Windows, Node 26), desde `frontend/`, `npm run verify` dio código de salida 0:

- Lint completo, con `typecheck` al final: ESLint, cspell (40 archivos, sin problemas), Prettier y `tsc -p tsconfig.spec.json --noEmit`, todos sin errores.
- Build de producción correcto.
- `ng test --coverage`: 16 suites y 311 pruebas aprobadas (308 anteriores y 3 de `spec-typecheck.spec.ts`), con cobertura de 100 % en sentencias, ramas, funciones y líneas.
- Playwright: 4 aprobadas.

El backend no cambia.

## Riesgos y pendientes

- `e2e/*.e2e.ts` y `playwright.config.ts` no están en `tsconfig.spec.json`, así que este paso tampoco revisa sus tipos. Playwright los compila sin verificar tipos. Resuelto en [BUILD-frontend-e2e-typecheck](BUILD-frontend-e2e-typecheck.md) con `tsconfig.e2e.json`.
- `npm run lint` tarda unos segundos más, porque compila las pruebas completas.

## Commit sugerido

```
git commit -m "build(NFR-TST-002): type-check frontend spec files in lint"
```
