# Plan ejecutado — Reorganización de la raíz de `frontend/src`

**Requisito:** [NFR-MNT-001](../requisitos/00-no-funcionales.md#nfr-mnt-001--idioma-técnico-y-de-documentación) (convenciones de carpetas y nombres de ADR-001)  
**Parte:** frontend  
**Fecha:** 2026-12-07  
**Estado:** terminado; todas las pruebas pasan.

## Objetivo

Que en la raíz de `frontend/src` solo queden `main.ts`, `main.spec.ts` e `index.html`. Las 8 pruebas que revisan el proyecto, y no la aplicación, se agrupan por tema, y los estilos globales van a su propia carpeta. El cambio no agrega reglas de negocio ni cambia el comportamiento de la aplicación.

## Decisiones aprobadas

| Tema | Decisión | Motivo |
|---|---|---|
| Estructura | `src/styles/` para los estilos globales y `src/checks/<topic>/` para las pruebas del proyecto: `conventions`, `quality`, `setup` y `contracts`. | Agrupar por propósito deja ver qué protege la aplicación y qué protege las reglas del repositorio. |
| Rama | `refactor/frontend-src-layout`, desde `main` después de integrar `NFR-DATA-001` (PR #5). | El cambio toca pruebas de 4 requisitos ya cerrados que no tienen que ver con `Money`. |
| Traslado | `git mv`, para conservar el historial. | |
| ADR-001 | Precisión fechada en la sección 2 (Frontend) con la raíz de `src/`. | La regla queda escrita, no solo en la costumbre. |
| Protección | `src/checks/conventions/source-layout.spec.ts` falla si la raíz de `src` tiene otra cosa, si `checks/` cambia de temas o si en ellos hay archivos que no son pruebas. | Una regla sin prueba se pierde con el tiempo. |

## Tareas

1. [x] Comprobar que `origin/main` contiene `NFR-DATA-001` (`36a227b`, PR #5), avanzar `main` y crear la rama.
2. [x] Mover los archivos con `git mv`.
3. [x] Ajustar las rutas relativas de las pruebas y `angular.json`.
4. [x] Escribir `source-layout.spec.ts` y verlo fallar con archivos sueltos de prueba.
5. [x] Agregar `.gitattributes` para que el fin de línea no rompa Prettier en Windows.
6. [x] Actualizar ADR-001, `PROJECT_RULES.md` (árbol y `.gitattributes`), el glosario (fin de línea y `.gitattributes`), el README del frontend (nueva sección "Organización de `src/`"), la guía senior (tema 5.2) y la nota del plan de `NFR-DATA-001`.
7. [x] Ejecutar `npm run verify` y el build del backend.

## Archivos movidos

| Antes | Después |
|---|---|
| `src/styles.scss` | `src/styles/styles.scss` |
| `src/naming-review.spec.ts`, `src/layer-naming.spec.ts`, `src/module-boundaries.spec.ts` | `src/checks/conventions/` |
| `src/coverage-gate.spec.ts`, `src/e2e-setup.spec.ts`, `src/continuous-verification.spec.ts` | `src/checks/quality/` |
| `src/project-setup.spec.ts` | `src/checks/setup/` |
| `src/money-contract.spec.ts` | `src/checks/contracts/` |

## Pasos ejecutados

1. En cada prueba movida, `projectRoot` pasó de `join(__dirname, '..')` a `join(__dirname, '..', '..', '..')`. También se ajustaron:
   - los `require` de `eslint.config.js` y `eslint-rules/layer-naming.js`;
   - la expectativa de `boundaries/root-path` en `module-boundaries.spec.ts`;
   - la ruta a `.github/workflows/verify.yml` en `continuous-verification.spec.ts`;
   - la ruta a `docs/openapi/hielos-gm.yaml` y el import de `money.model` en `money-contract.spec.ts`;
   - la ruta de `styles.scss` en `project-setup.spec.ts`.
2. `angular.json` carga `src/styles/styles.scss`. Jest, los `tsconfig`, ESLint, cspell y Prettier ya usaban `src/**` y no cambiaron.
3. `source-layout.spec.ts`: con `src/stray.spec.ts`, `src/checks/misc.txt` y `src/checks/quality/notes.md` creados a propósito, 3 de sus 4 pruebas fallaron (la cuarta revisa `styles/`, donde no se puso nada). Se borraron los archivos y pasaron las 4.
4. La primera ejecución de Jest falló en `naming-review.spec.ts` (`the whole project passes npm run lint`): Prettier rechazó 9 archivos que llegaron con el avance de `main`. El contenido era el mismo; git los había escrito con fin de línea CRLF porque el equipo tiene `core.autocrlf=true` y el repositorio no tenía `.gitattributes`. Ya había pasado antes con `continuous-verification.spec.ts`. Se agregó `.gitattributes` (`* text=auto eol=lf`, con CRLF solo para `*.bat` y `*.cmd`) y se volvieron a sacar del índice los archivos sin cambios que estaban en CRLF. El índice ya tenía todo en LF (`git ls-files --eol`), así que ningún archivo cambia en el repositorio.

## Resultados

En el equipo del desarrollador (Windows):

- `npm run verify` (desde `frontend/`): código de salida 0. Lint sin problemas (cspell en 39 archivos, Prettier), build de producción (los estilos globales salen en `styles-*.css`, 230,27 kB, con Bootstrap), `ng test --coverage` con 15 suites y 308 pruebas aprobadas (304 anteriores y 4 de `source-layout.spec.ts`), cobertura de 100 % en sentencias, ramas, funciones y líneas, y Playwright con 4 aprobadas.
- `.\gradlew.bat clean build` (desde `backend/`, `TEMP` y `TMP` en `C:\tmp`), por el nuevo `.gitattributes` de la raíz: BUILD SUCCESSFUL, 157 pruebas aprobadas, `Coverage: lines 100.0 %, branches 100.0 %`.

## Riesgos y pendientes

- Los planes anteriores (`NFR-FE-001`, `NFR-MNT-001`, `NFR-MNT-002`, `NFR-TST-002` y `NFR-TST-003`) conservan las rutas antiguas como registro histórico. `NFR-DATA-001-frontend.md` lleva una nota con la ruta nueva.
- Las pruebas `*.spec.ts` siguen sin verificación de tipos (Jest compila sin revisar tipos y `ng build` excluye las pruebas). Se acordó tratarlo en un cambio aparte, después de esta reorganización: `tsc -p tsconfig.spec.json --noEmit` dentro de `npm run lint`.

## Commit sugerido

```
git commit -m "refactor(NFR-MNT-001): group frontend project checks under src/checks"
```
