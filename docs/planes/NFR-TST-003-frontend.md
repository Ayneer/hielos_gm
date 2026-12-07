# Plan ejecutado — NFR-TST-003 · Integración solo con pruebas aprobadas

**Requisito:** [NFR-TST-003](../requisitos/00-no-funcionales.md#nfr-tst-003--integración-solo-con-pruebas-aprobadas)  
**Parte:** frontend  
**Fecha:** 2026-12-07  
**Estado:** terminado; todas las pruebas pasan, y en GitHub un pull request con una prueba fallida quedó rechazado ([Demostración en GitHub](#demostración-en-github)).

## Criterio de aceptación

Ningún cambio se integra si falla la compilación o una prueba, o si la cobertura baja de 80 %.

Parte frontend: verificación automática en cada cambio. Pruebas: un cambio con una prueba fallida queda rechazado.

## Alcance aprobado

1. Decisión registrada en [ADR-002](../adr/ADR-002-verificacion-automatica.md): verificación automática con GitHub Actions.
2. En el flujo de trabajo `.github/workflows/verify.yml`, compartido con la parte backend, un job `frontend` que ejecuta `npm run verify` (revisión de idioma y estilo, build de producción, Jest con el umbral de 80 % de `NFR-TST-002` y Playwright).
3. Una prueba de configuración, escrita primero, que lee el flujo de trabajo real y rechaza los cambios que lo debilitarían.
4. La regla "no se integra" la aplica un ruleset de GitHub sobre `main`, que activa el responsable del proyecto.

La parte backend tiene su propio plan: [NFR-TST-003, backend](NFR-TST-003-backend.md).

## Decisiones aprobadas

| Tema | Decisión | Motivo |
|---|---|---|
| Servicio de verificación | GitHub Actions ([ADR-002](../adr/ADR-002-verificacion-automatica.md)). | Igual que el backend. |
| Cuándo corre | En todo `pull_request` y en cada `push` a `main`. | Igual que el backend. |
| Qué corre | Job `frontend` (id y nombre exactos): `actions/checkout`, `actions/setup-node` con `node-version-file: frontend/.nvmrc` y caché de npm, y en `frontend/`: `npm ci`, `npx playwright install --with-deps chromium` y `npm run verify`, con `CI=true`. | Mismo comando que en local; Node sale del mismo archivo que usa el equipo. `CI=true` activa el comportamiento de Playwright para CI (`NFR-TST-002`). |
| Reporte de Playwright | Se sube como artefacto solo si el job falla. | Permite ver qué falló sin guardar reportes de ejecuciones verdes. |
| Sin atajos | Sin `paths`, `paths-ignore`, `continue-on-error` ni `\|\| true`. | Igual que el backend. |
| Lectura del YAML | Paquete `yaml` como `devDependency` con versión exacta. | Es el analizador de YAML estándar en Node; ya está en el árbol de dependencias, pero de forma indirecta. |
| Dónde vive la regla | En `src/continuous-verification.spec.ts`, con casos válidos (el flujo real) e inválidos en memoria. | Igual que `e2e-setup.spec.ts`: la regla es de configuración, no código de la aplicación, y no cambia la cobertura. |
| Ficha | La parte frontend sigue `[ ] pendiente`, con una línea de avance, hasta la demostración en GitHub. | Igual que el backend. |
| Vulnerabilidades | `npm audit` debe seguir en 0 y los `overrides` no cambian. | Regla del README del frontend. |

## Tareas

1. [x] Registrar este plan.
2. [x] Agregar `yaml` con versión exacta.
3. [x] Escribir primero `continuous-verification.spec.ts` y comprobar que falla.
4. [x] Completar el job `frontend` de `.github/workflows/verify.yml` hasta que la prueba pase.
5. [x] Ejecutar `npm run verify` completo y `npm audit`.
6. [x] Actualizar el README del frontend y, junto con la parte backend, el README de la raíz, el glosario, la guía senior y la ficha.
7. [x] Completar este plan con los resultados reales y el commit sugerido.
8. [x] Activar el ruleset en GitHub y demostrar que un pull request con una prueba rota queda rechazado.
9. [x] Agregar la prueba que falla si git ignora algún archivo fuente del frontend (rama `fix/gradlew-exec`).

## Pasos ejecutados

1. Se leyeron `PROJECT_RULES.md`, la ficha, ADR-001, los planes de `NFR-TST-001` y `NFR-TST-002` y las pruebas de configuración del frontend (`project-setup.spec.ts`, `e2e-setup.spec.ts` y `coverage-gate.spec.ts`).
2. Se agregó `yaml` 2.9.1, la última versión, con `npm install --save-dev --save-exact`. Ya estaba en el árbol como dependencia indirecta, con la misma versión.
3. Se escribió primero `src/continuous-verification.spec.ts`. Con el job `frontend` quitado temporalmente del flujo de trabajo, 20 de 21 pruebas fallaron; la que pasó es la que espera justo las violaciones de un flujo sin job `frontend`. Se restauró el archivo.
4. Con el flujo de trabajo completo (el mismo de la parte backend), las 21 pruebas pasaron. Ajustes encontrados al implementar:
   - Los casos incorrectos se arman en memoria a partir del flujo real, cambiando una sola cosa en cada uno; así no hace falta mantener copias del archivo.
   - ESLint rechazó el nombre `_case` por la convención de nombres; se usa `description`.
5. Se ejecutó todo en el equipo del desarrollador.

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `.github/workflows/verify.yml` | Nuevo: job `frontend` (compartido con la parte backend) |
| `frontend/src/continuous-verification.spec.ts` | Nuevo |
| `frontend/package.json` y `package-lock.json` | `yaml` 2.9.1 como `devDependency`; `overrides` sin cambios |
| `frontend/README.md` | Sección "Verificación automática" y `yaml` en la tabla de versiones |
| `README.md`, `docs/PROJECT_RULES.md`, `docs/GLOSARIO-TECNICO.md`, `docs/GUIA-SENIOR.md`, `docs/requisitos/00-no-funcionales.md`, `docs/adr/*` | Compartidos con la parte backend; detalle en su [plan](NFR-TST-003-backend.md#archivos-creados-o-modificados) |
| `docs/planes/NFR-TST-003-frontend.md` | Este plan |

## Criterio de aceptación y pruebas

| Criterio | Prueba |
|---|---|
| Verificación automática en cada cambio | `NFR-TST-003 verifies the frontend on every change in the real workflow`; `NFR-TST-003 rejects a workflow` without pull requests, with pull requests to main only, without pushes to main, with a path filter on pull requests, with ignored paths on pushes; `NFR-TST-003 understands the list form of the triggers` |
| No se integra si falla la compilación, una prueba o la cobertura baja de 80 % | `NFR-TST-003 installs, downloads the browser and runs the full verification, in that order` (`npm run verify` incluye la regla de `NFR-TST-002`); casos with another Node version than .nvmrc, with npm install instead of npm ci, without the browser of the end to end tests, with the unit tests only, outside the frontend folder, without the CI flag |
| Un fallo no se puede ocultar | Casos with a step that continues on error, with a job that continues on error, with a command that hides its failure (`\|\| true`), with a command that hides its failure with exit 0 |
| El check obligatorio se llama `frontend` | Casos without a frontend job, with another name for the frontend check |
| El reporte de un fallo queda disponible | `NFR-TST-003 keeps the Playwright report of a failed run` |
| Un cambio con una prueba fallida queda rechazado | PR #1 en GitHub: un check obligatorio en rojo por una prueba fallida bloqueó la integración ([Demostración en GitHub](#demostración-en-github)). El check `frontend` es obligatorio en el mismo ruleset y ejecuta `npm run verify`, que termina con error si falla una prueba de Jest o de Playwright |

## Resultados

En el equipo del desarrollador (Windows, Node 26.14.0, npm 11.21.3), desde `frontend/`:

- `npx ng test --test-path-patterns=continuous-verification` sin el job `frontend`: 21 pruebas, 20 fallos. Con el flujo completo: 21 aprobadas.
- `npm audit`: `found 0 vulnerabilities`. Los `overrides` no cambiaron.
- `npm run verify`: código de salida 0.
  - ESLint sin errores; cspell revisó 29 archivos sin problemas; Prettier sin cambios.
  - Build de producción: paquete inicial de 424,95 kB.
  - Jest: 9 suites, 198 pruebas, 0 fallos (las 177 anteriores y 21 nuevas).
  - Cobertura de todo el proyecto: 100 % de sentencias, ramas, funciones y líneas. La regla nueva vive en un archivo de prueba, así que no cambia el código medido.
  - Playwright: 4 pruebas pasaron (2 en `desktop` y 2 en `mobile`).
- No se validó el flujo con `actionlint` porque no está instalado en el equipo.

## Riesgos y pendientes

- La prueba rota de la demostración era del backend. El rechazo de una prueba del frontend se apoya en el mismo mecanismo (check obligatorio `frontend` y código de salida de `npm run verify`), pero no se vio en GitHub con una prueba del frontend rota.
- El ruleset se aplica hoy. Si el repositorio pasa a privado con GitHub Free, GitHub deja de aplicarlo ([ADR-002](../adr/ADR-002-verificacion-automatica.md#consecuencias)).
- El job `frontend` ya pasó en GitHub, con `npx playwright install --with-deps chromium`, en el PR #1.
- `actionlint` no se ejecutó.
- Siguen los pendientes de `NFR-TST-002`: las pruebas de principio a fin de los flujos críticos.

## Demostración en GitHub

El 2026-12-07, con el ruleset de `main` activo (pull request obligatorio y checks obligatorios `backend` y `frontend`):

1. **PR #2** (`fix/gradlew-exec`), con las dos correcciones de abajo: `backend` y `frontend` en verde; se integró en `main` (`2ebff15`).
2. **PR #1** ("test: intentionally break a test to verify CI", rama `test/broken_pr_ckeck`), rebasado sobre ese `main`. Cambia `BackendStartupTests` para esperar Java 24:
   - El job `backend` falló en el paso "Run ./gradlew build" a los 1 min 20 s por esa prueba: `BackendStartupTests > NFR-BE-001: the project runs on the Java 25 toolchain FAILED` (`AssertionFailedError`: se esperaba 24 y fue 25, `BackendStartupTests.java:51`).
   - El job `frontend` pasó.
   - El botón **Merge pull request** quedó deshabilitado: GitHub no deja integrar el cambio.

Antes hubo dos intentos que no valían como demostración, porque el check `backend` falló por otra causa y habría fallado igual en un pull request sano: primero `Permission denied` al ejecutar `./gradlew`, y después 31 errores de compilación por fuentes de `port/out` que git ignoraba. Las dos causas se corrigieron y ahora las protege una prueba (ver las secciones de corrección del [plan del backend](NFR-TST-003-backend.md#corrección-gradlew-sin-permiso-de-ejecución)).

## Corrección: fuentes ignoradas por git

En el backend, una regla `out/` sin anclar en `backend/.gitignore` ignoraba los paquetes `port/out`, y el job `backend` falló en GitHub por archivos que solo existían en el disco ([detalle en el plan del backend](NFR-TST-003-backend.md#corrección-fuentes-de-portout-ignoradas-por-git)). En `frontend/` no había archivos fuente ignorados, pero se agregó la misma protección:

1. `continuous-verification.spec.ts` agrega `NFR-TST-003 keeps every source file tracked by git`, que ejecuta `git ls-files --others --ignored --exclude-standard` sobre `src`, `e2e`, `tests`, `eslint-rules` y `public`, y falla si devuelve algún archivo. La lectura de la salida, `ignoredSourcesProblem`, se prueba con una salida vacía (pasa) y con dos archivos (rechazada, con la lista y la indicación de revisar el `.gitignore`). Si git no está disponible o falla, `execFileSync` lanza un error y la prueba falla.
2. Se comprobó en rojo creando un archivo ignorado temporal, `src/app/.idea/ignored.ts`: la prueba falló con `1 source files are ignored by git; ... src/app/.idea/ignored.ts`. Se borró el archivo y la prueba pasó.
3. `npm run verify`: código de salida 0. cspell revisó 29 archivos sin problemas; build de producción de 424,95 kB; Jest con 9 suites y 201 pruebas (198 anteriores y 3 nuevas); 100 % de sentencias, ramas, funciones y líneas; Playwright con 4 pruebas aprobadas.

## Commit sugerido

Las correcciones ya están en `main`. Para registrar la demostración, junto con la parte backend, en la rama `docs/nfr-tst-003-evidence`:

```
git commit -m "docs(NFR-TST-003): record CI rejection evidence"
```
