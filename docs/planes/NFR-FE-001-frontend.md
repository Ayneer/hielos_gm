# Plan ejecutado — NFR-FE-001 · Creación del proyecto frontend

**Requisito:** [NFR-FE-001](../requisitos/00-no-funcionales.md#nfr-fe-001--creación-del-proyecto-frontend)  
**Parte:** frontend  
**Fecha:** 2026-12-05  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Proyecto en `frontend/` con Angular 22. Instala, compila y prueba desde un equipo limpio con las versiones fijadas.

## Decisiones aprobadas antes de empezar

| Tema | Decisión | Motivo |
|---|---|---|
| Dependencia `NFR-MNT-001` | Se implementa `NFR-FE-001` primero y `NFR-MNT-001` (parte frontend) justo después. | La revisión automática de nombres de `NFR-MNT-001` necesita que el proyecto frontend exista. Mismo criterio que en [NFR-BE-001](NFR-BE-001-backend.md). |
| Node | 26 LTS, instalado con `winget` y fijado en `.nvmrc` y en `engines` de `package.json`. | Node no estaba instalado; Angular 22 exige Node 22.12 o superior. |
| Gestor de paquetes | npm con `package-lock.json` y `save-exact=true` en `.npmrc`. | Viene con Node; `npm ci` instala lo mismo en cualquier equipo. |
| Creación | Angular CLI 22, TypeScript estricto, enrutamiento y sin SSR. | El MVP funciona con conexión y no necesita render en servidor. |
| Estilos | Bootstrap 5.3.9 importado en SCSS; solo CSS por ahora. | Elección del negocio. Da la rejilla adaptable para celular, tablet y escritorio. La versión 6 está en alfa. |
| Pruebas unitarias | Jest con `@angular-builders/jest` y `jest-preset-angular`, en lugar de Vitest. | Elección del negocio. Se ajusta la ficha de [NFR-TST-002](../requisitos/00-no-funcionales.md#nfr-tst-002--pruebas-del-frontend). |
| Idioma y región | `lang="es"` y locale `es-CO` registrado. | Textos en español y formato colombiano desde el inicio. |
| Prefijo de selectores | `app` | Valor por defecto, en inglés según `NFR-MNT-001`. |
| OpenAPI y ADR | No se requieren. | El stack está acordado en [PROJECT_RULES](../PROJECT_RULES.md) y no se consume ningún endpoint. |

## Tareas

1. Instalar Node 26 LTS con `winget` y comprobar `node` y `npm`.
2. Crear `frontend/` con Angular CLI 22 (estricto, enrutamiento, SCSS, sin SSR) y fijar las dependencias a versiones exactas.
3. Reemplazar el ejecutor de pruebas por Jest (`@angular-builders/jest`, `jest-preset-angular`).
4. Agregar `.nvmrc`, `.npmrc` y `engines`.
5. Escribir primero las pruebas `NFR-FE-001` y comprobar que fallan.
6. Instalar Bootstrap 5.3.9, importarlo en SCSS, poner `lang="es"`, registrar `es-CO` y dejar un componente raíz mínimo con texto en español.
7. Agregar el script `npm run verify` (compilación de producción y pruebas).
8. Ejecutar `npm ci` y `npm run verify` desde cero, y todas las pruebas del backend.
9. Actualizar `README.md`, la ficha de `NFR-TST-002` (Jest) y marcar `[x] hecho` en la parte frontend de `NFR-FE-001` si todo pasa.
10. Completar este plan con los resultados reales.

## Pruebas previstas

| Criterio | Prueba |
|---|---|
| Arranque de la aplicación | El componente raíz se crea y muestra su contenido en español; una ruta inexistente no rompe el arranque. |
| Compilación de producción | `ng build` en configuración de producción. |
| TypeScript estricto | La configuración tiene `strict` activo; un error de tipos hace fallar la compilación. |
| Versiones fijadas | Ninguna dependencia usa rangos (`^`, `~`); `engines` exige Node 26 o superior. |
| Español y región | `lang="es"` en `index.html` y `LOCALE_ID` igual a `es-CO`. |

## Pasos ejecutados

1. Se instaló Node.js 26.14.0 LTS con `winget` (npm 11.21.3).
2. Se generó `frontend/` con `npx @angular/cli@22.3.0 new frontend --strict --routing --style=scss --ssr=false --skip-git`.
3. Se quitó Vitest y se instalaron Jest 30.5.2, `jest-preset-angular` 17.0.3, `@angular-builders/jest` 22.0.1 y sus dependencias `@angular-devkit/build-angular` 22.3.0 y `@angular/platform-browser-dynamic` 22.3.2. `ng test` usa el builder `@angular-builders/jest:run` en modo sin zonas.
4. Se instaló Bootstrap 5.3.9 y se agregaron `.nvmrc` (26) y `.npmrc` (`save-exact=true`, `engine-strict=true`).
5. Se escribieron las pruebas antes de la implementación y se comprobó que fallaban: 13 de 16 fallaron (las 3 que pasaban eran la creación del componente, el rechazo de un locale no registrado y la compilación de código bien tipado).
6. Se implementó: versiones exactas y `engines` en `package.json`, script `verify`, `strict: true` en `tsconfig.json`, `lang="es"` y título en `index.html`, Bootstrap en `styles.scss`, `es-CO` como `LOCALE_ID` con sus datos registrados, ruta comodín que redirige al inicio y un componente raíz mínimo con textos en español.
7. Se corrigió la prueba de compilación estricta, que pasaba sin compilar el archivo de prueba por una diferencia de separadores de ruta en Windows. Ahora falla si el archivo no se compila.
8. Se borró `node_modules`, se ejecutó `npm ci` y luego `npm run verify`. También se ejecutaron todas las pruebas del backend.
9. Se actualizaron el `README.md` de la raíz, la ficha de `NFR-TST-002` (Jest) y la parte frontend de `NFR-FE-001` (`[x] hecho`). El `README.md` generado en `frontend/` se reemplazó por uno en español que remite al de la raíz.

## Versiones fijadas

| Componente | Versión |
|---|---|
| Node.js | 26 (`engines: >=26.0.0`; probado con 26.14.0) |
| `@angular/*` (framework) | 22.3.2 |
| `@angular/cli`, `@angular/build`, `@angular-devkit/build-angular` | 22.3.0 |
| TypeScript | 6.0.3 |
| RxJS | 7.8.2 |
| Bootstrap | 5.3.9 |
| Jest y `jest-environment-jsdom` | 30.5.2 |
| `@angular-builders/jest` | 22.0.1 |
| `jest-preset-angular` | 17.0.3 |

El resto de dependencias directas también tiene versión exacta; las transitivas quedan fijadas en `package-lock.json`.

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `frontend/` (proyecto generado: `angular.json`, `tsconfig*.json`, `src/main.ts`, `public/`, `.vscode/`, `.editorconfig`, `.prettierrc`, `.gitignore`) | Nuevos |
| `frontend/package.json`, `frontend/package-lock.json` | Nuevos; versiones exactas, `engines` y `verify` |
| `frontend/.nvmrc`, `frontend/.npmrc` | Nuevos |
| `frontend/angular.json` | Builder de pruebas `@angular-builders/jest:run` |
| `frontend/tsconfig.json` | `strict: true` explícito |
| `frontend/tsconfig.spec.json` | Tipos de Jest y Node, `esModuleInterop` |
| `frontend/src/index.html` | `lang="es"` y título `Hielos G&M` |
| `frontend/src/styles.scss` | Importa Bootstrap |
| `frontend/src/app/app.config.ts` | `LOCALE_ID` `es-CO` y registro de sus datos |
| `frontend/src/app/app.routes.ts` | Ruta comodín al inicio |
| `frontend/src/app/app.ts`, `app.html` | Componente raíz mínimo en español con Bootstrap |
| `frontend/src/app/app.spec.ts` | Pruebas de arranque `NFR-FE-001` |
| `frontend/src/project-setup.spec.ts` | Pruebas de configuración `NFR-FE-001` |
| `frontend/README.md` | Reemplazado por un remite en español |
| `README.md` | Sección Frontend y estructura actualizada |
| `docs/requisitos/00-no-funcionales.md` | `NFR-FE-001` frontend `[x] hecho`; `NFR-TST-002` dice Jest; espacio doble corregido |
| `docs/requisitos/README.md` | Convención: todo plan lista sus tareas numeradas |
| `docs/planes/NFR-FE-001-frontend.md` | Nuevo (este plan) |

## Criterio de aceptación y pruebas

| Criterio | Prueba |
|---|---|
| Angular 22 en `frontend/` | `project-setup.spec.ts` › `NFR-FE-001 uses Angular 22` |
| Arranque de la aplicación | `app.spec.ts` › `creates the root component`, `renders the business name and a Spanish welcome text` |
| Arranque ante una URL inexistente (límite) | `app.spec.ts` › `keeps running when the URL does not match any route` |
| Compilación de producción | `npm run verify` ejecuta `ng build --configuration production`; `project-setup.spec.ts` › `offers one command that builds for production and runs the tests` |
| TypeScript estricto | `compiles with strict TypeScript`; errores: `rejects null assigned to a number`, `rejects implicit any parameters`; correcto: `accepts correctly typed code` |
| Versiones fijadas | `pins every dependency to an exact version`, `pins the Node version and refuses older engines` |
| Instala y prueba desde cero | `npm ci` con `node_modules` borrado y `npm run verify`; sin prueba automática propia |
| Diseño para celular, tablet y escritorio | `declares the page in Spanish and adapts to the device width` (`viewport`), `loads Bootstrap for the responsive layout` |
| Español y región | `uses the Colombian Spanish locale`, `formats numbers with the registered es-CO locale data`; error: `rejects a locale whose data was not registered` |

## Resultados

- `npm ci`: correcto (instalación desde `package-lock.json` con `node_modules` borrado).
- `npm run verify`: compilación de producción correcta (424,95 kB iniciales, 76,47 kB estimados de transferencia) y 16 de 16 pruebas aprobadas en 2 suites.
- `ng test --coverage`: 100 % de sentencias, ramas, funciones y líneas en `app.config.ts`, `app.routes.ts`, `app.ts` y `app.html`. No hay lógica de negocio todavía; el umbral obligatorio se configura en `NFR-TST-002`.
- Backend, `./gradlew build --rerun-tasks`: BUILD SUCCESSFUL; 8 pruebas, 0 fallos.

## Riesgos y pendientes

- Jest depende de paquetes de la comunidad (`@angular-builders/jest`, `jest-preset-angular`). Cada actualización de Angular depende de que publiquen versión compatible.
- `@angular-builders/jest` exige `@angular-devkit/build-angular` (basado en webpack) aunque la compilación usa `@angular/build`. `npm audit` reporta 21 vulnerabilidades (19 moderadas, 2 altas) en dependencias de desarrollo como `terser` y `minimatch`; la corrección automática propone bajar de versión. No afectan el paquete que llega al navegador, pero conviene revisarlas.
- ts-jest muestra un aviso de opción `isolatedModules` obsoleta que viene de la configuración del builder, no del proyecto.
- npm 11 bloquea los scripts de instalación de `esbuild`, `lmdb` y `msgpackr-extract` hasta aprobarlos (`npm install-scripts approve`). La compilación y las pruebas funcionan sin ellos.
- TypeScript 6 ya activa `strict` por defecto; las pruebas de errores de tipos pasan incluso sin la opción explícita. `strict: true` se dejó explícito y lo verifica su propia prueba.
- El rechazo de Node menor a 26 (`engine-strict`) se verificó por configuración, no instalando con un Node antiguo.
- Bootstrap se usa solo como CSS; los componentes con JavaScript se deciden cuando una pantalla los necesite. Los flujos en celular se prueban en `NFR-UX-003`.
- No se verificó en un equipo limpio distinto al del desarrollador.
- Siguiente requisito: `NFR-MNT-001` (parte frontend), y luego `NFR-TST-002`.
- Fuera de alcance: la ficha de `NFR-MNT-001` dice "[x] pendiente" en ambas partes y la de `NFR-BE-001` sigue "[ ] pendiente" aunque su plan dice terminado; falta `docs/adr/` y el `.gitignore` de la raíz; la carpeta no es un repositorio git.
