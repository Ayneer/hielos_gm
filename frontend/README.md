# Frontend — Hielos G&M

Aplicación Angular 22 del sistema de Hielos G&M. La arquitectura está en [ADR-001](../docs/adr/ADR-001-arquitectura-base.md) y las convenciones del repositorio en [PROJECT_RULES](../docs/PROJECT_RULES.md). El índice general del repositorio está en el [README de la raíz](../README.md).

## Requisitos

- **Node.js 26**, fijado en `.nvmrc` y en `engines` de `package.json`. npm rechaza instalar con una versión menor (`engine-strict` en `.npmrc`) y guarda versiones exactas (`save-exact`).
- **npm**: `packageManager` en `package.json` indica `npm@11.21.3`.
- No hace falta instalar Angular CLI de forma global: los comandos usan la copia local de `node_modules` mediante `npm run` o `npx`.

## Antes de cualquier comando: entrar a `frontend/`

**Todos los comandos de este README se ejecutan dentro de la carpeta `frontend/`**, porque ahí están `package.json` y `node_modules`. Si se ejecutan desde la raíz del repositorio, npm falla con `ENOENT: no such file or directory, open '...\package.json'`.

Desde la raíz del repositorio (`hielos-gm/`):

```bash
cd frontend
```

O con la ruta completa, desde cualquier carpeta (ajusta la ruta a tu equipo):

```powershell
cd F:\Estudio\hielos-gm\frontend
```

Los comandos son iguales en Windows (PowerShell o `cmd`), Linux y macOS.

## Comandos

### Resumen

Desde `frontend/`:

| Acción | Comando |
|---|---|
| Instalar dependencias | `npm ci` |
| Ejecutar en local | `npm start` |
| Probar | `npm test` |
| Probar con cobertura | `npx ng test --coverage` |
| Revisar idioma, estilo y capas | `npm run lint` |
| Construir para producción | `npm run build` |
| Verificar todo (revisión, build y pruebas) | `npm run verify` |

### Instalar dependencias

Instala exactamente las versiones del `package-lock.json`, sin modificarlo. Hay que ejecutarlo la primera vez y cada vez que cambie el `package-lock.json`:

```bash
npm ci
```

Usa `npm install` solo para agregar o actualizar una dependencia a propósito, porque reescribe el `package-lock.json`.

### Ejecutar

```bash
npm start
```

Ejecuta `ng serve` con la configuración `development`. La aplicación queda en http://localhost:4200 y se recarga al guardar un archivo. Se detiene con `Ctrl+C`.

### Probar

Ejecuta todas las pruebas unitarias una vez, con Jest:

```bash
npm test
```

Equivale a `npx ng test`.

### Probar con cobertura

```bash
npx ng test --coverage
```

También funciona `npm test -- --coverage`. Al terminar se imprime en la consola una tabla con el porcentaje de sentencias, ramas, funciones y líneas por archivo.

Dónde queda el reporte (desde `frontend/`):

| Formato | Ruta |
|---|---|
| HTML | `coverage/lcov-report/index.html` |
| LCOV | `coverage/lcov.info` |
| Clover (XML) | `coverage/clover.xml` |
| JSON | `coverage/coverage-final.json` |

Abrir el reporte HTML:

```bash
xdg-open coverage/lcov-report/index.html   # Linux
open coverage/lcov-report/index.html       # macOS
```

```powershell
start coverage\lcov-report\index.html
```

El frontend todavía no hace fallar la ejecución por debajo de 80 %: ese umbral se configura con `NFR-TST-002` ([fichas de requisitos](../docs/requisitos/README.md)).

### Revisar idioma, estilo y capas

```bash
npm run lint
```

Ejecuta ESLint, cspell y Prettier, en ese orden, y falla ante cualquier problema. El detalle está en [Idioma, estilo, nombres por capa y límites entre módulos](#idioma-estilo-nombres-por-capa-y-límites-entre-módulos).

### Construir

Build de producción (la configuración por defecto de `angular.json`, con *output hashing* y límites de tamaño):

```bash
npm run build
```

El resultado queda en `dist/frontend/browser/`: `index.html`, los `.js` y `.css` con hash en el nombre y los archivos de `public/`. Las licencias de terceros quedan en `dist/frontend/3rdpartylicenses.txt`.

El build falla si el paquete inicial pasa de 1 MB o el estilo de un componente pasa de 8 kB, y advierte desde 500 kB y 4 kB.

Otras variantes:

| Acción | Comando |
|---|---|
| Build de desarrollo (sin optimizar, con *source maps*) | `npx ng build --configuration development` |
| Build de desarrollo que se repite al guardar | `npm run watch` |

### Verificar todo

Es el comando que debe pasar antes de entregar un cambio:

```bash
npm run verify
```

Ejecuta, en orden y deteniéndose en el primer error: `npm run lint`, `ng build --configuration production` y `ng test`. No mide cobertura; para eso se usa `npx ng test --coverage`.

## Versiones

| Componente | Versión |
|---|---|
| Node.js | 26 (probado con 26.14.0) |
| Angular y Angular CLI | 22.3 |
| TypeScript (estricto) | 6.0.3 |
| Bootstrap | 5.3.9 |
| Jest | 30.5.2 |
| `@angular-builders/jest` | 22.0.1 |
| `jest-preset-angular` | 17.0.3 |
| ESLint | 10.16.0 |
| `angular-eslint` | 22.8.0 |
| `typescript-eslint` | 8.75.0 |
| cspell y `@cspell/dict-es-es` | 10.7.0 y 3.0.9 |
| Prettier y `eslint-config-prettier` | 3.10.2 y 10.1.9 |
| `eslint-plugin-boundaries` | 7.4.5 |

Las pruebas unitarias usan Jest mediante `@angular-builders/jest`, porque Angular 22 trae Vitest por defecto y ya no ofrece Jest de forma oficial. La interfaz usa `lang="es"` y el locale `es-CO`.

## Vulnerabilidades de dependencias

`npm audit` debe terminar en `found 0 vulnerabilities`. Ninguna dependencia de producción (las que llegan al navegador) tiene avisos; los que han aparecido vienen de herramientas de desarrollo y se corrigen con `overrides` en `package.json`, que fuerzan una versión corregida de una dependencia transitiva sin cambiar las versiones fijadas arriba:

| Paquete | Versión forzada | Quién lo trae | Motivo |
|---|---|---|---|
| `http-proxy-middleware` | 4.2.2 | `@angular-devkit/build-angular` (requerido por `@angular-builders/jest`) | Corrige [GHSA-hvp5-3mrg-q5hg](https://github.com/advisories/GHSA-hvp5-3mrg-q5hg) (alta). Cambio de parche. |
| `terser` | 5.51.4 | `@angular-devkit/build-angular` y Vite | Corrige [GHSA-6jpm-p5cq-9q44](https://github.com/advisories/GHSA-6jpm-p5cq-9q44). Cambio de parche. |
| `glob` | 14.0.8 | Jest 30.5 (`jest-config`, `jest-runtime`, `@jest/reporters`) y `test-exclude` | Corrige GHSA-3g3m-2fjr-6pw4, GHSA-qxr8-q827-836c y GHSA-c6wh-w8c3-cv3g. Sube de 13 a 14 con la misma API. |
| `minimatch` | 11.0.11 | `glob` y `test-exclude` (cobertura de Jest) | Corrige GHSA-g3hv-75wg-m249 y GHSA-c859-jr93-m5j4. `glob` 14 ya lo exige. |

Revisar las vulnerabilidades:

```bash
npm audit
```

Reglas para mantenerlos:

- No usar `npm audit fix --force`: baja paquetes a versiones de otras versiones de Angular (por ejemplo `@angular-devkit/build-angular` 0.1000.8, de Angular 10) y rompe el stack.
- Cuando una versión nueva de Jest o de `@angular-devkit/build-angular` traiga ya la versión corregida, quitar el `override` correspondiente y comprobar que `npm audit` sigue en cero.
- Después de cambiar un `override`, ejecutar `npm install`, `npm ci`, `npm run verify` y `npx ng test --coverage` (la cobertura usa `test-exclude`, que depende de `glob` y `minimatch`).

## Idioma, estilo, nombres por capa y límites entre módulos

`npm run verify` empieza con `npm run lint`, que falla ante cualquier problema (`NFR-MNT-001` y `NFR-MNT-002`).

- **ESLint** ([configuración](eslint.config.js)): nombres en `camelCase`, `PascalCase` o `UPPER_CASE` según el tipo, sin `snake_case` y solo con caracteres ASCII (sin tildes ni `ñ`); selectores de componentes y directivas con el prefijo `app`; reglas recomendadas de TypeScript, de plantillas y de accesibilidad.
- **Regla de capas** ([`eslint-rules/layer-naming.js`](eslint-rules/layer-naming.js)): carpetas permitidas y nombres de archivo y de clase de [ADR-001, sección 2](../docs/adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture), por ejemplo `*.use-case.ts` con clase `*UseCase` o `<module>.config.ts` con `provide<Module>Feature()`. La tabla de carpetas y sufijos está en `eslint.config.js`; para cambiarla no hace falta tocar la regla.
- **Límites entre módulos** (`eslint-plugin-boundaries`, en `eslint.config.js`): cada archivo de `src/app` se clasifica por carpeta y módulo, y solo se permiten los imports de la tabla de [ADR-001, sección 2](../docs/adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture). Un módulo de `features/` no importa archivos de otro; desde fuera solo se entra a un módulo con un `import()` dinámico de su `<module>.routes.ts` (carga diferida), y el `model` no usa paquetes como `@angular/*` o `rxjs`.
- **cspell** ([configuración](cspell.json)): identificadores y comentarios con palabras en inglés; el texto visible entre etiquetas de las plantillas, en español. No revisa los textos entre comillas del código ni los atributos visibles como `placeholder`. Es una revisión aproximada y no reemplaza la revisión de código.
- **Prettier**: formato uniforme del código (`src/`, salvo `index.html`, y los archivos de configuración de la revisión).

Corregir el formato de Prettier automáticamente:

```bash
npx prettier --write "src/**/*.{ts,html,scss}" "!src/index.html" eslint-rules eslint.config.js cspell.json
```
