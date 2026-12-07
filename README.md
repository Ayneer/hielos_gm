# Hielos G&M

Sistema para registrar pedidos, ventas, costos, inventario y dinero de Hielos G&M. Las reglas del negocio están en [docs/SPEC.md](docs/SPEC.md), las convenciones del repositorio en [docs/PROJECT_RULES.md](docs/PROJECT_RULES.md), los términos técnicos en [docs/GLOSARIO-TECNICO.md](docs/GLOSARIO-TECNICO.md) y la explicación de cada parte importante en [docs/GUIA-SENIOR.md](docs/GUIA-SENIOR.md).

## Estructura

| Carpeta | Contenido |
|---|---|
| `docs/` | Especificación, modelos, requisitos, OpenAPI y ADR |
| `backend/` | Aplicación reactiva Spring Boot (WebFlux) |
| `frontend/` | Aplicación Angular 22 |

## Arquitectura

Monolito modular con Clean Architecture dentro de cada módulo, PostgreSQL (R2DBC y Flyway), API JSON bajo `/api/v1` y correos reales solo en entornos productivos. Detalle y alternativas en [ADR-001](docs/adr/ADR-001-arquitectura-base.md); índice de decisiones en [docs/adr](docs/adr/README.md).

En local, el backend también usa un PostgreSQL real levantado con Docker Compose; los pasos se agregan aquí cuando se implemente.

## Backend

Requisitos del equipo: JDK 25 instalado. No hace falta instalar Gradle: el wrapper versionado descarga Gradle 9.9.3 y verifica su suma SHA-256.

Compilar y ejecutar todas las pruebas con un solo comando, desde `backend/`:

```bash
./gradlew build
```

En Windows:

```powershell
.\gradlew.bat build
```

Levantar la aplicación en local:

```bash
./gradlew bootRun
```

| Componente | Versión |
|---|---|
| Java (toolchain) | 25 |
| Spring Boot | 4.2.0 |
| Gradle (wrapper) | 9.9.3 |
| BlockHound (solo pruebas) | 1.0.19.RELEASE |
| Checkstyle | 14.5.0 |
| ArchUnit (solo pruebas) | 1.5.1 |

Las pruebas instalan BlockHound en todas las ejecuciones: cualquier llamada bloqueante dentro de un flujo reactivo hace fallar la prueba (`NFR-BE-001`).

BlockHound 1.0.19, la última versión publicada, usa en Java 25 mecanismos que la JVM avisa como obsoletos: carga dinámica de agentes, acceso nativo, `sun.misc.Unsafe` y la opción `AllowRedefinitionToAddDeleteMethods`. Esos avisos no son errores. La tarea de pruebas de `build.gradle.kts` los silencia con opciones de la JVM, salvo el de `AllowRedefinitionToAddDeleteMethods`, que BlockHound necesita y la JVM no permite ocultar. Si una versión futura de Java deja de aceptar esos mecanismos, habrá que actualizar BlockHound; conviene revisar sus versiones nuevas al subir de Java.

### Idioma, estilo y nombres por capa

`./gradlew build` también revisa el código de `main` y `test`, y falla ante cualquier violación (`NFR-MNT-001`):

- **Checkstyle** ([configuración](backend/config/checkstyle/checkstyle.xml)): identificadores con las convenciones de Java y solo caracteres ASCII; comentarios sin tildes, `ñ`, `¿` ni `¡`; una lista de palabras comunes en español prohibida en identificadores y comentarios; sangría en múltiplos de 4 espacios sin tabuladores, sin `import *` ni imports sin usar, llaves obligatorias y líneas de hasta 120 caracteres. Los textos entre comillas no se revisan: ahí van los mensajes en español para el usuario. La lista de palabras es una heurística y no reemplaza la revisión de código.
- **ArchUnit** (`LayerNamingRulesTests`): paquetes de capa y sufijos de clase de [ADR-001, sección 2](docs/adr/ADR-001-arquitectura-base.md): `Port` en `port.in` y `port.out`; `Command`, `Query` o `Result` para los datos de `port.in`; `UseCase` en `usecase`; `Adapter` en `adapter`; `Row` en `adapter.persistence`; `Controller`, `Request` o `Response` en `controller`. El sufijo `Service` no se usa.

Para revisar solo el estilo, sin ejecutar las pruebas: `./gradlew checkstyleMain checkstyleTest`.

### Problema conocido en Windows

Si la ruta de la carpeta temporal (`TEMP`) contiene espacios o un nombre corto con `~` (por ejemplo, un usuario con espacios en el nombre), Gradle falla con `Unable to establish loopback connection`. El JDK no logra crear su socket local en esa carpeta. La solución es apuntar `TEMP` y `TMP` a una carpeta sin espacios antes de ejecutar el comando:

```powershell
$env:TEMP = "C:\Temp"; $env:TMP = $env:TEMP; .\gradlew.bat build
```

## Frontend

Requisitos del equipo: Node.js 26 (fijado en `frontend/.nvmrc`). npm rechaza instalar con una versión menor (`engine-strict`) y guarda versiones exactas (`save-exact`).

Instalar exactamente las versiones del `package-lock.json`, revisar el código, compilar para producción y ejecutar todas las pruebas, desde `frontend/`:

```bash
npm ci
npm run verify
```

Levantar la aplicación en local (http://localhost:4200):

```bash
npm start
```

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

### Vulnerabilidades de dependencias

`npm audit` debe terminar en `found 0 vulnerabilities`. Ninguna dependencia de producción (las que llegan al navegador) tiene avisos; los que han aparecido vienen de herramientas de desarrollo y se corrigen con `overrides` en `frontend/package.json`, que fuerzan una versión corregida de una dependencia transitiva sin cambiar las versiones fijadas arriba:

| Paquete | Versión forzada | Quién lo trae | Motivo |
|---|---|---|---|
| `http-proxy-middleware` | 4.2.2 | `@angular-devkit/build-angular` (requerido por `@angular-builders/jest`) | Corrige [GHSA-hvp5-3mrg-q5hg](https://github.com/advisories/GHSA-hvp5-3mrg-q5hg) (alta). Cambio de parche. |
| `terser` | 5.51.4 | `@angular-devkit/build-angular` y Vite | Corrige [GHSA-6jpm-p5cq-9q44](https://github.com/advisories/GHSA-6jpm-p5cq-9q44). Cambio de parche. |
| `glob` | 14.0.8 | Jest 30.5 (`jest-config`, `jest-runtime`, `@jest/reporters`) y `test-exclude` | Corrige GHSA-3g3m-2fjr-6pw4, GHSA-qxr8-q827-836c y GHSA-c6wh-w8c3-cv3g. Sube de 13 a 14 con la misma API. |
| `minimatch` | 11.0.11 | `glob` y `test-exclude` (cobertura de Jest) | Corrige GHSA-g3hv-75wg-m249 y GHSA-c859-jr93-m5j4. `glob` 14 ya lo exige. |

Reglas para mantenerlos:

- No usar `npm audit fix --force`: baja paquetes a versiones de otras versiones de Angular (por ejemplo `@angular-devkit/build-angular` 0.1000.8, de Angular 10) y rompe el stack.
- Cuando una versión nueva de Jest o de `@angular-devkit/build-angular` traiga ya la versión corregida, quitar el `override` correspondiente y comprobar que `npm audit` sigue en cero.
- Después de cambiar un `override`, ejecutar `npm install`, `npm ci`, `npm run verify` y `npx ng test --coverage` (la cobertura usa `test-exclude`, que depende de `glob` y `minimatch`).

### Idioma, estilo, nombres por capa y límites entre módulos

`npm run verify` empieza con `npm run lint`, que falla ante cualquier problema (`NFR-MNT-001` y `NFR-MNT-002`). También se puede ejecutar solo:

```bash
npm run lint
```

- **ESLint** ([configuración](frontend/eslint.config.js)): nombres en `camelCase`, `PascalCase` o `UPPER_CASE` según el tipo, sin `snake_case` y solo con caracteres ASCII (sin tildes ni `ñ`); selectores de componentes y directivas con el prefijo `app`; reglas recomendadas de TypeScript, de plantillas y de accesibilidad.
- **Regla de capas** ([`eslint-rules/layer-naming.js`](frontend/eslint-rules/layer-naming.js)): carpetas permitidas y nombres de archivo y de clase de [ADR-001, sección 2](docs/adr/ADR-001-arquitectura-base.md), por ejemplo `*.use-case.ts` con clase `*UseCase` o `<module>.config.ts` con `provide<Module>Feature()`. La tabla de carpetas y sufijos está en `eslint.config.js`; para cambiarla no hace falta tocar la regla.
- **Límites entre módulos** (`eslint-plugin-boundaries`, en `eslint.config.js`): cada archivo de `src/app` se clasifica por carpeta y módulo, y solo se permiten los imports de la tabla de [ADR-001, sección 2](docs/adr/ADR-001-arquitectura-base.md). Un módulo de `features/` no importa archivos de otro; desde fuera solo se entra a un módulo con un `import()` dinámico de su `<module>.routes.ts` (carga diferida), y el `model` no usa paquetes como `@angular/*` o `rxjs`.
- **cspell** ([configuración](frontend/cspell.json)): identificadores y comentarios con palabras en inglés; el texto visible entre etiquetas de las plantillas, en español. No revisa los textos entre comillas del código ni los atributos visibles como `placeholder`. Es una revisión aproximada y no reemplaza la revisión de código.
- **Prettier**: formato uniforme del código (`src/`, salvo `index.html`, y los archivos de configuración de la revisión).
