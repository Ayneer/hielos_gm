# Plan ejecutado — NFR-MNT-001 · Idioma técnico y de documentación

**Requisito:** [NFR-MNT-001](../requisitos/00-no-funcionales.md#nfr-mnt-001--idioma-técnico-y-de-documentación)  
**Parte:** frontend  
**Fecha:** 2026-12-07  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Código, contratos API, estados, campos, enums y comentarios en inglés; documentación de producto en español.

Parte frontend: identificadores y comentarios en inglés; textos visibles en español. Pruebas: revisión automática de estilo y nombres.

## Decisiones aprobadas antes de empezar

| Tema | Decisión | Motivo |
|---|---|---|
| Dependencias | No tiene. | Ficha del requisito. |
| OpenAPI y ADR | No se requieren nuevos. Se aplica la sección 2 de [ADR-001](../adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture) (Clean Architecture). | Es configuración de herramientas de revisión; no se consume ningún endpoint. |
| Estilo y nombres | ESLint 10 con `angular-eslint` 22.8 y `typescript-eslint` 8.75: `naming-convention` (camelCase, PascalCase, UPPER_CASE), prefijo `app` en selectores y reglas de plantillas. Prettier (ya instalado) con `--check` dentro de `npm run lint`. | Herramientas estándar de Angular. |
| Inglés en código | cspell 10.7 con diccionario en inglés sobre los `.ts` y `.js`; la lista de palabras propias del proyecto quedó vacía porque no hizo falta. | Separa camelCase, por lo que detecta palabras en español dentro de identificadores y comentarios. |
| Español en la interfaz | cspell con `@cspell/dict-es-es` sobre el texto entre etiquetas de las plantillas `.html`; ignora etiquetas, interpolaciones y bloques de control. | Verifica los textos visibles. Límite: no revisa atributos visibles como `placeholder`; se completa en `NFR-UX-001`. |
| Capas (ADR-001, sección 2) | Ajustada a la sección 2 de [ADR-001](../adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture) aprobada el 2026-12-07. Carpetas cerradas: en `src/app/` solo `core/`, `layouts/`, `shared/`, `features/` y `app.ts`, `app.config.ts`, `app.routes.ts`; en `shared/` solo `components/`, `arguments/`, `helpers/`, `interfaces/`, `model/`, `pipes/`, `directives/`; en `features/<module>/` solo `model/`, `interfaces/`, `mappers/`, `services/`, `use-cases/`, `presenters/`, `pages/`, `components/`, `arguments/`, `config/` y `<module>.routes.ts`. Nombres: `*.model.ts`; `*.service.interface.ts` con clase `*Service`; `*.dto.ts` con `*Dto`; `*.mapper.ts` con `*Mapper`; `*-http.service.ts` con `*HttpService`; `*.use-case.ts` con `*UseCase`; `*.presenter.ts` con `*Presenter`; `*.page.ts` con `*Page`; `*.component.ts` con `*Component`; `*.args.ts` con `*Args`; `<module>.config.ts` con `provide<Module>Feature()`; `*.layout.ts` con `*Layout`; `*.helper.ts`. La regla local de ESLint no tiene carpetas propias: lee la tabla de `eslint.config.js`. | Nombres de capas en inglés según ADR-001. Las reglas de dependencias entre capas son de `NFR-MNT-002`. |
| Un solo comando | `npm run lint` (ESLint, cspell y Prettier) se incluye en `verify`: `npm run lint && ng build --configuration production && ng test`. Se actualiza la expectativa de la prueba de `NFR-FE-001` sobre `verify`. | La revisión queda en el comando de verificación; la prueba se refuerza, no se debilita. |

## Tareas

1. Registrar este plan en `docs/planes/NFR-MNT-001-frontend.md`.
2. Escribir primero las pruebas `NFR-MNT-001` y comprobar que fallan. Errores: identificador o comentario en español, `ñ` o tilde, snake_case, selector sin prefijo `app`, texto en inglés en una plantilla, carpeta de capa desconocida o en español (`casos-de-uso`), archivo o clase sin el sufijo de su capa (`register-sale.ts`, `RegisterSale`). Correctos: un módulo de ejemplo con las cuatro capas, código en inglés y plantilla en español. También: todo el proyecto pasa la revisión.
3. Instalar las herramientas con versión exacta y crear `eslint.config.js`, la regla `eslint-rules/layer-naming.js`, `cspell.json` y el script `lint`.
4. Corregir lo que la revisión encuentre en el código actual.
5. Ejecutar `npm ci`, `npm run verify` con cobertura (100 % en la regla de capas) y todas las pruebas del backend.
6. Actualizar el README de la raíz, el glosario técnico (ESLint, Prettier, cspell) y la ficha (`[x] hecho` en la parte frontend).
7. Completar este plan con los resultados reales.

## Archivos previstos

`frontend/package.json`, `frontend/package-lock.json`, `frontend/eslint.config.js`, `frontend/eslint-rules/layer-naming.js`, `frontend/cspell.json`, `frontend/angular.json`, `frontend/src/naming-review.spec.ts`, `frontend/src/layer-naming.spec.ts`, `frontend/src/project-setup.spec.ts` (solo la expectativa de `verify`), `README.md`, `docs/GLOSARIO-TECNICO.md`, `docs/requisitos/00-no-funcionales.md`, `docs/planes/NFR-MNT-001-frontend.md`.

## Pasos ejecutados

1. Se escribieron primero `src/naming-review.spec.ts` y `src/layer-naming.spec.ts`, y se cambió en `src/project-setup.spec.ts` la expectativa de `verify`.
2. Se ejecutó `ng test` sin las herramientas instaladas: fallaron 3 de 4 suites (`Cannot find module 'eslint'` en las dos nuevas y la expectativa de `verify` en `NFR-FE-001`); `Tests: 1 failed, 15 passed`.
3. Se instalaron con versión exacta ESLint 10.16.0, `angular-eslint` 22.8.0, `typescript-eslint` 8.75.0, cspell 10.7.0, `@cspell/dict-es-es` 3.0.9 y `eslint-config-prettier` 10.1.9. Se repitió `ng test`: fallaron de nuevo las mismas 3 suites, ahora por `Cannot find module '../eslint.config.js'` y `'../eslint-rules/layer-naming.js'`.
4. Se crearon `eslint.config.js`, `eslint-rules/layer-naming.js`, `cspell.json` y el script `lint`, y se agregó `npm run lint` al inicio de `verify`.
5. Durante la ejecución, el usuario amplió la sección 2 de ADR-001 con las carpetas del frontend. La regla de capas se reescribió para leer una tabla de carpetas y nombres, y se completó con la tabla aprobada. Se agregaron pruebas de error y de correcto para cada carpeta y sufijo.
6. Ajustes encontrados al ejecutar:
   - Prettier reformateó `src/main.ts`, `src/project-setup.spec.ts` y las pruebas nuevas. Solo cambió el formato.
   - `src/index.html` quedó fuera de Prettier: su formato cambia `<meta ...>` por `<meta ... />` y rompería una prueba de `NFR-FE-001`, que no se tocó. ESLint y cspell sí lo revisan.
   - cspell aceptaba "Ventas" porque es nombre de una empresa del diccionario `companies`. Se desactivó ese diccionario para `.ts` y `.js`.
   - Para el texto de las plantillas se desactivaron los diccionarios técnicos en inglés (`typescript`, `npm`, `softwareTerms` y otros), que aceptaban palabras como "history".
   - El entorno jsdom de Jest no trae `structuredClone`, que ESLint usa. Las dos pruebas nuevas lo definen con `node:v8` solo si falta.
7. Se borró `node_modules`, se ejecutó `npm ci` y luego `npm run verify` y `ng test --coverage`.
8. Se ejecutaron todas las pruebas del backend.
9. Se actualizaron el README de la raíz, el glosario técnico y la ficha del requisito.

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `frontend/eslint.config.js` | Nuevo. Reglas de nombres (ASCII, sin `snake_case`), prefijo `app`, reglas recomendadas de TypeScript, plantillas y accesibilidad, y la tabla de capas de ADR-001. |
| `frontend/eslint-rules/layer-naming.js` | Nuevo. Regla local guiada por tabla: carpetas cerradas, nombre de archivo, sufijo de clases, interfaces y tipos, y nombre de la función `provide<Module>Feature`. |
| `frontend/cspell.json` | Nuevo. Inglés en `.ts` y `.js` (sin revisar textos entre comillas); español en el texto de las plantillas `.html`. |
| `frontend/package.json`, `frontend/package-lock.json` | Herramientas con versión exacta; scripts `lint` y `verify`. |
| `frontend/src/naming-review.spec.ts` | Nuevo. Pruebas de idioma, nombres, selector y plantillas, y del proyecto completo. |
| `frontend/src/layer-naming.spec.ts` | Nuevo. Pruebas de la regla de capas y de la tabla del proyecto. |
| `frontend/src/project-setup.spec.ts` | Expectativa de `verify` y formato de Prettier. |
| `frontend/src/main.ts` | Solo formato de Prettier. |
| `README.md` | Comando `lint`, qué revisa y versiones. |
| `docs/GLOSARIO-TECNICO.md` | ESLint, Prettier y cspell. |
| `docs/requisitos/00-no-funcionales.md` | Parte frontend de `NFR-MNT-001` en `[x] hecho`. |
| `docs/planes/NFR-MNT-001-frontend.md` | Este plan con los resultados. |

`frontend/angular.json` no cambió: Jest ya mide la cobertura de la regla porque las pruebas la cargan.

## Criterio de aceptación → prueba

| Criterio | Prueba |
|---|---|
| Identificadores en inglés | `naming-review.spec.ts`: "rejects a Spanish word inside an identifier", "accepts English code with UPPER_CASE enum values and quoted header names". |
| Solo caracteres ASCII en identificadores | "rejects an identifier with the letter ñ", "rejects an identifier with an accented letter". |
| Convenciones de nombres | "rejects snake_case variables, functions and classes". |
| Comentarios en inglés | "rejects a comment written in Spanish", "rejects an accented Spanish word in a comment", "rejects a Spanish comment in the local lint rules". |
| Textos visibles en español | "rejects English text shown to the user in a template", "accepts a Spanish template and ignores tags, bindings and control flow", "leaves Spanish user texts inside string literals to the template review". |
| Prefijo `app` en selectores | "rejects a component selector without the app prefix". |
| Carpetas de capa en inglés (ADR-001) | `layer-naming.spec.ts`: "rejects a layer folder written in Spanish", "rejects a folder that the table does not list", "rejects a file that the table does not list at a closed folder", y en la tabla del proyecto `casos-de-uso`, `paginas`, `helpers`, `shared/utils`, `main-menu.ts`, `shared/money.ts` y `features/sales/sales.ts`. |
| Nombres de archivo y sufijos por capa (ADR-001) | `layer-naming.spec.ts`: un caso correcto y dos de error (archivo y nombre) por cada carpeta de la tabla del proyecto, más "rejects a class without the suffix of its folder", "rejects interfaces and type aliases without the suffix of their file", "rejects an anonymous class where a suffix is required" y "checks the file name of a test but not the names of its test doubles". |
| `provide<Module>Feature()` | "requires the configuration file to carry the module name", "rejects a misnamed provide function in the configuration" y `config/sales.config.ts` con `provideSales` en la tabla del proyecto. |
| Revisión automática del proyecto | "the whole project passes npm run lint" y `npm run verify`. |

## Resultados

| Comando | Resultado |
|---|---|
| `ng test` antes de implementar | 3 suites fallan; `Tests: 1 failed, 15 passed, 16 total` (sin herramientas) y luego las mismas suites fallan por falta de `eslint.config.js` y de la regla. |
| `npm ci` (sin `node_modules`) | Correcto. |
| `npm run verify` | Correcto: ESLint sin errores; `CSpell: Files checked: 12, Issues found: 0`; `All matched files use Prettier code style!`; compilación de producción de 424,95 kB; `Test Suites: 4 passed`, `Tests: 105 passed, 105 total`. |
| `ng test --coverage` | 100 % de sentencias, ramas, funciones y líneas en `eslint-rules/layer-naming.js`, `eslint.config.js`, `app.ts`, `app.config.ts`, `app.routes.ts` y `app.html`. |
| `.\gradlew.bat build` (backend) | En `backend/` falló con `NoSuchFileException ... in-progress-results-generic.bin`, porque otra sesión estaba ejecutando Gradle sobre el mismo `build/`. En una copia de `backend/` sin `build/`: `BUILD SUCCESSFUL`, con Checkstyle y pruebas. |

## Riesgos y pendientes

- cspell es una revisión aproximada: una palabra en español que también exista en inglés (por ejemplo, "total", "error" o "data") no se detecta. No reemplaza la revisión de código.
- cspell no revisa los textos entre comillas del código ni los atributos visibles de las plantillas (`placeholder`, `title`, `aria-label`), ni las plantillas en línea (`template:`). Los textos para el usuario en `.ts` y los atributos se completan en `NFR-UX-001`.
- Los comentarios HTML (`<!-- -->`) de las plantillas no se revisan.
- ADR-001 no define sufijos para `shared/pipes` ni `shared/directives`, y no detalla las subcarpetas de `core/`. La regla solo controla esas carpetas como permitidas.
- Dentro de `features/` la regla no impide archivos sueltos fuera de un módulo (`features/x.ts`) ni nombres de módulo en español (`features/ventas/`).
- Los mappers se revisan por nombre de archivo, y por sufijo `Mapper` solo si son clases.
- Las reglas de dependencias entre capas se implementan en `NFR-MNT-002`.
- Las pruebas del backend se ejecutaron sobre una copia, con los cambios en curso de la otra sesión; conviene repetir `.\gradlew.bat build` en `backend/` cuando esa sesión termine.
