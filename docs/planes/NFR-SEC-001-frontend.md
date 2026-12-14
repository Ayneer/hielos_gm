# Plan ejecutado — NFR-SEC-001 · Almacenamiento seguro de contraseñas

**Requisito:** [NFR-SEC-001](../requisitos/00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas)  
**Parte:** frontend  
**Fecha:** 2026-12-14  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Contraseñas con hash adecuado; nunca en texto plano ni en logs.

Parte frontend: no guarda ni registra la contraseña. Pruebas: la contraseña no queda en el almacenamiento del navegador.

## Dependencias

- [NFR-MNT-002](../requisitos/00-no-funcionales.md#nfr-mnt-002--módulos-con-límites-de-dominio-claros): hecho en frontend y backend.
- [NFR-SEC-001, backend](NFR-SEC-001-backend.md): terminado e integrado en `main` (PR #14), con `RawPassword` y [ADR-003](../adr/ADR-003-almacenamiento-contrasenas.md).

Aún no hay pantalla de ingreso ni de crear contraseña (`FR-ACC-001` y `FR-ACC-002`), y la sesión y el token esperan el ADR de autenticación y sesión. Por eso esta parte deja listas las protecciones que esas pantallas deben cumplir.

## Decisiones aprobadas (responsable, 2026-12-14)

| Tema | Decisión | Motivo |
|---|---|---|
| Modelo | `RawPassword` en `features/access/model`, igual al del backend: rechaza una contraseña vacía; `toString()`, `toJSON()` y la vista de consola de Node muestran `***`; solo `reveal()` da el valor, para el cuerpo de la solicitud HTTP. | Un `console.log`, un `JSON.stringify` o el manejador de errores de Angular no la muestran. La contraseña es exclusiva del módulo de acceso, por eso no va en `shared/model`. |
| Valor oculto | El valor vive en un `WeakMap` del archivo, no en un campo del objeto. | Las herramientas de desarrollo de Chrome muestran los campos privados (`#value`) de un objeto impreso en la consola; un `WeakMap` no queda a la vista. |
| Almacenamiento del navegador | Se permite para datos no sensibles, pero solo desde un servicio único en `src/app/core/storage/` (`BrowserStorageService`, con una lista cerrada de claves declaradas). ESLint prohíbe `localStorage`, `sessionStorage`, `indexedDB`, `caches`, `cookieStore` y `document.cookie` en el resto de `src/app`. Nunca se guardan contraseñas; los tokens de sesión esperan el ADR de autenticación. | Lo que se guarda en el navegador queda en un solo lugar y cada clave nueva se revisa en el PR. Una búsqueda por la palabra "password" se esquiva fácil. |
| Servicio de almacenamiento | No se crea todavía; lo crea la primera funcionalidad que necesite guardar algo. | Hoy no hay ninguna clave que guardar; sería código sin uso. |
| Consola | `no-console` en `src/app`, fuera de las pruebas. | Lo que se registra en la consola del navegador puede quedar en capturas o reportes. |
| Prueba de principio a fin | Un ayudante, `e2e/support/browser-storage.ts`, lee localStorage, sessionStorage, cookies, IndexedDB y Cache Storage. `FR-ACC-001` lo reutilizará escribiendo una contraseña real. | Hoy no hay formulario con contraseña. |
| Tema de `checks` | Nuevo tema `src/checks/security/`. | Las pruebas de seguridad no son convenciones de nombres ni de calidad. |

## Tareas

1. [x] Registrar este plan.
2. [x] Escribir primero las pruebas y verlas fallar: `raw-password.model.spec.ts`, `src/checks/security/password-handling.spec.ts`, `source-layout.spec.ts` (tema `security`) y `e2e/browser-storage.e2e.ts`.
3. [x] Implementar `RawPassword`, las reglas de ESLint y el ayudante de Playwright hasta que pasen.
4. [x] Actualizar la ficha (y una nota en `FR-ACC-001` y `FR-ACC-002`), ADR-001, ADR-003, el glosario, la guía senior y el README del frontend.
5. [x] Ejecutar `npm run verify` completo.

Primera propuesta: prohibir todo el almacenamiento del navegador. El responsable pidió poder guardar datos no sensibles, y se cambió por la regla de un solo servicio en `core/storage/` con claves declaradas.

## Diseño

```text
frontend/
├── eslint.config.js                                    no-console y almacenamiento fuera de core/storage
├── src/app/features/access/model/raw-password.model.ts RawPassword: reveal(), toString/toJSON = "***"
├── src/checks/security/password-handling.spec.ts       prueba las reglas de ESLint con archivos de ejemplo
└── e2e/
    ├── support/browser-storage.ts                      readBrowserStorage(page)
    └── browser-storage.e2e.ts                          valor sembrado y aplicación sin almacenamiento
```

## Pasos ejecutados

1. Se comprobó que la carpeta local estaba en `main` (b411904), igual que GitHub, y sin cambios. Se trabajó en un contenedor Linux con Node 26.15 sobre el mismo commit; `ng test --coverage` en `main`: 24 suites, 384 pruebas, 100 %.
2. Se escribieron primero las pruebas con un `RawPassword` vacío y sin reglas de ESLint: 26 fallaron.
3. Se implementaron `RawPassword` y las reglas. ESLint pidió dos ajustes: una prueba del modelo no puede importar `node:util` (regla de límites de ADR-001), así que la prueba con `inspect` de Node pasó a `src/checks/security`; y los parámetros no pueden llamarse `_name`.
4. Prueba de las pruebas: sin `toJSON()` en `RawPassword`, falló la prueba de JSON; se restauró. La prueba de principio a fin siembra un valor en cada almacenamiento para que el ayudante no dé un falso "vacío".
5. Se actualizó la documentación.

## Decisiones tomadas durante la ejecución

- `RawPassword.of` rechaza solo una contraseña ausente o vacía y conserva los espacios, como el backend. El largo y las demás reglas son de `FR-ACC-002`.
- Las pruebas (`*.spec.ts`) pueden usar la consola y el almacenamiento, para preparar y revisar casos. `src/main.ts` queda fuera de `src/app` y conserva su `console.error` si la aplicación no arranca.
- Una variable local que se llama igual que un almacenamiento (`const localStorage = new Map()`) no se rechaza, porque no es el del navegador.

## Archivos creados o modificados

- `frontend/src/app/features/access/model/raw-password.model.ts` y su `.spec.ts` (nuevos).
- `frontend/src/checks/security/password-handling.spec.ts` (nuevo).
- `frontend/src/checks/conventions/source-layout.spec.ts`: tema `security`.
- `frontend/eslint.config.js`: reglas `no-console`, `no-restricted-globals` y `no-restricted-properties`.
- `frontend/e2e/support/browser-storage.ts` y `frontend/e2e/browser-storage.e2e.ts` (nuevos).
- `frontend/README.md`: sección "Contraseñas", tema `checks/security` y pruebas de principio a fin.
- `docs/adr/ADR-001-arquitectura-base.md`: precisión del 2026-12-14 en la sección 2, `checks/security` y `core/storage`.
- `docs/adr/ADR-003-almacenamiento-contrasenas.md`: seguimiento.
- `docs/requisitos/00-no-funcionales.md`: ficha marcada y nota; `docs/requisitos/01-acceso-sedes.md`: nota en `FR-ACC-001` y `FR-ACC-002`.
- `docs/GLOSARIO-TECNICO.md`: almacenamiento del navegador, Cache Storage, cookie, IndexedDB, `localStorage` y `sessionStorage`, `no-console`, `RawPassword` y `WeakMap`; enmascaramiento.
- `docs/GUIA-SENIOR.md`: tema 4.6 y enlace desde 2.4.
- `docs/planes/NFR-SEC-001-frontend.md` (este plan).

## Criterio de aceptación → pruebas

| Criterio | Prueba |
|---|---|
| No registra la contraseña: el objeto que la lleva se muestra como `***` | `raw-password.model.spec.ts`: "prints as *** in text and template strings", "serializes as *** inside JSON, also when nested in a form", "shows *** when the console of Node prints the object", "keeps the password out of the fields of the object"; `password-handling.spec.ts`: "prints RawPassword as *** alone and inside other objects" |
| Solo se revela para la solicitud, sin perder datos | "gives the typed password only through reveal(), spaces included", "keeps each password apart", "rejects a missing or empty password", "accepts a password made only of spaces…" |
| No registra: la aplicación no escribe en la consola | `password-handling.spec.ts`: "rejects console.log / console.error / console.debug in the application", "rejects the console also in the storage service"; casos permitidos: pruebas y `main.ts` |
| No guarda: el almacenamiento del navegador solo desde `core/storage/` | "rejects %s outside core/storage" (13 formas: globales, `window.`, `globalThis.`, `self.` y `document.cookie`), "rejects the storage in any other folder of the application", "accepts %s in the storage service of core/storage", "accepts a local variable that only shares the name of a storage", "lets a test prepare and inspect the browser storage" |
| La contraseña no queda en el almacenamiento del navegador | `browser-storage.e2e.ts` (escritorio y celular): "the storage check finds a value left in each storage" y "the application leaves the browser storage empty" |

## Resultados

En un contenedor Linux con Node 26.15, desde `frontend/`:

- Rojo: 26 de 47 pruebas de los archivos nuevos fallaron antes de implementar.
- `npm run lint`: sin errores (ESLint, cspell con 58 archivos, Prettier y `typecheck`).
- `ng build --configuration production`: correcto.
- `ng test --coverage`: **26 suites y 428 pruebas aprobadas** (384 anteriores y 44 nuevas); cobertura de **100 %** en sentencias, ramas, funciones y líneas.
- Playwright: **8 aprobadas** (4 anteriores y 4 nuevas, en escritorio y celular). Se ejecutó con el Chromium ya instalado en el contenedor, porque no se pudo descargar el de `@playwright/test` 1.65.2; la configuración del proyecto no cambió.

## Riesgos y pendientes

- **No se ejecutó en Windows** ni en GitHub Actions: falta `npm run verify` en el equipo del responsable.
- **ESLint no ve todo:** un acceso indirecto (`window['local' + 'Storage']`) o una biblioteca externa que use el almacenamiento no se detectan. La prueba de principio a fin de cada pantalla con contraseña es la segunda barrera.
- **El gestor de contraseñas del navegador** puede ofrecer guardarla; eso lo controla el usuario y no es almacenamiento de la aplicación. `FR-ACC-001` y `FR-ACC-002` deben usar `autocomplete="current-password"` y `"new-password"`.
- El `BrowserStorageService` y su lista de claves los crea la primera funcionalidad que necesite guardar algo; dónde vive el token de sesión lo decide el ADR de autenticación y sesión.
- Fuera de alcance: los formularios con contraseña (`FR-ACC-001`, `FR-ACC-002`) y las reglas de contraseña.

## Commit sugerido

```
git add frontend/src/app/features frontend/src/checks/security frontend/src/checks/conventions/source-layout.spec.ts frontend/eslint.config.js frontend/e2e frontend/README.md docs/adr/ADR-001-arquitectura-base.md docs/adr/ADR-003-almacenamiento-contrasenas.md docs/requisitos/00-no-funcionales.md docs/requisitos/01-acceso-sedes.md docs/GLOSARIO-TECNICO.md docs/GUIA-SENIOR.md docs/planes/NFR-SEC-001-frontend.md
git commit -m "feat(NFR-SEC-001): keep passwords out of browser storage and console"
```
