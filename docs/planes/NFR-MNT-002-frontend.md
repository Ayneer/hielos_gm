# Plan ejecutado — NFR-MNT-002 · Módulos con límites de dominio claros

**Requisito:** [NFR-MNT-002](../requisitos/00-no-funcionales.md#nfr-mnt-002--módulos-con-límites-de-dominio-claros)  
**Parte:** frontend  
**Fecha:** 2026-12-07  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Módulos desacoplados; no se exigen microservicios. Partición, datos y despliegue se registran en ADR antes de implementarse.

Parte frontend: funcionalidades organizadas por módulo con carga diferida. Pruebas: regla automática de dependencias entre módulos.

## Decisiones aprobadas antes de empezar

| Tema | Decisión | Motivo |
|---|---|---|
| Dependencias | `NFR-BE-001` y `NFR-FE-001` están terminadas. | Ficha del requisito. |
| OpenAPI y ADR | No se requieren nuevos. Se aplica [ADR-001](../adr/ADR-001-arquitectura-base.md), secciones 1 y 2, que dejan elegir la herramienta en este plan. Los vacíos de la tabla se anotan en ADR-001 como ampliación fechada. | Es una regla de herramientas; no se consume ningún endpoint. |
| Herramienta | `eslint-plugin-boundaries` 7.4.5 con versión exacta, regla `boundaries/dependencies` con política por defecto `disallow`. Probado antes en un prototipo con ESLint 10.16. | Clasifica cada archivo por capa y módulo, compara el módulo capturado de origen y destino, y distingue un `import()` dinámico de un import estático, así que la carga diferida se verifica con la misma regla. |
| 2a. Misma capa | Se permiten imports dentro de la misma capa del mismo módulo. | ADR-001 no lo menciona; es necesario para dividir una capa en varios archivos. |
| 2b. `shared` desde un módulo | Toda capa que puede usar `model` también puede usar `shared/model`; `interfaces` también puede usar `shared/interfaces`. | `Money` y `ApiErrorDto` viven en `shared`. |
| 2c. Capas transversales | `shared` solo depende de `shared` (y `shared/model` solo de `shared/model`); `core` de `core` y `shared`; `layouts` de `layouts`, `core` y `shared`. Los archivos raíz (`app.ts`, `app.config.ts`, `app.routes.ts`) usan `core`, `layouts` y `shared`, y entran a un módulo solo con un `import()` dinámico de su `<module>.routes.ts`. Cualquier import estático de `features/` desde afuera del módulo es un error. | Carga diferida y regla "un módulo no importa archivos de otro". |
| 2d. Modelo puro | `model` (de un módulo y de `shared`) no importa paquetes externos (`@angular/*`, `rxjs`). Las demás capas sí. | ADR-001: las reglas del negocio no dependen de Angular. |
| 2e. Pruebas | Un `*.spec.ts` puede importar cualquier capa de su propio módulo para armar dobles, pero nunca otro módulo. | Los dobles de un presentador necesitan los contratos de `interfaces`. |
| 2f. Archivos fuera de las capas | Un archivo en `src/app` que no encaja en ninguna capa ya lo rechaza la regla de capas de `NFR-MNT-001` (carpetas cerradas). La nueva regla rechaza además importar un archivo local que no pertenece a ninguna capa (`boundaries/no-unknown-dependencies`). `core` se trata como una sola capa. | Evita duplicar el mensaje de la regla de capas, cuyas pruebas esperan mensajes exactos. |

## Tareas

1. Registrar este plan en `docs/planes/NFR-MNT-002-frontend.md`.
2. Escribir primero `frontend/src/module-boundaries.spec.ts` y comprobar que falla. Crea árboles de ejemplo en una carpeta temporal (sin archivos incorrectos en el repositorio) y los revisa con la configuración real del proyecto. Casos correctos por cada flecha de la tabla de ADR-001 y casos de error: import desde otro módulo, `presenters` → `services`, `use-cases` → `services`, `components` → `use-cases`, `shared` o `layouts` → `features`, import estático de `<module>.routes.ts`, `import()` dinámico de una página, `model` con `@angular/core`, prueba que importa otro módulo, import de un archivo fuera de las capas.
3. Instalar `eslint-plugin-boundaries` con versión exacta y declarar en `eslint.config.js` las capas y la tabla de dependencias.
4. Corregir lo que la revisión encuentre en el código actual.
5. Ejecutar `npm ci` y `npm run verify` con cobertura.
6. Anotar 2a a 2f en ADR-001 (línea **Cambios**) y actualizar el README de la raíz, el glosario técnico, la guía senior (4.1 y 5.2) y la ficha (`[x] hecho` en la parte frontend).
7. Completar este plan con los resultados reales.

## Archivos previstos

`frontend/package.json`, `frontend/package-lock.json`, `frontend/eslint.config.js`, `frontend/src/module-boundaries.spec.ts`, `README.md`, `docs/adr/ADR-001-arquitectura-base.md`, `docs/GLOSARIO-TECNICO.md`, `docs/GUIA-SENIOR.md`, `docs/requisitos/00-no-funcionales.md`, `docs/planes/NFR-MNT-002-frontend.md`.
## Pasos ejecutados

1. Se escribió primero `src/module-boundaries.spec.ts` y se ejecutó sin la regla: `Tests: 34 failed, 18 passed, 52 total` (fallaron todos los casos de error y la prueba de la carpeta raíz; los casos correctos pasaban porque nada se revisaba).
2. Se instaló `eslint-plugin-boundaries` 7.4.5 con versión exacta y se declararon en `eslint.config.js` las capas, las categorías de archivo (prueba, rutas del módulo y archivos raíz) y la tabla de dependencias.
3. Ajustes encontrados al ejecutar:
   - Los selectores de archivo usan `categories`, no `category`.
   - Los elementos de `eslint-plugin-boundaries` 7 son carpetas: el archivo `<module>.routes.ts` y los archivos raíz se distinguen con categorías de archivo (`boundaries/files`), no con patrones de archivo.
   - Por defecto la regla no revisa paquetes externos; se activó `checkAllOrigins` para que `model` no pueda importar `@angular/*` ni `rxjs`.
   - `boundaries/no-unknown` se renombró en la versión 7 a `boundaries/no-unknown-dependencies`.
   - `boundaries/root-path` se fija en la carpeta de `eslint.config.js`, para que la revisión funcione aunque ESLint se ejecute desde otra carpeta (por ejemplo, el editor abierto en la raíz del repositorio).
   - Se agregaron un caso de error por reexportación (`export * from`) de otro módulo y una prueba que asegura que ningún caso de ejemplo pisa a otro.
4. El código actual (`app.ts`, `app.config.ts`, `app.routes.ts`, `app.spec.ts`) pasó la revisión sin cambios.
5. Se actualizaron ADR-001 (línea **Cambios** y precisiones 2a a 2f), el README de la raíz, el glosario técnico, la guía senior (4.1 y 5.2) y la ficha del requisito.

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `frontend/eslint.config.js` | Capas, categorías de archivo y tabla de dependencias de `eslint-plugin-boundaries`; `__dirname` como global de los `.js`. |
| `frontend/src/module-boundaries.spec.ts` | Nuevo. Proyecto de ejemplo en carpeta temporal y 54 pruebas `NFR-MNT-002`. |
| `frontend/package.json`, `frontend/package-lock.json` | `eslint-plugin-boundaries` 7.4.5 con versión exacta. |
| `docs/adr/ADR-001-arquitectura-base.md` | Herramienta elegida y precisiones de la tabla del frontend, con fecha. |
| `README.md` | Qué revisa la regla de límites y su versión. |
| `docs/GLOSARIO-TECNICO.md` | `eslint-plugin-boundaries`, import dinámico, bundle inicial y política de rechazo por defecto; ESLint actualizado. |
| `docs/GUIA-SENIOR.md` | Secciones 4.1 (cómo se garantiza la carga diferida) y 5.2. |
| `docs/requisitos/00-no-funcionales.md` | Parte frontend de `NFR-MNT-002` en `[x] hecho`. |
| `docs/planes/NFR-MNT-002-frontend.md` | Este plan con los resultados. |

## Criterio de aceptación → prueba

Todas en `frontend/src/module-boundaries.spec.ts`, salvo la última fila.

| Criterio | Prueba |
|---|---|
| Módulos desacoplados: un módulo no usa archivos de otro | "rejects: a module imports the model of another module", "a use case imports the contract of another module", "a module re-exports the model of another module", "a module imports the routes of another module", "a module loads another module lazily", "a test imports another module". |
| Carga diferida: solo se entra a un módulo con `import()` dinámico de su `<module>.routes.ts` | "accepts: the root routes load each module lazily through its routes file"; "rejects: a root file imports a module statically", "the root routes import a module routes file statically", "the root routes load a module page instead of its routes file", "a root test imports a module", "a layout imports a module", "shared imports a module", "core imports a module". |
| Capas de cada módulo según la tabla de ADR-001 | Un caso "accepts" por cada fila de la tabla (model, interfaces, mappers, services, use cases, presenters, pages, components, arguments, config, rutas del módulo) y los "rejects" de presentador → servicio o contrato, caso de uso → servicio o `core`, componente → caso de uso o presentador, página → caso de uso, modelo → contrato, mapper → servicio, servicio → caso de uso, argumentos → componente, config → página y rutas → caso de uso. |
| Capas transversales (`shared`, `core`, `layouts`, raíz) | "accepts: shared uses only shared", "shared/model uses only shared/model", "core uses core and shared", "layouts use layouts, core and shared", "the root files use core, layouts and shared"; "rejects: shared/model imports a shared helper", "shared imports core", "shared imports a layout", "core imports a layout". |
| Modelo sin Angular (2d) | "rejects: a model imports Angular", "a model imports rxjs", "shared/model imports Angular"; "accepts" de servicios, casos de uso, presentadores y rutas con paquetes externos. |
| Pruebas dentro de su módulo (2e) | "accepts: a test uses any layer of its own module"; "rejects: a test imports another module". |
| Import de archivos fuera de las capas (2f) | "rejects: a file imports a local file outside every layer". |
| La regla revisa el proyecto desde su carpeta | "checks the files of the project from its own folder, whatever the working folder". |
| El proyecto completo cumple la regla | `naming-review.spec.ts`: "NFR-MNT-001 the whole project passes npm run lint", y `npm run verify`. |

## Resultados

| Comando | Resultado |
|---|---|
| `ng test --test-path-patterns=module-boundaries` antes de la regla | `Tests: 34 failed, 18 passed, 52 total`. |
| `npm run verify` (Node 26.14.0, Linux) | Correcto: ESLint sin errores; `CSpell: Files checked: 13, Issues found: 0`; Prettier sin cambios; compilación de producción de 424,95 kB; `Test Suites: 5 passed`, `Tests: 159 passed, 159 total`. |
| `ng test --coverage` | 100 % de sentencias, ramas, funciones y líneas en `eslint.config.js`, `eslint-rules/layer-naming.js`, `app.ts`, `app.config.ts`, `app.routes.ts` y `app.html`. |

## Riesgos y pendientes

- La regla no exige que cada módulo de `features/` esté registrado en `app.routes.ts`: solo exige que, si se usa desde fuera, sea con carga diferida. Un módulo sin ruta sería código muerto, no una violación de límites.
- Dentro de una misma carpeta de un mismo módulo no se revisan dependencias circulares. Entre módulos no puede haberlas porque ningún módulo importa a otro, y la tabla de capas no tiene ciclos.
- `core` se trata como una sola capa; cuando ADR-001 detalle sus subcarpetas, la tabla puede afinarse.
- Un archivo en una carpeta que la regla de capas ya rechaza (por ejemplo, `features/sales/helpers/`) se clasifica como parte del módulo y no tiene dependencias permitidas: falla por las dos reglas.
- `eslint-plugin-boundaries` 7 avisa que `partialMatch` cambiará de valor por defecto en una versión mayor futura; la configuración ya lo fija en `false`.
