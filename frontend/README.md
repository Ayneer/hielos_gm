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
| Instalar el navegador de Playwright (una vez por equipo) | `npx playwright install chromium` |
| Ejecutar en local | `npm start` |
| Probar | `npm test` |
| Probar con cobertura y umbral de 80 % | `npx ng test --coverage` |
| Pruebas de principio a fin | `npm run e2e` |
| Revisar idioma, estilo, capas y tipos de las pruebas | `npm run lint` |
| Verificar solo los tipos de las pruebas y de la configuración de Playwright | `npm run typecheck` |
| Construir para producción | `npm run build` |
| Verificar todo (revisión, build, pruebas con cobertura y de principio a fin) | `npm run verify` |

### Instalar dependencias

Instala exactamente las versiones del `package-lock.json`, sin modificarlo. Hay que ejecutarlo la primera vez y cada vez que cambie el `package-lock.json`:

```bash
npm ci
```

Usa `npm install` solo para agregar o actualizar una dependencia a propósito, porque reescribe el `package-lock.json`.

Las pruebas de principio a fin necesitan el navegador Chromium de Playwright. Se descarga una vez por equipo, y otra vez cada vez que cambie la versión de `@playwright/test`:

```bash
npx playwright install chromium
```

En Linux, si faltan bibliotecas del sistema, `npx playwright install --with-deps chromium` también las instala.

### Ejecutar

```bash
npm start
```

Ejecuta `ng serve` con la configuración `development`. La aplicación queda en http://localhost:4200 y se recarga al guardar un archivo. Se detiene con `Ctrl+C`.

Las solicitudes a `/api` van al backend en http://localhost:8080 por el [proxy de desarrollo](../docs/GLOSARIO-TECNICO.md) de [`proxy.conf.json`](proxy.conf.json), así que el navegador ve un solo origen y no hace falta CORS. Para probar contra el backend real, arráncalo antes con el perfil `dev` ([README del backend](../backend/README.md)); su `APP_PUBLIC_URL` por defecto, http://localhost:4200, hace que los enlaces de los correos abran esta aplicación. Sin backend, las pantallas que llaman a la API muestran el error de conexión.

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

La ejecución **falla si las líneas o las ramas de todo el proyecto quedan por debajo de 80 %** (`NFR-TST-002`), con un mensaje como:

```text
Jest: Coverage for lines (75%) does not meet "global" threshold (80%)
```

El 100 % es la meta. La regla está en [`jest.config.js`](jest.config.js), que `@angular-builders/jest` lee solo, sin cambiar `angular.json`:

- `coverageThreshold`: 80 % de líneas y 80 % de ramas, sobre el total del proyecto.
- `collectCoverageFrom`: todo `src/**/*.ts` salvo las pruebas, la regla propia de ESLint (`eslint-rules/`) y los archivos de configuración (`*.config.js` y `*.config.ts`). Un archivo que ninguna prueba carga cuenta como no cubierto, en lugar de desaparecer del reporte. No se excluye código para llegar al número.
- `testPathIgnorePatterns`: el proyecto de ejemplo de `tests/` y las pruebas de `e2e/` no corren como pruebas unitarias.
- `transform`: pasa `isolatedModules: false` a `jest-preset-angular` solo para quitar el aviso `ts-jest[config] (WARN) The "ts-jest" config option "isolatedModules" is deprecated`. Ese aviso sale porque `@angular-builders/jest` 22.0.1 envía la opción obsoleta, y el builder combina este archivo con sus valores por defecto, así que la opción no se puede quitar, solo cambiar. Las pruebas siguen compilándose archivo por archivo, sin verificación de tipos, igual que antes, porque ts-jest toma `isolatedModules: true` de `tsconfig.json` (lo hereda `tsconfig.spec.json`). Esta entrada se borra cuando el builder deje de enviar la opción.

`src/checks/quality/coverage-gate.spec.ts` demuestra la regla: ejecuta Jest en otro proceso sobre el proyecto de ejemplo `tests/nfr-tst-002/coverage-fixture/`, con el mismo umbral, y comprueba que falla con 75 % de líneas y con 78 % de ramas, y que pasa con 80 % y con 100 %.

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

### Pruebas de principio a fin

```bash
npm run e2e
```

Ejecuta `playwright test` con [`playwright.config.ts`](playwright.config.ts):

- Corre los archivos `e2e/**/*.e2e.ts`. La extensión `.e2e.ts` evita que Jest los tome como pruebas unitarias.
- Levanta `ng serve` en http://localhost:4300 antes de empezar y lo apaga al terminar. Usa el puerto 4300 para no chocar con `npm start` (4200); si ya hay un servidor en el 4300, lo reutiliza.
- Corre cada prueba en Chromium de escritorio (`desktop`) y en Chromium emulando un celular Pixel 7 (`mobile`).
- Con la variable `CI` definida, por ejemplo en la verificación automática: no reutiliza el servidor, reintenta una vez una prueba fallida y rechaza las pruebas marcadas con `.only`.

Hoy existen la prueba de humo `e2e/app-shell.e2e.ts` (la aplicación abre, muestra el encabezado y el texto en español sin errores en la consola, y vuelve al inicio desde una dirección desconocida) `e2e/browser-storage.e2e.ts` (la aplicación no deja nada en el almacenamiento del navegador, `NFR-SEC-001`) y `e2e/mobile-online.e2e.ts` (menú según el tamaño de pantalla, sin desplazamiento horizontal, y franja mientras no hay conexión, `NFR-UX-003`). Los ayudantes de las pruebas van en `e2e/support/`, que Playwright no ejecuta como pruebas. Las pruebas de los flujos críticos (vender, cobrar, producir y cerrar la migración) se agregan con cada requisito funcional.

Variantes útiles:

| Acción | Comando |
|---|---|
| Solo escritorio o solo celular | `npm run e2e -- --project=desktop` o `npm run e2e -- --project=mobile` |
| Ver el navegador mientras corre | `npm run e2e -- --headed` |
| Modo interactivo para escribir y depurar pruebas | `npm run e2e -- --ui` |
| Abrir el último reporte HTML | `npx playwright show-report` |

Dónde quedan los resultados (desde `frontend/`, ignorados por git): el reporte HTML en `playwright-report/` y, si una prueba falla, su traza en `test-results/`. La traza se abre con `npx playwright show-trace <archivo>.zip`.

### Revisar idioma, estilo, capas y tipos de las pruebas

```bash
npm run lint
```

Ejecuta ESLint, cspell, Prettier y `npm run typecheck`, en ese orden, y falla ante cualquier problema. El detalle está en [Idioma, estilo, nombres por capa y límites entre módulos](#idioma-estilo-nombres-por-capa-y-límites-entre-módulos).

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
| Build de `qa` (como producción, con el archivo de entorno de `qa`) | `npx ng build --configuration qa` |

Cada ambiente tiene su archivo de entorno en `src/app/core/config/environments/` (`environment.ts` para `dev`, `environment.qa.ts` y `environment.pdn.ts`), con el nombre del ambiente y el nombre del negocio. `angular.json` cambia `environment.ts` por el del ambiente al compilar (`fileReplacements`): `--configuration production` usa el de `pdn` y `--configuration qa` el de `qa`; `ng serve` y las pruebas usan el de `dev`. El código lo lee con el token `APP_ENVIRONMENT` (`core/config/app-environment.ts`), nunca importando el archivo, y ninguna plantilla escribe el nombre del negocio a mano ([guía senior, 4.9](../docs/GUIA-SENIOR.md#49-ambientes-del-frontend-al-compilar)).

### Verificar todo

Es el comando que debe pasar antes de entregar un cambio:

```bash
npm run verify
```

Ejecuta, en orden y deteniéndose en el primer error: `npm run lint`, `ng build --configuration production`, `ng test --coverage` (falla por debajo de 80 % de líneas o ramas) y `npm run e2e`. Necesita el navegador de Playwright instalado (`npx playwright install chromium`).

## Verificación automática

En cada pull request y en cada push a `main`, el job `frontend` de GitHub Actions ([flujo de trabajo](../.github/workflows/verify.yml), [ADR-002](../docs/adr/ADR-002-verificacion-automatica.md)) ejecuta en Ubuntu, con la versión de Node de `.nvmrc` y la variable `CI=true`:

```bash
npm ci
npx playwright install --with-deps chromium
npm run verify
```

`--with-deps` instala también las bibliotecas del sistema que Chromium necesita en Linux; en un equipo de desarrollo basta `npx playwright install chromium`. Con `CI=true`, Playwright arranca un servidor nuevo, reintenta una vez y rechaza las pruebas marcadas con `.only` ([Pruebas de principio a fin](#pruebas-de-principio-a-fin)). Si el job falla, el reporte de Playwright queda como artefacto `playwright-report` en la página de la ejecución.

Para reproducir la verificación en local, desde `frontend/`:

```bash
npm ci
npx playwright install chromium
npm run verify
```

En PowerShell, para imitar también `CI`: `$env:CI = "true"; npm run verify` (y después `Remove-Item Env:CI`).

- **La regla tiene su propia prueba** (`src/checks/quality/continuous-verification.spec.ts`): lee `.github/workflows/verify.yml` con el paquete `yaml` y falla si el flujo deja de correr en pull requests o en `main`, filtra por rutas, cambia el nombre del check `frontend`, deja de usar `.nvmrc`, de ejecutar `npm ci`, la instalación de Chromium o `npm run verify` en `frontend/`, quita `CI` o ignora un fallo con `continue-on-error` o `|| true`. También falla si git ignora algún archivo de `src`, `e2e`, `tests`, `eslint-rules` o `public`, porque GitHub solo compila lo que está en git.
- **Bloqueo de la integración:** lo aplica un ruleset de GitHub sobre `main` que exige el check `frontend`; los pasos están en el [README de la raíz](../README.md#activar-el-bloqueo-en-github).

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
| `@playwright/test` (Chromium 159) | 1.65.2 |
| ESLint | 10.16.0 |
| `angular-eslint` | 22.8.0 |
| `typescript-eslint` | 8.75.0 |
| cspell y `@cspell/dict-es-es` | 10.7.0 y 3.0.9 |
| Prettier y `eslint-config-prettier` | 3.10.2 y 10.1.9 |
| `eslint-plugin-boundaries` | 7.4.5 |
| `yaml` (solo pruebas) | 2.9.1 |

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
- Después de cambiar un `override`, ejecutar `npm install`, `npm ci` y `npm run verify`, que ya incluye la cobertura (usa `test-exclude`, que depende de `glob` y `minimatch`).

## Organización de `src/`

En la raíz de `src/` solo están `main.ts`, `main.spec.ts` e `index.html` ([ADR-001, sección 2](../docs/adr/ADR-001-arquitectura-base.md#frontend)):

| Carpeta | Contenido |
|---|---|
| `src/app/` | La aplicación, con la estructura por capas de ADR-001 |
| `src/styles/` | Estilos globales (`styles.scss`, que importa Bootstrap; `angular.json` lo carga) |
| `src/checks/conventions/` | Pruebas de nombres, idioma, capas, límites entre módulos y de esta misma organización (`source-layout.spec.ts`) |
| `src/checks/quality/` | Pruebas del umbral de cobertura, de la configuración de Playwright y de la verificación automática |
| `src/checks/setup/` | Pruebas de la configuración del proyecto (Angular, TypeScript estricto, versiones fijadas, Bootstrap) |
| `src/checks/contracts/` | Pruebas del código frente al contrato OpenAPI |
| `src/checks/security/` | Pruebas de las reglas que protegen las contraseñas: consola y almacenamiento del navegador |
| `src/checks/ux/` | Pruebas de la interfaz: plantillas sin identificadores técnicos (`NFR-UX-001`) y aplicación solo con conexión, sin service worker (`NFR-UX-003`) |

Un archivo nuevo va en una de esas carpetas; `source-layout.spec.ts` falla si aparece algo suelto en `src/` o un archivo que no sea prueba en `src/checks/`.

## Idioma, estilo, nombres por capa y límites entre módulos

`npm run verify` empieza con `npm run lint`, que falla ante cualquier problema (`NFR-MNT-001` y `NFR-MNT-002`).

- **ESLint** ([configuración](eslint.config.js)): nombres en `camelCase`, `PascalCase` o `UPPER_CASE` según el tipo, sin `snake_case` y solo con caracteres ASCII (sin tildes ni `ñ`); selectores de componentes y directivas con el prefijo `app`; reglas recomendadas de TypeScript, de plantillas y de accesibilidad.
- **Regla de capas** ([`eslint-rules/layer-naming.js`](eslint-rules/layer-naming.js)): carpetas permitidas y nombres de archivo y de clase de [ADR-001, sección 2](../docs/adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture), por ejemplo `*.use-case.ts` con clase `*UseCase` o `<module>.config.ts` con `provide<Module>Feature()`. La tabla de carpetas y sufijos está en `eslint.config.js`; para cambiarla no hace falta tocar la regla.
- **Un solo export por modelo** ([`eslint-rules/single-model-export.js`](eslint-rules/single-model-export.js), regla `model/single-export`): cada `*.model.ts` exporta una sola clase o un solo enum y no tiene nada más fuera de esa declaración, salvo los `import`. Tipos, constantes y funciones que la clase necesita van dentro como miembros `private static`; otro concepto público va en su propio archivo ([ADR-001](../docs/adr/ADR-001-arquitectura-base.md), precisión del 2026-12-14). La prueba es `src/checks/conventions/single-model-export.spec.ts`.
- **Límites entre módulos** (`eslint-plugin-boundaries`, en `eslint.config.js`): cada archivo de `src/app` se clasifica por carpeta y módulo, y solo se permiten los imports de la tabla de [ADR-001, sección 2](../docs/adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture). Un módulo de `features/` no importa archivos de otro; desde fuera solo se entra a un módulo con un `import()` dinámico de su `<module>.routes.ts` (carga diferida), y el `model` no usa paquetes como `@angular/*` o `rxjs`.
- **Atomic design** ([ADR-008](../docs/adr/ADR-008-atomic-design-frontend.md)): los componentes compartidos van en `shared/components/atoms`, `molecules` u `organisms`, y los de un módulo en `features/<module>/pages/<page>/components/organisms` o, si los usan varias páginas, en `features/<module>/shared/components/organisms`. Cada nivel usa solo los de abajo: un átomo no usa componentes, una molécula usa átomos y un organismo usa moléculas, átomos y otros organismos. ESLint rechaza un componente fuera de esas carpetas y un import hacia un nivel superior; dentro de un mismo nivel no distingue.
- **Una carpeta por pieza** (opción `ownFolder` de `local/layer-naming`): cada componente, página, presentador y layout vive en una carpeta con su nombre (`atoms/button/button.component.ts`, `pages/reset-password/reset-password.page.ts`), y cada caso de uso en la suya (`use-cases/sign-in/sign-in.use-case.ts`), con su `.html`, su `.scss` y su prueba. `@angular-eslint/component-max-inline-declarations` rechaza `template`, `styles` y `animations` dentro del `.ts`.
- **Presentador de vista pasiva** ([ADR-001](../docs/adr/ADR-001-arquitectura-base.md#frontend), precisión del 2026-12-16): cada presentador tiene su vista en `interfaces` de su página (`interfaces/reset-password.view.ts`, interfaz `ResetPasswordView`). La página la implementa, valida mientras el usuario escribe y crea el presentador con `new ResetPasswordPresenter(this)`; el presentador llama al caso de uso y a los métodos de la vista.
- **Una carpeta por página** ([ADR-001](../docs/adr/ADR-001-arquitectura-base.md#frontend), precisión del 2026-12-17): cada módulo tiene `<module>.routes.ts`, `config/`, `shared/` y `pages/<page>/`. Cada página tiene dentro sus capas (`model`, `interfaces`, `mappers`, `services`, `use-cases`, `presenters`, `components`, `arguments`) y no importa nada de otra página; lo que usan varias páginas va en el `shared` del módulo. En `interfaces`, el contrato del servicio queda en la raíz y los DTO en `requests/` (`*-request.dto.ts`) y `responses/` (`*-response.dto.ts`).
- **Eventos de las plantillas** (`src/checks/conventions/template-events.spec.ts`): un evento del `.html` solo llama a un método del componente (`(submit)="submitForm($event)"`); `preventDefault()`, emitir una salida o cambiar un `signal` van en el `.ts`.
- **cspell** ([configuración](cspell.json)): identificadores y comentarios con palabras en inglés; el texto visible entre etiquetas de las plantillas, en español. No revisa los textos entre comillas del código ni los atributos visibles como `placeholder`. Es una revisión aproximada y no reemplaza la revisión de código.
- **Verificación de tipos de las pruebas** (`npm run typecheck`, `NFR-TST-002`): compila con TypeScript estricto, sin generar nada, en dos pasos:
  - `tsc -p tsconfig.spec.json --noEmit`: todos los `*.spec.ts` de `src/` y los archivos que importan;
  - `tsc -p tsconfig.e2e.json --noEmit`: las pruebas de principio a fin de `e2e/` y `playwright.config.ts`.

  Hace falta porque Jest y Playwright compilan los archivos sin revisar tipos, y `ng build` deja fuera las pruebas: sin este paso, un error de tipos en una prueba no rompería nada. La protege `src/checks/quality/spec-typecheck.spec.ts`.
- **Prettier**: formato uniforme del código (`src/`, salvo `index.html`; `e2e/`; `tests/`, y los archivos de configuración de la revisión, de Jest y de Playwright).

Corregir el formato de Prettier automáticamente:

```bash
npx prettier --write "src/**/*.{ts,html,scss}" "!src/index.html" eslint-rules eslint.config.js cspell.json jest.config.js playwright.config.ts e2e tests
```

## Dinero: `Money`, `formatCop` y `parseCop`

Ningún importe pasa por `number`, que es punto flotante (`NFR-DATA-001`): nada de `parseFloat`, `Number` ni `toFixed` con dinero.

- [`Money`](src/app/shared/model/money.model.ts) guarda centavos en un `bigint` y sigue la política del esquema `Money` del contrato [OpenAPI](../docs/openapi/hielos-gm.yaml): `Money.parse("12500.00")` lee el formato de la API (exactamente 2 decimales), `toApi()` lo escribe (`"0.00"` para el cero), `plus` y `minus` son exactos, `times(cantidad)` recibe un entero, `dividedBy(divisor)` redondea al centavo con `HALF_UP` y `roundToPeso()` redondea al peso con las mitades hacia arriba. Cuándo se redondea al cobrar lo decide `FR-COST-006`. Sus auxiliares internos (`toInteger`, `divideHalfUp` y las constantes del formato) son miembros `private static` de la clase.
- [`InvalidMoneyError`](src/app/shared/model/invalid-money-error.model.ts), en su propio archivo del modelo, es el error que lanzan `Money.parse` y `parseCop`; se puede atrapar sin importar `Money`.
- [`formatCop(money)`](src/app/shared/helpers/format-cop.helper.ts) muestra el importe en formato colombiano: `$12.333,33`, `$12.500` (sin `,00`) y `-$1.500`.
- [`parseCop(text)`](src/app/shared/helpers/parse-cop.helper.ts) lee lo que digita el usuario: `12.333,5`, `12333,50`, `$ 12.500`, `1.000.000`. Rechaza con `InvalidMoneyError` lo ambiguo o inválido, como `12,345`, `12.33` o más de 2 decimales.

```ts
const third = Money.parse('37000.00').dividedBy(3n); // 12333.33
formatCop(third); // "$12.333,33"
parseCop('$ 12.500').toApi(); // "12500.00"
```

`src/checks/contracts/money-contract.spec.ts` lee el contrato OpenAPI y comprueba que `toApi()` cumple el patrón del esquema `Money`.

## Fechas de negocio: `business-date.helper.ts`

Las fechas se muestran y se envían en la zona del negocio, `America/Bogota`, sin importar la zona del dispositivo (`NFR-DATA-005`): nada de `getDate()`, `getHours()` ni `toLocaleString()` sin zona. [`business-date.helper.ts`](src/app/shared/helpers/business-date.helper.ts) usa `Intl.DateTimeFormat` con `timeZone: 'America/Bogota'`, y sus funciones reciben el instante en lugar de leer la hora actual:

```ts
const instant = new Date('2026-12-08T04:59:00Z');
businessDateOf(instant); // "2026-12-07" (esquema BusinessDate)
toApiInstant(instant); // "2026-12-07T23:59:00-05:00" (esquema Instant)
formatBusinessDateTime(instant); // "07/12/2026 23:59"
startOfBusinessDay('2026-12-07'); // 2026-12-07T05:00:00.000Z
```

Los instantes y las fechas inválidas lanzan `RangeError`. La prueba con el dispositivo en otra zona ejecuta el helper en otro proceso de Node con `TZ` en Tokio, Los Ángeles y UTC, porque Jest da a cada archivo una copia de `process.env` y cambiar `TZ` ahí no cambia la zona. `src/checks/contracts/business-date-contract.spec.ts` comprueba que las salidas cumplen los esquemas `BusinessDate` e `Instant` del contrato OpenAPI.

## Reintentos sin duplicados: `SaveAttempt` e `idempotencyInterceptor`

Toda operación que crea efectos (ventas, pagos, entregas) envía el encabezado `Idempotency-Key` con un UUID (`NFR-DATA-003`, parámetro `IdempotencyKey` del contrato [OpenAPI](../docs/openapi/hielos-gm.yaml)). El caso de uso que guarda obtiene la clave de [`SaveAttempt`](src/app/shared/model/save-attempt.model.ts), y el servicio HTTP la pasa a [`idempotencyInterceptor`](src/app/core/interceptors/idempotency.interceptor.ts), registrado en `app.config.ts`, que pone el encabezado:

```ts
// pages/sale-entry/use-cases/register-sale/register-sale.use-case.ts
private readonly attempt = new SaveAttempt<SaleInput>();

execute(sale: SaleInput): Observable<Sale> {
  const key = this.attempt.start(sale); // null mientras hay un guardado en curso
  if (key === null) {
    return EMPTY; // doble toque: no se envía nada
  }
  return this.sales.register(sale, key).pipe(
    tap({
      next: () => this.attempt.succeeded(), // la próxima venta lleva otra clave
      error: () => this.attempt.failed(), // el reintento con los mismos datos repite la clave
      unsubscribe: () => this.attempt.failed(), // cancelada al salir de la pantalla
    }),
  );
}

// pages/sale-entry/services/sales-http.service.ts
register(sale: SaleInput, key: IdempotencyKey): Observable<SaleResponseDto> {
  return this.http.post<SaleResponseDto>(url, body, { context: withIdempotencyKey(key) });
}
```

- La misma clave se repite al reintentar los mismos datos; si los datos cambian ([`SameData.compare`](src/app/shared/model/same-data.model.ts) los compara en profundidad, también `Money`), la clave es nueva. Los datos no se modifican después de `start`.
- No hay reintento automático: tras una falla de red la pantalla muestra el error y el usuario decide guardar de nuevo. El botón "Guardar" se deshabilita con `saving`.
- [`IdempotencyKey`](src/app/shared/model/idempotency-key.model.ts) arma un UUID v4 con `crypto.getRandomValues`, que, a diferencia de `crypto.randomUUID`, también funciona al probar desde un celular en la red local (sin HTTPS).

`src/app/core/interceptors/idempotency.interceptor.spec.ts` prueba el doble toque y el reintento por red con un caso de uso de ejemplo, y `src/checks/contracts/idempotency-contract.spec.ts` comprueba el nombre del encabezado y el formato de la clave frente al contrato OpenAPI.

## Errores en español: `ApiError` y `apiErrorInterceptor`

Ninguna pantalla muestra un código, un estado HTTP ni un mensaje técnico (`NFR-UX-001`, [ADR-005](../docs/adr/ADR-005-errores-api-y-shared-por-capa.md)). El backend responde los errores con Problem Details y un `code` estable ([`ApiErrorDto`](src/app/shared/interfaces/api-error.dto.ts), esquema `Problem` de [OpenAPI](../docs/openapi/hielos-gm.yaml)). [`apiErrorInterceptor`](src/app/core/interceptors/api-error.interceptor.ts), registrado en `app.config.ts`, convierte toda respuesta de error en un [`ApiError`](src/app/shared/model/api-error.model.ts) con un código del enum [`ApiErrorCode`](src/app/shared/model/api-error-code.model.ts) y, como mensaje, el `detail` en español del backend. El backend es el único dueño del texto; el código solo sirve para decidir qué hacer, por ejemplo ofrecer recargar ante `CONCURRENT_MODIFICATION`:

| Respuesta | `code` | Mensaje |
|---|---|---|
| Problem Details con un código conocido | ese código (`INVALID_REQUEST`, `RESOURCE_NOT_FOUND`, `IDEMPOTENCY_KEY_REUSED`, `CONCURRENT_MODIFICATION`, `PASSWORD_LINK_INVALID`, `PASSWORD_LINK_EXPIRED`, `PASSWORD_TOO_WEAK`, `INVALID_CREDENTIALS`, `INTERNAL_ERROR`) | el `detail` del backend |
| Problem Details con un código desconocido | `UNKNOWN_ERROR` | el `detail` del backend |
| Problem Details con el `detail` vacío | su código, o `UNKNOWN_ERROR` | el texto genérico del frontend |
| Sin respuesta del servidor | `NETWORK_ERROR` | "No hay conexión con el servidor. No se pudo confirmar el guardado; …" |
| Otra respuesta | `UNKNOWN_ERROR` | el texto genérico del frontend |

```ts
// presenters/sale-form/sale-form.presenter.ts
this.registerSaleUseCase.execute(sale).subscribe({
  next: () => this.view.showSaved(),
  error: (error: unknown) =>
    this.view.showError((error instanceof ApiError ? error : ApiError.unknown()).message),
});
```

- El frontend solo tiene dos textos propios, como miembros `private static` de `ApiError`: el de sin conexión y el genérico. Un código nuevo del backend se agrega a `ApiErrorCode`, sin texto; `src/checks/contracts/api-error-contract.spec.ts` falla si los códigos del backend en el enum no son iguales al esquema `ErrorCode` del contrato.
- Para los conceptos de dinero, las pantallas usan las etiquetas del enum [`BusinessConceptLabel`](src/app/shared/model/business-concept.model.ts): Ventas, Cobros, Caja, Cuentas por cobrar, Saldo a favor, Utilidad de ventas entregadas y Utilidad cobrada. No se usa "Créditos" sola, porque SPEC la usa para lo que debe el cliente y para su saldo a favor.
- `src/checks/ux/interface-text.spec.ts` revisa que el texto de las plantillas no tenga identificadores en `UPPER_SNAKE_CASE`, como `PENDING` o `IDEMPOTENCY_KEY_REUSED`; un estado se muestra con su etiqueta en español.

## Celular y conexión: `MainLayout` y `ConnectionStatusService`

La aplicación se usa sobre todo desde el celular y necesita conexión (`NFR-UX-003`, [ADR-001, sección 2](../docs/adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture)):

- Toda pantalla se muestra dentro de [`MainLayout`](src/app/layouts/main/main.layout.ts): encabezado, menú principal, franja sin conexión y `router-outlet`. Cada opción tiene ícono y nombre, y un botón de hamburguesa abre y cierra el menú en cualquier pantalla. Por debajo de 768 px el menú es una lista bajo el encabezado que empieza cerrada y se cierra al elegir; desde 768 px es una barra lateral que empieza abierta y, contraída, queda angosta con solo los íconos. El cambio es animado, salvo con `prefers-reduced-motion`. El botón y las opciones miden al menos 48 px. Cada módulo agrega su opción a `menuItems` (nombre, ruta y el trazo `d` de un ícono de 24 × 24) y sus rutas como hijas de la ruta `''` en `app.routes.ts`.
- Las pantallas sin sesión (iniciar sesión, y crear, restablecer y recuperar la contraseña) se muestran dentro de [`AuthLayout`](src/app/layouts/auth/auth.layout.ts): encabezado, franja sin conexión y una tarjeta centrada, sin menú. Sus rutas cuelgan de `auth` en `app.routes.ts`.
- [`ConnectionStatusService`](src/app/core/connection/connection-status.service.ts) expone `online` como signal. Mientras es falso, el layout muestra [`OfflineNoticeComponent`](src/app/shared/components/molecules/offline-notice/offline-notice.component.ts). Una página, y solo una página, puede usarlo para desactivar Guardar:

  ```ts
  // pages/sale-form/sale-form.page.ts
  protected readonly online = inject(ConnectionStatusService).online;
  ```

  ```html
  <button type="submit" [disabled]="!online() || saving()">Guardar</button>
  ```

- El navegador puede creer que hay conexión sin llegar al servidor. Si la solicitud falla, llega como `NETWORK_ERROR`, el formulario conserva lo escrito y la pantalla nunca dice "guardado".
- No hay modo sin conexión: ni service worker ni manifiesto, y nada se guarda en el navegador para enviarlo después. `src/checks/ux/online-only.spec.ts` lo verifica.

## Inicio de sesión y contraseñas por enlace: módulo `access`

Las pantallas de `FR-ACC-001`, `FR-ACC-002` y `FR-ACC-009` viven en [`src/app/features/access`](src/app/features/access) y se cargan de forma diferida bajo `/auth` (planes de [FR-ACC-001](../docs/planes/FR-ACC-001-frontend.md) y [FR-ACC-002](../docs/planes/FR-ACC-002-frontend.md)):

| Ruta | Página | Llama a |
|---|---|---|
| `/auth/login` | `SignInPage`, título "Inicia sesión" (`FR-ACC-001`) | `POST /api/v1/auth/login` |
| `/auth/create-password?token=…` | `ResetPasswordPage`, título "Crea tu contraseña" (`FR-ACC-009`) | `POST /api/v1/auth/password-reset` |
| `/auth/reset-password?token=…` | `ResetPasswordPage`, título "Restablece tu contraseña" | `POST /api/v1/auth/password-reset` |
| `/auth/forgot-password` | `ForgotPasswordPage` | `POST /api/v1/auth/password-recovery` |

- [`NewPassword`](src/app/features/access/shared/model/new-password.model.ts) tiene las mismas reglas que `NewPasswordValue` del backend: de 8 a 128 caracteres (contados como [puntos de código](../docs/GLOSARIO-TECNICO.md)), con mayúscula, minúscula, número y carácter especial. La página las marca mientras se escribe y el backend las vuelve a revisar.
- Cada página implementa la vista de su presentador ([`ResetPasswordView`](src/app/features/access/pages/reset-password/interfaces/reset-password.view.ts), [`ForgotPasswordView`](src/app/features/access/pages/forgot-password/interfaces/forgot-password.view.ts)): valida lo escrito y, al guardar o enviar, le pasa los datos al presentador, que llama al caso de uso y le dice qué mostrar según el código de error.
- El nombre del negocio en los textos y en el título de la pestaña sale de `APP_ENVIRONMENT`; las rutas solo declaran su título ("Recupera tu contraseña") y `BusinessTitleStrategy` le agrega el nombre.
- Guardar se activa solo con todas las reglas, las dos contraseñas iguales, sin otro guardado en curso y con conexión.
- Un enlace usado o vencido (`PASSWORD_LINK_INVALID`, `PASSWORD_LINK_EXPIRED`) muestra el `detail` del backend y ofrece "Pedir un enlace nuevo". Una contraseña rechazada (`PASSWORD_TOO_WEAK`) o una falla de red conservan lo escrito. Un enlace sin `token` se rechaza sin llamar al backend.
- `SignInPage` activa "Ingresar" con un correo de forma válida, una contraseña no vacía, con conexión y sin otro ingreso en curso; no aplica las reglas de `NewPassword`. Al entrar abre `/`. Un 401 `INVALID_CREDENTIALS` muestra el `detail` del backend, conserva el correo y borra la contraseña; otra falla conserva los dos campos. El token queda en la cookie `HttpOnly` `HGM_SESSION` ([ADR-009](../docs/adr/ADR-009-autenticacion-y-sesion.md)); la sesión se lee al abrir `/` (ver la sección siguiente).
- Todo campo de contraseña (`PasswordFieldComponent`) tiene un ícono de ojo al final para mostrar u ocultar lo escrito.
- La URL base de la API es `API_BASE_URL` (`core/http/api-base-url.ts`, `/api/v1` por defecto).
- Toda respuesta exitosa con cuerpo llega en el sobre `{ data }` ([ADR-010](../docs/adr/ADR-010-sobre-de-respuesta.md)); el servicio HTTP la desenvuelve con `unwrapData()` de `core/http/api-response.ts` antes de su mapper. `SessionsHttpService` lo usa para `POST /auth/login`; los dos endpoints de contraseña responden sin cuerpo, así que no lo usan.
- Sin `Idempotency-Key`: el contrato no lo pide para estos tres endpoints.

## Sesión: `CurrentSessionService`, guards y cierre

La sesión se mantiene al recargar y se cierra desde el encabezado (`FR-ACC-003`, [plan](../docs/planes/FR-ACC-003-frontend.md), [ADR-009, sección 6](../docs/adr/ADR-009-autenticacion-y-sesion.md#6-sesión-en-cada-solicitud-y-cierre-fr-acc-003)):

| Pieza | Qué hace |
|---|---|
| [`CurrentSessionService`](src/app/core/session/current-session.service.ts) | Guarda en memoria la sesión (`UserSession`), la lee con `GET /api/v1/auth/session`, la cierra con `POST /api/v1/auth/logout` y, al llegar `expiresAt`, pregunta al backend si sigue vigente. |
| [`sessionRequiredGuard`](src/app/core/guards/session-required.guard.ts) | En la ruta `''` de `MainLayout`: sin sesión vigente, abre `/auth/login`. |
| [`noSessionGuard`](src/app/core/guards/no-session.guard.ts) | En `/auth/login` y `/auth/forgot-password`: con sesión vigente, abre `/`. Los enlaces del correo abren siempre. |
| [`sessionExpiredInterceptor`](src/app/core/interceptors/session-expired.interceptor.ts) | Ante un 401 `SESSION_INVALID` de cualquier ruta, olvida la sesión y abre el ingreso con el `detail` del backend. |

- Nada de la sesión va al almacenamiento del navegador; al recargar, el guard la pide de nuevo. Tras cerrar o terminar la sesión, `knowsThereIsNoSession()` deja abrir el ingreso sin volver a preguntar.
- Al iniciar sesión, "Ingresando…" (con el indicador de carga de `ButtonComponent`) sigue hasta que `/` termina de leer la sesión, así que no se envía un segundo ingreso. Mientras tanto, `LoadingOverlayComponent` cubre la pantalla y `SignInPage` queda `inert`, así que tampoco se abre "¿Olvidaste tu contraseña?".
- Cuando la sesión termina sola, `SignInPage` muestra el `detail` del backend, que llega en el estado de la navegación ([`SessionEndedNotice`](src/app/shared/model/session-ended-notice.model.ts)). Cerrar sesión abre el ingreso sin aviso.
- El encabezado de `MainLayout` muestra el nombre del usuario y "Cerrar sesión", que solo muestra el ícono en celular. Sin conexión el botón queda desactivado; si el cierre falla, la sesión sigue abierta y se muestra el mensaje.
- Mientras se cierra la sesión, [`LoadingOverlayComponent`](src/app/shared/components/atoms/loading-overlay/loading-overlay.component.ts) cubre la pantalla con "Cerrando sesión…" y el resto del layout queda con el atributo `inert`, así que ningún otro control responde al ratón ni al teclado.
- Una ruta nueva de un módulo que deba abrirse sin sesión usa `canActivate: [noSessionGuard]` en su `<module>.routes.ts`; es lo único de `core` que las rutas de un módulo pueden importar.
- En las pruebas de Playwright, [`e2e/support/session.ts`](e2e/support/session.ts) simula la sesión: `simulateSession(page)` para las pantallas de `MainLayout` y `simulateNoSession(page)` para las de `/auth`.

## Sedes: módulo `organization`

El Administrador crea y renombra las sedes de la organización (`FR-ORG-003`, [plan](../docs/planes/FR-ORG-003-frontend.md)):

| Pieza | Qué hace |
|---|---|
| [`SitesPage`](src/app/features/organization/pages/sites/sites.page.ts) | En `/sites`: formulario "Nueva sede" y lista de sedes por nombre, con su estado y "Editar" en cada fila. Valida el nombre mientras se escribe (sin espacios en los extremos, de 1 a 100 caracteres). |
| [`SitesPresenter`](src/app/features/organization/pages/sites/presenters/sites/sites.presenter.ts) | Llama a `ListSitesUseCase`, `CreateSiteUseCase` y `RenameSiteUseCase` y decide por el código del error: `SITE_NAME_TAKEN` y `SITE_NAME_INVALID` bajo el campo; `CONCURRENT_MODIFICATION` y `RESOURCE_NOT_FOUND` cierran la edición y vuelven a leer la lista. |
| [`SitesHttpService`](src/app/features/organization/pages/sites/services/sites-http.service.ts) | `GET /api/v1/sites`, `POST /api/v1/sites` con `Idempotency-Key` (la de `SaveAttempt`) y `PUT /api/v1/sites/{siteId}` con `{ name, version }`, sin clave. |
| [`administratorRequiredGuard`](src/app/core/guards/administrator-required.guard.ts) | En `/sites`: quien no es Administrador de la organización vuelve a `/` sin llamar a la API. |

- La opción "Sedes" del menú de `MainLayout` solo aparece con `ADMINISTRATOR` de alcance de organización (`UserSession.hasOrganizationRole`). Una opción nueva que pida un rol declara `role` en `MENU_ITEMS`.
- Guardar y Crear sede esperan la conexión; Guardar también espera un nombre distinto del actual.
- En Playwright, `simulateSession(page, undefined, roles)` simula una sesión con otros roles; sin `roles` es la del Administrador.
- El módulo se carga de forma diferida en la ruta vacía de `MainLayout` y declara `/sites` y `/storage-locations`; la pantalla principal (`/`) no lo carga.

## Sede activa y almacenamientos

El usuario trabaja en una sede a la vez, la sede activa (`FR-ORG-002`, [ADR-011](../docs/adr/ADR-011-sede-activa.md), [plan](../docs/planes/FR-ORG-002-frontend.md)):

| Pieza | Qué hace |
|---|---|
| Selector "Sede activa" de [`MainLayout`](src/app/layouts/main/main.layout.ts) | Siempre visible en el encabezado; en celular, en su propia línea. Lista las `sites` de la sesión y espera mientras viaja un cambio sobre una sede o el cierre de sesión. Sin sedes dice "Sin sedes". |
| [`ActiveSiteService`](src/app/core/session/active-site.service.ts) | La sede activa de la pestaña: la elegida si sigue en la sesión; si no, la primera por nombre. `changes` avisa cada cambio. |
| [`BrowserStorageService`](src/app/core/storage/browser-storage.service.ts) | La única puerta al almacenamiento del navegador: `sessionStorage` y claves de `BrowserStorageKey`. Hoy guarda solo la sede activa; cerrar sesión la borra. |
| [`activeSiteInterceptor`](src/app/core/interceptors/active-site.interceptor.ts) | Pone `X-Site-Id` en las solicitudes marcadas con `withActiveSite()`. |
| [`StorageLocationsPage`](src/app/features/organization/pages/storage-locations/storage-locations.page.ts) | En `/storage-locations`, solo del Administrador: los almacenamientos de la sede activa. Muestra cada almacenamiento como tarjeta, con una barra de lo almacenado contra la capacidad (0 hasta que llegue el inventario) y un menú de tres puntos. "Nuevo almacenamiento" y Editar abren una modal con Cancelar y Crear o Guardar. Sigue los cambios de sede. |

- Un servicio HTTP con datos de una sede marca cada solicitud:

  ```ts
  this.http.get(url, { context: withActiveSite() });
  this.http.post(url, body, { context: withActiveSite(withIdempotencyKey(key)) });
  ```

- La capacidad se escribe como el dinero, en formato colombiano (`1.500,25`), y viaja como cadena con punto (`StorageCapacity.toApi`); nunca pasa por un número de punto flotante.
- Crear o renombrar una sede en `/sites` vuelve a leer la sesión, así que el selector la muestra sin recargar.
- En Playwright, `simulateSession(page, undefined, undefined, sites)` simula una sesión con las sedes dadas; `e2e/active-site.e2e.ts` prueba el cambio de sede, la recarga, dos pestañas, la modal y la altura de los campos.

## Íconos, modales y altura de los controles

([ADR-008](../docs/adr/ADR-008-atomic-design-frontend.md), precisión del 2026-12-19):

- Los íconos nuevos vienen de [Bootstrap Icons](https://icons.getbootstrap.com/) (`bootstrap-icons`, cargado en `angular.json`). En un botón: `{ label: 'Nuevo almacenamiento', type: 'button', icon: 'plus-lg' }`. Para otro ícono, agrega su nombre al tipo de `ButtonArgs.icon`.
- [`ModalComponent`](src/app/shared/components/molecules/modal/modal.component.ts) es la ventana modal, sobre `<dialog>`. La página guarda si está abierta y la cierra cuando recibe `dismiss` (X o Escape):

  ```html
  <app-modal [args]="{ id: 'new-thing-modal', title: 'Nuevo', open: open() }" (dismiss)="close()">
    @if (open()) { <app-thing-form ... /> }
  </app-modal>
  ```

- [`ActionMenuComponent`](src/app/shared/components/molecules/action-menu/action-menu.component.ts) es el menú de tres puntos de una tarjeta: recibe `{ id, accessibleName, items }` y avisa con `choose` el `id` de la acción elegida.
- `.form-control`, `.form-select` y `.btn` tienen la altura de Bootstrap con mouse y 48 px en pantallas táctiles (`src/styles/styles.scss`). Un control propio no repite esa regla.

## Contraseñas: `RawPassword`, consola y almacenamiento del navegador

La aplicación no guarda ni registra contraseñas (`NFR-SEC-001`, [ADR-001, sección 2](../docs/adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture)):

- La contraseña escrita viaja como [`RawPassword`](src/app/features/access/shared/model/raw-password.model.ts). Se imprime y se convierte a JSON como `***`; solo los servicios HTTP (`PasswordsHttpService` y `SessionsHttpService`) llaman a `reveal()` al armar el cuerpo de la solicitud.

  ```ts
  const password = RawPassword.of(form.password);
  JSON.stringify({ email, password }); // '{"email":"ana@hielosgm.co","password":"***"}'
  this.http.post(url, { email, password: password.reveal() });
  ```

- ESLint rechaza `console.*` en `src/app`, salvo en las pruebas.
- ESLint rechaza `localStorage`, `sessionStorage`, `indexedDB`, `caches`, `cookieStore` y `document.cookie` fuera de `src/app/core/storage/`. Los datos no sensibles que haga falta guardar pasan por `BrowserStorageService`, con sus claves declaradas en `BrowserStorageKey`; nunca una contraseña.
- [`e2e/support/browser-storage.ts`](e2e/support/browser-storage.ts) lee todo el almacenamiento del navegador. Las pruebas con formularios de contraseña lo usan así:

  ```ts
  const storage = await readBrowserStorage(page);
  expect(JSON.stringify(storage)).not.toContain(password);
  ```

`src/checks/security/password-handling.spec.ts` prueba esas reglas de ESLint con archivos de ejemplo.
