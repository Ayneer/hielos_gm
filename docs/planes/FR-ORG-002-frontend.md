# Plan — FR-ORG-002 · Separación de datos por sede

**Requisito:** [FR-ORG-002](../requisitos/01-acceso-sedes.md#fr-org-002--separación-de-datos-por-sede)  
**Parte:** frontend  
**Fecha:** 2026-12-19  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Operaciones, inventarios y cuentas quedan en su sede y no se mezclan.

Parte frontend: selector de sede activa visible. Pruebas: cambio de sede.

## Dependencias

- [FR-ORG-002](../requisitos/01-acceso-sedes.md#fr-org-002--separación-de-datos-por-sede), backend: hecho (PR #32 en `main`, `1b31e79`). La sesión trae `sites`, las rutas por sede exigen `X-Site-Id` ([ADR-011](../adr/ADR-011-sede-activa.md)) y existen `GET/POST /storage-locations` y `GET/PUT /storage-locations/{storageLocationId}`.
- [FR-ACC-003](../requisitos/01-acceso-sedes.md#fr-acc-003--sesión-y-cierre) y [FR-ORG-003](../requisitos/01-acceso-sedes.md#fr-org-003--crear-y-editar-sedes), frontend: hechos.

No hace falta contrato OpenAPI ni ADR nuevos; ADR-011, ADR-001 y ADR-009 reciben precisiones.

## Decisiones aprobadas (responsable, 2026-12-19)

El responsable eligió en la tarjeta de opciones demostrar el cambio de sede con el selector y una pantalla básica de almacenamientos, y aprobó el plan.

| Tema | Decisión | Motivo |
|---|---|---|
| Qué demuestra el cambio de sede | Pantalla básica "Almacenamientos" (`/storage-locations`, solo Administrador): lista de la sede activa, crear (nombre, unidad kg, capacidad) y editar (nombre y capacidad con versión). Al cambiar de sede la lista se vuelve a leer. | Es lo único por sede que existe en el backend; sin una pantalla, el cambio de sede no se ve. Igual que el backend adelantó lo básico de FR-ORG-001. |
| Sedes de la sesión | `UserSession` gana `sites: VisibleSite[]` (`{ id, name }`) desde `GET /auth/session`; `SignInResponseDto` y `CurrentSessionResponseDto` agregan `sites`. El plan decía `SiteOption`: se llamó `VisibleSite`, como el esquema de OpenAPI. | ADR-011, sección 3. |
| Dónde vive la sede activa | `ActiveSiteService` en `core/session`, como signal, porque lo usan el layout, el interceptor y las páginas. | Mismo criterio que `CurrentSessionService`. |
| Recordar la sede al recargar | En `sessionStorage` (por pestaña), por medio del primer `BrowserStorageService` en `core/storage/` con la clave declarada `BrowserStorageKey.ACTIVE_SITE_ID` (`hielos-gm.active-site-id`). Cerrar sesión o su fin borra las claves. Solo el id, que no es sensible. | Sin esto, recargar cambia de sede sin aviso. Por pestaña respeta ADR-011: dos pestañas, dos sedes. ADR-001 ya prevé ese servicio. |
| Sede por defecto | La guardada si sigue en `sites`; si no, la primera por nombre. Con una sola sede queda elegida. | No inventa un paso extra; el selector siempre visible muestra en qué sede se está. |
| Sin sedes | El selector dice "Sin sedes" y las pantallas por sede muestran un aviso; al Administrador, con enlace a "Sedes". Las solicitudes no envían `X-Site-Id`. | El backend respondería 400 `ACTIVE_SITE_REQUIRED`. |
| Selector | `<select>` "Sede activa" en el encabezado de `MainLayout`, visible siempre (también con una sola sede), compacto en celular. Se desactiva mientras se guarda o se cierra sesión. | "Selector de sede activa visible". |
| Encabezado `X-Site-Id` | `activeSiteInterceptor` en `core/interceptors`: los servicios por sede marcan la solicitud con `withActiveSite()` (como `withIdempotencyKey`) y el interceptor pone la sede activa. Las demás solicitudes salen sin él. | Explícito por solicitud; las rutas que no son de una sede no lo llevan. |
| Al cambiar de sede | La página por sede vuelve a leer sus datos y cierra el formulario de crear o editar sin guardar. | Lo escrito pertenece a la otra sede. |
| Sedes nuevas | Crear o renombrar en `/sites` vuelve a leer la sesión (`RefreshVisibleSitesUseCase`, que usa `restore()`) para que el selector tenga la sede nueva sin recargar; si falla, la muestra la siguiente recarga. | ADR-011 dice que hoy aparece solo al recargar. |
| Seguir la sede desde la página (al implementar) | Una página no puede usar `core/session` (ADR-001). La página de almacenamientos sigue la sede por su contrato (`StorageLocationsService.activeSiteChanges()`, `FollowActiveSiteUseCase`) y su presentador se desuscribe al cerrarse (`takeUntilDestroyed`). | Respeta los límites entre capas sin excepciones nuevas. |
| Rutas (al implementar) | El módulo `organization` declara `/sites` y `/storage-locations` y se carga en la ruta vacía de `MainLayout`; una ruta vacía con `pathMatch: 'full'` va antes para que `/` no cargue el módulo. | Las pruebas de celular de `sites.e2e.ts` mostraron que cargar el módulo en `/` retrasaba la pantalla principal. |
| 404 de la sede | Si el backend responde 404 por la sede (p. ej. ya no la ve), la página muestra el mensaje y recarga la sesión, que corrige la lista del selector. | No revela nada de otra sede. |
| Capacidad | Ajuste al implementar: se escribe en formato colombiano, como el dinero (`NFR-DATA-001`): punto entre miles y coma antes de hasta 3 decimales (`1.500,25`, `204,5`, `1500`). El plan decía "coma o punto decimal", pero así `1.500` sería 1,5 kg para quien escribe miles con punto. Mayor que 0 y hasta 999.999.999,999; se envía como cadena con punto y se muestra igual ("1.500,25 kg"). La unidad es un `<select>` con "kg" y no se edita. | Mismas reglas del backend; errores `STORAGE_*` bajo su campo. |


## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama local `feat/FR-ORG-002-frontend` desde `main` (`1b31e79`).
3. [x] Escribir primero las pruebas y comprobar que fallan.
4. [x] `sites` en la sesión, `BrowserStorageService`, `ActiveSiteService` y `activeSiteInterceptor`.
5. [x] Selector "Sede activa" y opción "Almacenamientos" en `MainLayout`.
6. [x] Página de almacenamientos en el módulo `organization`.
7. [x] `SitesPage` vuelve a leer la sesión tras crear o renombrar.
8. [x] `e2e/active-site.e2e.ts`.
9. [x] Documentar: ficha de FR-ORG-002 y nota en FR-ORG-001, ADR-011, ADR-001, ADR-009, PROJECT_RULES, glosario, guía senior y README del frontend.
10. [x] Ejecutar `npm run verify` completo.

## Diseño

```text
src/app/shared/model/visible-site.model.ts                VisibleSite { id, name }
src/app/shared/arguments/{text-input,form-field}.args.ts  + inputMode ('decimal') y hint (FormFieldArgs)
src/app/shared/model/user-session.model.ts                + sites
src/app/shared/interfaces/current-session-response.dto.ts + sites
src/app/core/storage/browser-storage.service.ts           BrowserStorageService (clave cerrada activeSiteId, sessionStorage)
src/app/core/session/active-site.service.ts               ActiveSiteService: activeSite, choose(id), sigue a la sesión
src/app/core/interceptors/active-site.interceptor.ts      withActiveSite() + X-Site-Id
src/app/layouts/main/main.layout.*                        selector "Sede activa"; opción "Almacenamientos" (Administrador)
src/app/app.routes.ts / organization.routes.ts            /sites y /storage-locations en el módulo organization
src/app/features/organization/pages/storage-locations/
├── storage-locations.page.*                              StorageLocationsPage implements StorageLocationsView
├── model/                                                StorageLocation, StorageLocationName, StorageCapacity, InventoryUnit
├── interfaces/                                           service, view, request/response DTO
├── mappers/, services/storage-locations-http.service.ts
├── use-cases/                                            list, create (SaveAttempt), update, follow-active-site
├── presenters/storage-locations.presenter.ts
└── components/organisms/                                 storage-location-form, storage-location-list
src/app/features/organization/pages/sites/                RefreshVisibleSitesUseCase: tras crear o renombrar, vuelve a leer la sesión
e2e/active-site.e2e.ts                                    cambio de sede con dos sedes y X-Site-Id
```

## Pruebas (primero en rojo, con el ID `FR-ORG-002`)

- `ActiveSiteService`: sede guardada válida, guardada que ya no existe, primera por nombre, una sola, ninguna, cambio de sede y al cerrar sesión se olvida.
- `BrowserStorageService`: solo claves declaradas; nada fuera de `core/storage` (regla de ESLint existente).
- `activeSiteInterceptor`: con marca y sede pone `X-Site-Id`; sin marca o sin sede no lo pone.
- `MainLayout`: el selector muestra las sedes, cambia la sede activa, visible con una sola sede, "Sin sedes", desactivado al cerrar sesión; "Almacenamientos" oculto sin Administrador.
- Almacenamientos: modelo y valores (límites de nombre y capacidad, coma y punto), mapper, servicio HTTP (`X-Site-Id`, `Idempotency-Key`), casos de uso, presentador (cambio de sede recarga y cierra formularios; errores `STORAGE_*`, 409, 404, `ACTIVE_SITE_REQUIRED`, sin red), página y organismos.
- `SitesPage`: tras crear o renombrar vuelve a leer la sesión.
- e2e `active-site.e2e.ts` (computador y celular): dos sedes con almacenamientos distintos; cambiar de sede cambia la lista y cada solicitud lleva el `X-Site-Id` de la sede elegida; recargar conserva la sede; otra pestaña puede tener otra sede.
- `npm run verify` completo, con cobertura ≥ 80 % (objetivo 100 %).

## Documentos

Ficha de FR-ORG-002 (y nota en FR-ORG-001 frontend: queda lo que falte de su pantalla), ADR-011 (seguimiento), ADR-001 (`core/storage`, interceptor), ADR-009 (`sites` en la sesión del frontend), PROJECT_RULES, glosario (sede activa en el frontend, `sessionStorage`), guía senior y README del frontend.

## Criterios y pruebas

| Criterio | Prueba que lo demuestra |
|---|---|
| Selector de sede activa visible | `main.layout.spec.ts` (`FR-ORG-002 selector of the active site`: sedes de la sesión, visible con una sola sede, "Sin sedes", espera al guardar y al cerrar sesión); `e2e/active-site.e2e.ts` (selector en el encabezado, en computador y celular) |
| Cambio de sede | `active-site.service.spec.ts` (elegir, ignorar una sede ajena, primera por nombre, recarga, sede que sale de la sesión, `changes`); `storage-locations.presenter.spec.ts` (relee la lista y descarta la de la sede anterior); `storage-locations.page.spec.ts` (cierra formularios y aviso); `e2e/active-site.e2e.ts` (cambiar de sede muestra solo los almacenamientos de la nueva, con su `X-Site-Id`) |
| Los datos de una sede no se mezclan | `active-site.interceptor.spec.ts` (`X-Site-Id` solo en solicitudes marcadas, leído al salir); `storage-locations-http.service.spec.ts`; `e2e/active-site.e2e.ts` (crear queda solo en la sede activa; otra pestaña trabaja en otra sede; la recarga conserva la sede) |
| La sede se guarda sin datos sensibles | `browser-storage.service.spec.ts` (solo claves declaradas, solo `sessionStorage`, almacenamiento rechazado); `current-session.service.spec.ts` (cerrar sesión y su fin la borran); `e2e/browser-storage.e2e.ts` sigue vacío sin elegir sede |
| Validación de almacenamientos | `storage-capacity.model.spec.ts` y `storage-location-name.model.spec.ts` (límites y formato colombiano); `storage-locations.page.spec.ts` (mensajes bajo cada campo, errores del backend, 409) |
| El selector conoce las sedes nuevas | `sites.presenter.spec.ts` (`FR-ORG-002 the sites of the selector`) |

## Resultado de la verificación (2026-12-19)

- `npm run verify` completo, con salida 0.
- `npm run lint`: sin errores (ESLint, cspell, Prettier y tipos).
- `ng build --configuration production`: compila. El aviso de presupuesto inicial (500 kB) ya estaba en `main`; pasa de 504,68 kB a 511,81 kB por `ActiveSiteService`, el interceptor y `@angular/core/rxjs-interop`. El módulo `organization` va en un chunk diferido de 33,24 kB.
- `ng test --coverage`: 107 suites, 1124 pruebas; 100 % de líneas, ramas, funciones y sentencias.
- `npm run e2e`: 108 pruebas (54 en computador y 54 en celular), 12 nuevas de `FR-ORG-002`.

## Pendientes y riesgos

- `FR-ORG-001`, frontend, sigue pendiente: inhabilitar, unidad compatible y capacidad por debajo de lo almacenado. La pantalla de almacenamientos ya existe y crece con ese requisito.
- Hoy solo el Administrador usa páginas de una sede. Con `FR-ACC-006` y `FR-ACC-007` un rol de sede verá solo su sede en el selector; el selector ya funciona con una sola.
- Si se inhabilita una sede (más adelante), el selector la quitará al leer la sesión de nuevo; un 404 de la sede activa ya provoca esa lectura.
- El presupuesto inicial de 500 kB de `angular.json` se supera desde antes; conviene revisarlo aparte.
- Las pruebas e2e se ejecutaron en Linux; el selector en celular se revisó con el perfil Pixel 7 de Playwright, no en un teléfono real.

## Ajustes del responsable (2026-12-19)

Después de revisar la pantalla:

- El formulario de un almacenamiento nuevo pasa a una modal. Se abre con el botón "Nuevo almacenamiento", de tamaño normal y con el ícono `plus-lg`, y termina en Cancelar y Crear. Cancelar, la X y Escape la cierran y olvidan lo escrito. Crear con éxito la cierra, y cambiar de sede también.
- Íconos de Bootstrap Icons (`bootstrap-icons` 1.13.2, versión exacta), cargados en `angular.json`. `ButtonArgs.icon` pone uno antes del texto.
- Nueva molécula `ModalComponent` sobre `<dialog>` ([ADR-008](../adr/ADR-008-atomic-design-frontend.md), precisión del 2026-12-19).
- Altura de los controles, elegida por el responsable ("Normal en PC, 48 px en celular"): `.form-control`, `.form-select` y `.btn` usan la altura de Bootstrap con mouse y 48 px con `@media (pointer: coarse)`. Se quitó el `min-height: 48px` de `TextInputComponent`, `ButtonComponent`, `IconButtonComponent`, el enlace de recuperar contraseña y el selector de sede; el menú no cambia.
- Pruebas: `button.component.spec.ts` (ícono, y spinner en su lugar al estar ocupado), `modal.component.spec.ts` (abre, no reabre, cierra, X, Escape), `storage-location-form.component.spec.ts` (Cancelar y Crear), `storage-locations.page.spec.ts` (abre la modal con su ícono, Cancelar, X, Escape, se cierra al crear y al cambiar de sede) y `e2e/active-site.e2e.ts` (crear en la modal, cancelar sin crear, altura menor de 48 px en computador y de al menos 48 px en celular).
- Verificación con los ajustes (2026-12-19): `npm run verify` con salida 0. `ng test --coverage`: 108 suites, 1139 pruebas, 100 % en todas las métricas. `npm run e2e`: 112 pruebas (56 por proyecto). El inicial pasa a 597,60 kB (110,91 kB comprimido) por el CSS de Bootstrap Icons (87 kB sin comprimir); sigue bajo el error de 1 MB, con el aviso de 500 kB que ya existía. La fuente de íconos se descarga aparte, solo cuando se usa.
- Lista en tarjetas (opción A de las maquetas, elegida por el responsable): cada almacenamiento es una tarjeta con ícono, nombre, "Capacidad X kg", menú de tres puntos y una barra de lo almacenado contra la capacidad, con su porcentaje y "Quedan X kg" o "Supera la capacidad en X kg". Verde por debajo de 80 %, ámbar desde 80 % hasta lleno y roja al superarla. Una columna en celular, dos desde `md` y tres desde `xl`.
  - Lo almacenado llega con `FR-INV-004`. Hasta entonces la página pasa `stored: {}` y cada tarjeta muestra 0 kg. `StorageUsage` (modelo) calcula porcentaje, nivel y diferencia en milésimas, sin punto flotante.
  - El menú (`ActionMenuComponent`, nueva molécula de `shared`) tiene hoy solo Editar. Inhabilitar llega con `FR-ORG-001`; eliminar no existe en las reglas.
  - Editar abre una modal ("Editar almacenamiento") con nombre y capacidad, Cancelar y Guardar (`StorageLocationEditFormComponent`), en lugar del formulario dentro de la fila. Mientras se guarda, la X y Escape no la cierran.
  - Pruebas: `storage-usage.model.spec.ts`, `action-menu.component.spec.ts`, `storage-location-edit-form.component.spec.ts`, `storage-location-list.component.spec.ts` (tarjetas, barra en verde, ámbar y rojo, menú), `storage-locations.page.spec.ts` (editar en modal) y `e2e/active-site.e2e.ts` (tarjeta con su barra y edición desde el menú, en computador y celular).
- Verificación con las tarjetas (2026-12-19): `npm run verify` con salida 0; 111 suites y 1162 pruebas con 100 % en todas las métricas; 114 e2e. Inicial de 600,08 kB, con el mismo aviso de presupuesto.
- Pendiente aparte: el responsable pidió que las unidades se configuren, sin quedar atadas a kg. Es un cambio de regla del SPEC y del modelo y se propone en otro hilo.

## Commit sugerido

```
git commit -m "feat(FR-ORG-002): add active site selector and site storage locations screen"
```
