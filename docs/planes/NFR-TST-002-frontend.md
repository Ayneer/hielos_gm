# Plan ejecutado — NFR-TST-002 · Pruebas del frontend

**Requisito:** [NFR-TST-002](../requisitos/00-no-funcionales.md#nfr-tst-002--pruebas-del-frontend)  
**Parte:** frontend  
**Fecha:** 2026-12-07  
**Estado:** infraestructura terminada; todas las pruebas pasan. La parte frontend sigue `[ ] pendiente` hasta que existan las pruebas de principio a fin de los flujos críticos.

## Criterio de aceptación

Pruebas unitarias y de componentes con al menos 80 % de líneas y ramas de todo el código, con el 100 % como meta; flujos críticos (vender, cobrar, producir y cerrar la migración) probados de principio a fin.

Parte frontend: Jest para unidades y componentes; Playwright para flujos críticos; reporte de cobertura que falla por debajo de 80 %. Pruebas: el propio reporte de cobertura.

## Alcance aprobado

Los flujos de vender, cobrar, producir y cerrar la migración todavía no existen. Este plan monta solo la infraestructura:

1. Umbral de 80 % de líneas y ramas en Jest para todo el frontend, que hace fallar `npm run verify` y `ng test --coverage`, con una prueba que demuestra que falla por debajo.
2. Playwright instalado y configurado, con un comando npm y una prueba de principio a fin de humo: la aplicación carga y muestra su estructura.

Las pruebas de principio a fin de cada flujo crítico quedan a cargo del requisito funcional que lo construye. La parte frontend de `NFR-TST-002` sigue `[ ] pendiente` hasta que existan.

## Decisiones aprobadas

| Tema | Decisión | Motivo |
|---|---|---|
| Dónde vive la regla | `frontend/jest.config.js`, que `@angular-builders/jest` lee por defecto, sin cambiar `angular.json`. Exporta también el umbral para que la prueba de la regla use el mismo valor. | Un solo lugar; la prueba usa la regla real y no una copia. |
| Alcance de la cobertura | `collectCoverageFrom` con todo `src/**/*.ts` salvo las pruebas (`*.spec.ts`), la regla propia de ESLint (`eslint-rules/`) y los archivos de configuración propios (`*.config.js`, `*.config.ts`). Un archivo que ninguna prueba carga cuenta como no cubierto. | La regla es de todo el proyecto, sin exclusiones. |
| Umbral | `coverageThreshold.global` con 80 % de líneas y 80 % de ramas. | 80 % mínimo; 100 % como meta. |
| Cuándo se mide | `verify` pasa a `ng test --coverage`; se ajusta la prueba de `NFR-FE-001` que fija el texto de `verify`. | Así `npm run verify` falla por debajo de 80 %. |
| `src/main.ts` | Se mide y se cubre con una prueba que arranca la aplicación por `main.ts`, y otra para el error de arranque. | Igual que `main` en el backend (`NFR-TST-001`). |
| Prueba de la regla | `coverage-gate.spec.ts` ejecuta Jest en otro proceso sobre un proyecto de ejemplo (`tests/nfr-tst-002/coverage-fixture/`) que usa el mismo umbral, y comprueba que falla con 75 % de líneas, que falla con 78 % de ramas y que pasa justo en 80 % y en 100 %. También comprueba que la configuración real mide todo el código. | El criterio pide un reporte que falle; hay que demostrar que falla. |
| Playwright | `@playwright/test` 1.65.2 con versión exacta; `playwright.config.ts` y carpeta `e2e/`; script `npm run e2e`. Levanta `ng serve` en un puerto propio y usa Chromium en escritorio y en celular emulado. | Última versión estable. Un solo navegador que instalar. |
| Prueba de humo | `e2e/app-shell.e2e.ts`: la aplicación carga, muestra el encabezado "Hielos G&M" y el texto de bienvenida, sin errores en la consola. Los archivos de Playwright usan la extensión `.e2e.ts` para que Jest no los tome. | Comprueba que la infraestructura funciona de punta a punta. |
| E2E en `verify` | `verify` termina con `npm run e2e`. Hace falta `npx playwright install chromium` una vez por equipo. | Un solo comando corre todas las pruebas. |
| Ficha | La parte frontend queda `[ ] pendiente`, con una línea de lo hecho y lo que falta. Los FR de los flujos críticos (`FR-COM-006`, `FR-FIN-003`, `FR-INV-001` y `FR-MIG-006`) agregan la prueba de principio a fin en su parte frontend. | El README de requisitos solo define dos estados; no se marca como hecho lo que no se probó. |
| Vulnerabilidades | `npm audit` debe seguir en 0 y los `overrides` no cambian. | Regla del README del frontend. |

## Tareas

1. [x] Registrar este plan.
2. [x] Escribir primero `coverage-gate.spec.ts`, el proyecto de ejemplo y `main.spec.ts`, y comprobar que fallan.
3. [x] Implementar `jest.config.js` y cambiar `verify`.
4. [x] Escribir primero la prueba de humo y la prueba de la configuración de Playwright, y comprobar que fallan.
5. [x] Instalar y configurar Playwright; agregar `npm run e2e` a `verify`; ignorar sus reportes en `.gitignore`.
6. [x] Ejecutar `npm run verify` completo y `npm audit`.
7. [x] Actualizar el README del frontend, el README de la raíz, el glosario técnico, la guía senior y las fichas.
8. [x] Completar este plan con los resultados reales y el commit sugerido.

## Pasos ejecutados

1. Se leyeron `PROJECT_RULES.md`, la ficha, ADR-001, el plan de `NFR-TST-001` y la configuración del frontend. La dependencia `NFR-FE-001` está terminada. Antes del cambio: 159 pruebas, 100 % de cobertura sobre los archivos que las pruebas cargaban; `src/main.ts` no se medía.
2. Se escribieron primero `coverage-gate.spec.ts` y el proyecto de ejemplo, sin `jest.config.js`: las 8 pruebas fallaron. `main.spec.ts` pasó desde el principio porque prueba código que ya existía; su objetivo es que `main.ts` cuente en la cobertura.
3. Se implementó `jest.config.js`. Ajustes encontrados al implementar:
   - `@angular-builders/jest` lee `jest.config.js` por defecto (opción `config`), así que no hizo falta cambiar `angular.json`. Sus `testMatch` toman cualquier `*.spec.ts` o `*.test.js` del proyecto; por eso `testPathIgnorePatterns` deja fuera `tests/` y `e2e/`.
   - El mensaje de Jest 30 es `Coverage for lines (75%) does not meet "global" threshold (80%)`. El escenario de líneas quedó en 75 % (9 de 12) y no en 73 %, porque Jest cuenta `'use strict'` como una línea.
   - ESLint marcaba `test`, `expect` y `process` en los archivos de ejemplo; se agregó un bloque para `tests/**/*.js` con esos globales.
4. Comprobación en el proyecto real: `npx ng test --coverage --test-path-patterns=app.spec` termina con código 1 y `Coverage for lines (9.24%) does not meet "global" threshold (80%)`.
5. Se escribieron primero `e2e/app-shell.e2e.ts` y `e2e-setup.spec.ts`: las 8 pruebas de configuración fallaron, porque no existían `playwright.config.ts`, el paquete `@playwright/test`, el script `e2e` ni las entradas de `.gitignore`.
6. Se instaló `@playwright/test` 1.65.2. `@playwright/test` no carga dentro del entorno jsdom de Jest (`Class extends value undefined`); `e2e-setup.spec.ts` lee la lista real de dispositivos en otro proceso de Node y reemplaza `defineConfig` por una función identidad.
7. La prueba de humo se comprobó en rojo: con el encabezado cambiado a "Otro nombre", las pruebas fallan con `Expected: "Hielos G&M"`. Se restauró el archivo.
8. Se ejecutó todo en el equipo del desarrollador.

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `frontend/jest.config.js` | Nuevo: `collectCoverageFrom`, `coverageThreshold` (80 % de líneas y ramas) y `testPathIgnorePatterns` |
| `frontend/playwright.config.ts` | Nuevo: carpeta `e2e`, `*.e2e.ts`, `ng serve` en el puerto 4300, proyectos `desktop` y `mobile`, comportamiento con `CI` |
| `frontend/e2e/app-shell.e2e.ts` | Nuevo: prueba de humo |
| `frontend/src/coverage-gate.spec.ts` | Nuevo |
| `frontend/src/e2e-setup.spec.ts` | Nuevo |
| `frontend/src/main.spec.ts` | Nuevo |
| `frontend/tests/nfr-tst-002/coverage-fixture/**` | Nuevo proyecto de ejemplo (configuración y 4 escenarios) |
| `frontend/src/project-setup.spec.ts` | El texto esperado de `verify` incluye `--coverage` y `npm run e2e` |
| `frontend/package.json` y `package-lock.json` | `@playwright/test` 1.65.2; scripts `e2e`, `verify` y `lint` (Prettier revisa también los archivos nuevos). `overrides` sin cambios |
| `frontend/eslint.config.js` | Globales de Jest y Node para `tests/**/*.js` |
| `frontend/cspell.json` | Revisa también `*.ts` de la raíz, `e2e/` y `tests/` |
| `frontend/.gitignore` | `/test-results` y `/playwright-report` |
| `frontend/README.md`, `README.md` | Umbral de cobertura, Playwright, `npm run e2e`, instalación del navegador y `verify` |
| `docs/GLOSARIO-TECNICO.md` | Nuevos: jsdom, prueba de humo, prueba de principio a fin; actualizados: Jest, Playwright, umbral de cobertura |
| `docs/GUIA-SENIOR.md` | Tema 5.4 con la parte frontend; nuevo tema 5.6 (Playwright) |
| `docs/requisitos/00-no-funcionales.md` | Línea de avance en la parte frontend de `NFR-TST-002`, que sigue `[ ] pendiente` |
| `docs/requisitos/04`, `05`, `06` y `07` | `FR-INV-001`, `FR-COM-006`, `FR-FIN-003` y `FR-MIG-006` piden su prueba de principio a fin con Playwright |
| `docs/planes/NFR-TST-002-frontend.md` | Este plan |

## Criterio de aceptación y pruebas

| Criterio | Prueba |
|---|---|
| Jest para unidades y componentes | Las 8 suites de `src/` (`app.spec.ts` renderiza el componente raíz) |
| El reporte falla por debajo de 80 % de líneas | `coverage-gate.spec.ts`: `NFR-TST-002 fails when line coverage is below 80 %` (75 %) |
| El reporte falla por debajo de 80 % de ramas | `coverage-gate.spec.ts`: `NFR-TST-002 fails when branch coverage is below 80 %` (77,77 %) |
| 80 % justo pasa; 100 % pasa | `NFR-TST-002 passes with exactly 80 % of lines and branches`, `NFR-TST-002 passes with full coverage` |
| La regla es de todo el proyecto, sin exclusiones | `NFR-TST-002 requires 80 % of lines and branches for the whole project`, `NFR-TST-002 measures every source file, including files no test loads`, `NFR-TST-002 keeps sample projects and browser tests out of the unit test run` |
| `npm run verify` falla por debajo de 80 % | `NFR-TST-002 measures coverage in the verification command` y `NFR-FE-001 offers one command that builds for production and runs the tests`; comprobado en el proyecto real con código de salida 1 |
| `main.ts` se mide y se prueba | `main.spec.ts`: `NFR-TST-002 boots the application from main.ts`, `NFR-TST-002 reports a failed start on the console` |
| Playwright instalado y configurado | `e2e-setup.spec.ts` (8 pruebas: versión exacta, script, carpeta, servidor, escritorio y celular, sin `CI`, con `CI`, reportes ignorados) |
| La aplicación carga y muestra su estructura en un navegador real | `e2e/app-shell.e2e.ts`: `NFR-TST-002 loads the application and shows its layout in Spanish`, `NFR-TST-002 keeps the layout on an unknown address`, en `desktop` y `mobile` |
| El sistema cumple el mínimo | `ng test --coverage` dentro de `npm run verify`: 100 % de líneas y ramas |
| Flujos críticos de principio a fin | **Pendiente**: `FR-COM-006`, `FR-FIN-003`, `FR-INV-001` y `FR-MIG-006` |

## Resultados

En el equipo del desarrollador (Windows, Node 26.14.0, npm 11.21.3), desde `frontend/`:

- `npm ci`: 1 292 paquetes, `found 0 vulnerabilities`.
- `npx playwright install chromium`: Chrome Headless Shell 159.0.8154.6.
- `npm audit`: `found 0 vulnerabilities`. Los `overrides` no cambiaron.
- `npm run verify`: código de salida 0.
  - ESLint sin errores; cspell revisó 28 archivos sin problemas; Prettier sin cambios.
  - Build de producción: paquete inicial de 424,95 kB.
  - Jest: 8 suites, 177 pruebas, 0 fallos, en 19 s.
  - Cobertura de todo el proyecto: 100 % de sentencias, ramas, funciones y líneas (`eslint.config.js`, `jest.config.js`, `playwright.config.ts`, `eslint-rules/layer-naming.js`, `src/main.ts`, `app.config.ts`, `app.routes.ts` y `app.ts`).
  - Playwright: 4 pruebas pasaron en 5,3 s (2 en `desktop` y 2 en `mobile`).
- `npx ng test --coverage --test-path-patterns=app.spec`: código de salida 1, con `Coverage for branches (0%)` y `Coverage for lines (9.24%) does not meet "global" threshold (80%)`.

En una copia en Linux con Node 26.14.0 se obtuvieron los mismos 177 pruebas y 100 % de cobertura; las pruebas de Playwright pasaron allí con el Chrome del sistema, porque la descarga del navegador estaba bloqueada.

## Riesgos y pendientes

- Faltan las pruebas de principio a fin de vender, cobrar, producir y cerrar la migración; se escriben con `FR-COM-006`, `FR-FIN-003`, `FR-INV-001` y `FR-MIG-006`. Hasta entonces la parte frontend de `NFR-TST-002` no se marca como hecha.
- Jest no tiene una advertencia por debajo de 100 %, como la del backend; el porcentaje se ve en la tabla del reporte.
- `npm run verify` necesita `npx playwright install chromium` una vez por equipo y después de cada actualización de `@playwright/test`. En la verificación automática el job `frontend` instala el navegador con `npx playwright install --with-deps chromium` ([NFR-TST-003](NFR-TST-003-frontend.md)).
- La prueba de humo no se ejecutó en macOS.
- La trazabilidad del frontend (cada prueba empieza con un ID de requisito) es una convención que hoy se cumple, pero no la verifica una regla automática como `TestTraceabilityRules` en el backend.
- `ts-jest` avisa que la opción `isolatedModules` que fija `@angular-builders/jest` está obsoleta; no afecta los resultados.

## Commit sugerido

```
git add README.md docs frontend
git commit -m "test(NFR-TST-002): enforce frontend coverage threshold and add Playwright"
```
