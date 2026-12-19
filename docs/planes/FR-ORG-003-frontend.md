# Plan — FR-ORG-003 · Crear y editar sedes

**Requisito:** [FR-ORG-003](../requisitos/01-acceso-sedes.md#fr-org-003--crear-y-editar-sedes)  
**Parte:** frontend  
**Fecha:** 2026-12-18  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Solo el Administrador crea y edita sedes. Los almacenamientos son de [FR-ORG-001](../requisitos/01-acceso-sedes.md#fr-org-001--almacenamientos-y-capacidad).

Parte frontend: pantalla de sedes. Pruebas: opciones ocultas sin permiso.

## Dependencias

- [FR-ORG-003](../requisitos/01-acceso-sedes.md#fr-org-003--crear-y-editar-sedes), backend: hecho (PR #29 en `main`, c1f6026). `GET /api/v1/sites`, `POST /api/v1/sites` (`Idempotency-Key`, `{ name }`) y `PUT /api/v1/sites/{siteId}` (`{ name, version }`), solo para `ADMINISTRATOR` con alcance de organización; errores 403 `ACCESS_DENIED`, 400 `SITE_NAME_INVALID`, 404 `RESOURCE_NOT_FOUND`, 409 `SITE_NAME_TAKEN` y 409 `CONCURRENT_MODIFICATION` ([ADR-009, sección 7](../adr/ADR-009-autenticacion-y-sesion.md#7-quién-pide-en-cada-solicitud-fr-org-003)).
- [FR-ACC-003](../requisitos/01-acceso-sedes.md#fr-acc-003--sesión-y-cierre), frontend: hecho. `CurrentSessionService` guarda en memoria la sesión con sus roles (`UserSession`, `RoleAssignment`).
- Los códigos `SITE_NAME_INVALID` y `SITE_NAME_TAKEN` ya están en `ApiErrorCode`.

No hace falta contrato OpenAPI ni ADR nuevos; ADR-001 y ADR-009 reciben precisiones.

## Decisiones aprobadas (responsable, 2026-12-18)

| Tema | Decisión | Motivo |
|---|---|---|
| Rama | `feat/FR-ORG-003-frontend` desde `main` con el PR #29 (c1f6026), en la carpeta local del responsable, sin commit. | El backend ya está en `main`. |
| Ruta y menú | Módulo `organization` cargado de forma diferida en `/sites` ("Sedes") dentro de `MainLayout`. La opción "Sedes" del menú solo aparece con `ADMINISTRATOR` de alcance de organización. | Es la prueba de la ficha: opciones ocultas sin permiso. |
| Regla de rol | `UserSession.hasOrganizationRole(name)` en `shared/model`, que usan el menú y el guard. | Una sola regla para ocultar la opción y proteger la ruta. |
| Guard de rol | `administratorRequiredGuard` en `core/guards`; sin el rol vuelve a `/` sin llamar a la API. El plan decía `organizationRoleGuard('ADMINISTRATOR')`: quedó sin argumentos porque `<module>.routes.ts` solo puede usar `core/guards` y no `shared/model`, donde está `RoleName`. | Escribir `/sites` a mano no abre una pantalla que solo mostraría 403. El backend sigue siendo quien decide. |
| Una sola página | `features/organization/pages/sites/`: formulario "Nueva sede" arriba y lista por nombre con su estado ("Activa"); "Editar" convierte la fila en un campo con Guardar y Cancelar. | Con un solo campo, páginas separadas para crear y editar suman navegación sin beneficio. |
| Validación al escribir | Nombre sin espacios en los extremos, de 1 a 100 caracteres, como el backend. Guardar se desactiva sin conexión, mientras se guarda y, al editar, si el nombre no cambió. La unicidad solo la decide el backend. | No se inventan reglas; el mismo nombre no cambia nada en el backend. |
| Errores | `SITE_NAME_TAKEN` y `SITE_NAME_INVALID`: mensaje del backend bajo el campo, conservando lo escrito. `CONCURRENT_MODIFICATION` y `RESOURCE_NOT_FOUND`: mensaje, se cierra la edición y se vuelve a cargar la lista. `ACCESS_DENIED` y sin red: mensaje. | La lista recargada muestra la versión actual para intentarlo de nuevo. |
| Idempotencia | Crear usa `SaveAttempt` y `Idempotency-Key`; editar envía `{ name, version }` sin clave, como dice OpenAPI. | `NFR-DATA-003` y el contrato. |

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama local `feat/FR-ORG-003-frontend` desde `main` actualizado.
3. [x] Escribir primero las pruebas y comprobar que fallan: `UserSession.hasOrganizationRole`, `organizationRoleGuard`, modelo, mapper, servicio HTTP, casos de uso, presentador, página, organismos, rutas, menú de `MainLayout` y `e2e/sites.e2e.ts`.
4. [x] Implementar el módulo `organization`, el guard, la regla de rol y el menú.
5. [x] Documentar: ficha, ADR-001, ADR-009, PROJECT_RULES, glosario, guía senior y README del frontend.
6. [x] Ejecutar `npm run verify` completo.

## Diseño

```text
src/app/shared/model/role-name.model.ts                       RoleName (ADMINISTRATOR)
src/app/shared/model/user-session.model.ts                    hasOrganizationRole(name)
src/app/core/guards/administrator-required.guard.ts           administratorRequiredGuard
src/app/layouts/main/main.layout.*                            menú derivado de la sesión; "Sedes" pide ADMINISTRATOR
src/app/app.routes.ts                                         /sites carga organization.routes de forma diferida
src/app/features/organization/
├── organization.routes.ts                                    SitesPage con el guard y el título "Sedes"
├── config/organization.config.ts                             provideOrganizationFeature()
└── pages/sites/
    ├── sites.page.*                                          SitesPage implements SitesView
    ├── model/                                                Site, SiteStatus, SiteName
    ├── interfaces/                                           SitesService, SitesView, SiteRequestDto, SiteUpdateRequestDto, SiteResponseDto
    ├── mappers/site.mapper.ts                                SiteMapper
    ├── services/sites-http.service.ts                        SitesHttpService
    ├── use-cases/                                            list-sites, create-site (SaveAttempt), rename-site
    ├── presenters/sites/sites.presenter.ts                   SitesPresenter
    ├── components/organisms/                                 site-form, site-list
    └── arguments/                                            SiteFormArgs, SiteListArgs, SiteEditArgs
e2e/support/session.ts                                        simulateSession acepta roles
e2e/sites.e2e.ts                                              pruebas de principio a fin de FR-ORG-003
```

## Criterios y pruebas

| Criterio | Prueba |
|---|---|
| Opciones ocultas sin permiso | `main.layout.spec.ts` ("FR-ORG-003 options by role"), `user-session.model.spec.ts`, `e2e/sites.e2e.ts` ("hides Sedes from a user without the role and keeps /sites closed") |
| La ruta no abre sin el rol | `administrator-required.guard.spec.ts`, `organization.routes.spec.ts`, `app.spec.ts` ("loads the organization module lazily under /sites"), `e2e/sites.e2e.ts` |
| El Administrador ve y abre la pantalla de sedes | `app.spec.ts` ("opens the page of the sites for the Administrator"), `main.layout.spec.ts`, `e2e/sites.e2e.ts` ("shows Sedes to the Administrator") |
| Crear una sede | `create-site.use-case.spec.ts`, `sites-http.service.spec.ts`, `sites.presenter.spec.ts`, `sites.page.spec.ts` ("creating a site"), `site-form.component.spec.ts`, `e2e/sites.e2e.ts` ("creates a site once, with an idempotency key") |
| Editar una sede con la versión leída | `rename-site.use-case.spec.ts`, `sites-http.service.spec.ts`, `sites.presenter.spec.ts`, `sites.page.spec.ts` ("renaming a site"), `site-list.component.spec.ts`, `e2e/sites.e2e.ts` ("renames a site with the version it read") |
| Nombre repetido, no válido o demasiado largo | `site-name.model.spec.ts`, `sites.presenter.spec.ts`, `sites.page.spec.ts`, `e2e/sites.e2e.ts` ("keeps the name and says why…") |
| Otra persona cambió la sede | `sites.presenter.spec.ts`, `sites.page.spec.ts` ("closes the edit when someone else changed the site"), `e2e/sites.e2e.ts` ("shows the current data when someone else changed the site") |
| Un solo envío y sin conexión no se guarda | `create-site.use-case.spec.ts` (NFR-DATA-003), `sites.page.spec.ts` ("does not send twice", "cannot create/save without connection") |

## Resultado de la verificación (2026-12-18)

- `npm run lint`: sin errores (ESLint, cspell, Prettier y tipos).
- `ng build --configuration production`: compila; el aviso de presupuesto inicial (500 kB) ya estaba en `main` (503,67 kB) y ahora es 504,68 kB. El módulo `organization` va en un chunk diferido de 13,79 kB.
- `ng test --coverage`: 89 suites, 950 pruebas; 100 % de líneas, ramas, funciones y sentencias.
- `npm run e2e`: 96 pruebas (48 en computador y 48 en celular), 12 nuevas de `FR-ORG-003`.

## Pendientes y riesgos

- Hoy solo existe `ADMINISTRATOR`, así que en la práctica todo usuario ve "Sedes"; el caso sin permiso se prueba con una sesión simulada con un rol de sede.
- El presupuesto inicial de 500 kB de `angular.json` ya se superaba en `main`; conviene revisarlo aparte.
- `administratorRequiredGuard` sirve solo para el Administrador; los permisos del catálogo (`FR-ACC-007`) necesitarán un guard general.
- Si la sesión cambia de roles mientras la pantalla está abierta, el menú lo refleja al leer la sesión de nuevo; la página abierta no se cierra sola, pero el backend responde 403.
- Inhabilitar sedes y la sede activa en el encabezado (`FR-ORG-002`) quedan fuera del alcance.

## Commit sugerido

```
git commit -m "feat(FR-ORG-003): add admin-only sites screen"
```
