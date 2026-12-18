# Plan ejecutado — FR-ORG-003 · Crear y editar sedes

**Requisito:** [FR-ORG-003](../requisitos/01-acceso-sedes.md#fr-org-003--crear-y-editar-sedes)  
**Parte:** backend  
**Fecha:** 2026-12-18  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Solo el Administrador crea y edita sedes. Los almacenamientos son de [FR-ORG-001](../requisitos/01-acceso-sedes.md#fr-org-001--almacenamientos-y-capacidad) (decisión del responsable, 2026-12-18).

Parte backend: gestión de sedes restringida. Pruebas: rechazo a otros roles.

## Dependencias

- [FR-ACC-001](../requisitos/01-acceso-sedes.md#fr-acc-001--inicio-de-sesión), backend: hecho. La sesión ([FR-ACC-003](../requisitos/01-acceso-sedes.md#fr-acc-003--sesión-y-cierre)) también está hecha, y de ella salen el usuario, la organización y los roles de quien pide.
- [ADR-009](../adr/ADR-009-autenticacion-y-sesion.md): `SessionWebFilter` exige la sesión en toda ruta no pública.

## Decisiones aprobadas (responsable, 2026-12-18)

| Tema | Decisión | Motivo |
|---|---|---|
| Alcance | Solo sedes. El criterio queda "Solo el Administrador crea y edita sedes"; los almacenamientos van en `FR-ORG-001`. | `FR-ORG-001` ya trae la gestión de almacenamientos con sus validaciones de capacidad. |
| Quién pide | `SessionWebFilter` deja en la solicitud, además de la sesión, un `RequesterValue(userId, organizationId, roles)` de `model.shared.value`, con los roles de la sesión sin interpretar (revisión del responsable, 2026-12-18: cada módulo decide qué rol sirve a cada caso de uso). Los handlers de cualquier módulo lo leen con `Requesters.current(exchange)` de `entrypoint.api.shared` y lo pasan en el comando. Precisión de ADR-009. | `access` ya usa a `organization` (provisión inicial). Si `organization` leyera la sesión de `access`, habría un ciclo entre módulos y un uso de un entry point ajeno, que `ModuleBoundaryRules` rechaza. Con un tipo neutro ningún módulo depende de otro. |
| Permiso | Cada caso de uso declara su rol (`REQUIRED_ROLE`; en las sedes, `RoleAssignmentValue.ADMINISTRATOR`) y llama a `requester.requireOrganizationRole(REQUIRED_ROLE)`, que lanza `AccessDeniedException`: 403 `ACCESS_DENIED`, "Sin permiso", "No tienes permiso para esta acción.". El rol cuenta solo con alcance de organización. `RoleAssignmentValue` y `RoleScope` pasan de `model.access` a `model.shared` para que el solicitante pueda llevarlos. | El criterio solo pide el rol. Permisos por catálogo y por sede quedan para `FR-ACC-007`. |
| Rutas | `GET /api/v1/sites` (lista por nombre), `POST /api/v1/sites` con `{ name }` y `Idempotency-Key` (201), `PUT /api/v1/sites/{siteId}` con `{ name, version }` (200). Cuerpo `{ data: { id, name, status, version } }`. Las tres solo para el administrador. | La pantalla de sedes necesita la lista. Crear produce efectos (`NFR-DATA-003`). |
| Versión | Columna `version`, que sube en 1 en cada cambio. Un `PUT` con una versión vieja responde 409 `CONCURRENT_MODIFICATION`. | Bloqueo optimista de ADR-001, sección 4: dos administradores no pisan el cambio del otro sin saberlo. |
| Nombre | Obligatorio, sin espacios al inicio ni al final, hasta 100 caracteres (`SiteNameValue`); si no, 400 `SITE_NAME_INVALID`. Único en la organización sin distinguir mayúsculas; si se repite, 409 `SITE_NAME_TAKEN`. | Regla nueva aprobada por el responsable: dos sedes con el mismo nombre se confunden en los selectores e informes. |
| Sede ajena | Una sede que no existe o que es de otra organización responde 404 `RESOURCE_NOT_FOUND`. | No revela datos de otra organización. |
| Auditoría | `organization.create-site` (nombre nuevo) y `organization.rename-site` (nombre anterior y nuevo) en `audit.audit_log`, con el actor de la sesión, en la misma transacción. Renombrar con el mismo nombre no cambia nada ni audita. | Trazabilidad de `NFR-SEC-004`. |
| Estado | `status` solo admite `ACTIVE`. Inhabilitar una sede queda para más adelante. | No está en el criterio. |
| Sedes en la sesión | La respuesta de ingreso y de sesión sigue trayendo solo los roles; las sedes que ve el usuario llegan con `FR-ORG-002` (selector de sede activa). | Este cambio no toca `access` salvo el filtro. Se corrigen las notas que decían que llegaban con `FR-ORG-003`. |

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama local `feat/FR-ORG-003-backend` desde `main` (`0d7cf92`).
3. [x] Escribir primero las pruebas y comprobar que fallan.
4. [x] `RequesterValue` con los roles, `AccessDeniedException`, el traslado de `RoleAssignmentValue` y `RoleScope` a `model.shared`, `Requesters` y el cambio de `SessionWebFilter`.
5. [x] Migración `V6__create_site.sql`, modelo `Site`, `SiteNameValue`, excepciones y `SiteRepository`.
6. [x] Casos de uso `ListSitesUseCase`, `CreateSiteUseCase` y `RenameSiteUseCase`, con idempotencia y auditoría.
7. [x] `SiteR2dbcAdapter`, `OrganizationRouterRest`, `OrganizationHandler` y sus DTO, y `RequestHeaders` para leer la `Idempotency-Key`.
8. [x] Pruebas de integración `SiteManagementTests` contra PostgreSQL.
9. [x] Agregar los códigos nuevos a `ApiErrorCode` del frontend, porque su prueba exige la misma lista que OpenAPI.
10. [x] Actualizar OpenAPI, la ficha (y la nota de `FR-ACC-001`), ADR-009 (sección 7), MODELO-LOGICO, PROJECT_RULES, el glosario, la guía senior (tema 2.9) y el README del backend.
11. [x] Ejecutar `./gradlew clean build` completo.

## Diseño

```text
backend/applications/app-service/src/main/resources/db/migration/V6__create_site.sql
                                                 organization.site + índice único site_name_uk
domain/model/.../model/shared/
├── value/RequesterValue.java                    userId, organizationId, roles; requireOrganizationRole()
├── value/RoleAssignmentValue.java               viene de model.access.value; + constante ADMINISTRATOR
├── enums/RoleScope.java                         viene de model.access.enums
└── exception/AccessDeniedException.java         ACCESS_DENIED (403)
domain/model/.../model/organization/
├── entity/Site.java                             create(), rename(name, readVersion)
├── enums/SiteStatus.java                        ACTIVE
├── value/SiteNameValue.java                     sin espacios alrededor, hasta 100, sameAs()
├── exception/                                   SiteNameInvalid, SiteNameTaken, SiteNotFound
└── gateways/repository/SiteRepository.java
domain/usecase/.../usecase/organization/
├── listsites/ListSitesUseCase.java              + Query; cada caso de uso declara REQUIRED_ROLE
├── createsite/CreateSiteUseCase.java            + Command y Result; idempotencia y auditoría
└── renamesite/RenameSiteUseCase.java            + Command; versión y auditoría
infrastructure/driven-adapters/r2dbc-postgresql/.../organization/SiteR2dbcAdapter.java
infrastructure/entry-points/reactive-web/.../entrypoint/api/
├── access/SessionWebFilter.java                 + deja el RequesterValue
├── shared/Requesters.java                       keep, current, require
├── shared/RequestHeaders.java                   encabezado UUID obligatorio
└── organization/OrganizationRouterRest.java, OrganizationHandler.java, request/, response/
```

## Criterio de aceptación → pruebas

| Criterio o regla | Pruebas |
|---|---|
| Solo el Administrador crea sedes; otro rol recibe 403 `ACCESS_DENIED` y no se guarda nada | `SiteManagementTests.otherRoleIsRejected`, `CreateSiteUseCaseTests.otherRoleIsDenied`, `OrganizationHandlerTests.otherRoleGetsForbidden` |
| Solo el Administrador edita sedes | `SiteManagementTests.otherRoleIsRejected`, `RenameSiteUseCaseTests.otherRoleIsDenied`, `OrganizationHandlerTests.otherRoleGetsForbidden` |
| Solo el Administrador lista las sedes | `SiteManagementTests.otherRoleIsRejected`, `ListSitesUseCaseTests.otherRoleIsDenied` |
| El Administrador crea, lista y renombra; cada cambio se audita con su actor | `SiteManagementTests.administratorManagesSites`, `CreateSiteUseCaseTests.administratorCreatesSite`, `RenameSiteUseCaseTests.administratorRenamesSite`, `ListSitesUseCaseTests.administratorReadsSites` |
| El filtro pasa los roles de la sesión sin interpretarlos; el caso de uso exige el rol `ADMINISTRATOR` de organización (el mismo rol de una sede no basta) | `SessionWebFilterTests.sessionLeavesRequesterWithItsRoles`, `RequesterValueTests.tellsTheRolesOfTheOrganization`, `RequesterValueTests.requesterWithTheRolePasses`, `RequesterValueTests.requesterWithoutTheRoleIsDenied`, `RequestersTests` |
| Nombre obligatorio, sin espacios alrededor, hasta 100 caracteres | `SiteNameValueTests`, `CreateSiteUseCaseTests.invalidNameSavesNothing`, `RenameSiteUseCaseTests.invalidOrTakenNameSavesNothing`, `SiteManagementTests.retryAndRepeatedName` |
| Nombre único en la organización sin distinguir mayúsculas; otra organización puede repetirlo | `SiteManagementTests.retryAndRepeatedName`, `SiteManagementTests.otherViolationIsNotTakenName`, `CreateSiteUseCaseTests.takenNameSavesNothing`, `CreateSiteUseCaseTests.sameNameInOtherOrganization`, `RenameSiteUseCaseTests.ownNameWithOtherCapitalLetters` |
| Un reintento con la misma clave da la misma sede | `SiteManagementTests.retryAndRepeatedName`, `CreateSiteUseCaseTests.retryCreatesOneSite` |
| Una versión vieja es 409 `CONCURRENT_MODIFICATION`; una sede ajena o inexistente, 404 | `SiteManagementTests.oldVersionAndForeignSite`, `RenameSiteUseCaseTests.oldVersionIsRejected`, `RenameSiteUseCaseTests.siteOutsideOrganizationIsNotFound`, `OrganizationHandlerTests.brokenRulesAnswerTheirCodes` |
| El mismo nombre no cambia nada ni audita | `RenameSiteUseCaseTests.sameNameChangesNothing` |
| Un fallo a mitad deshace la sede, la auditoría y la clave | `SiteManagementTests.failureInTheMiddleSavesNothing` |
| Solicitudes mal formadas: sin clave, sin cuerpo, sin versión o con un id que no es UUID | `OrganizationHandlerTests.createNeedsKey`, `createNeedsBody`, `renameNeedsVersion`, `renameNeedsUuid` |
| Códigos y textos en español, iguales en OpenAPI y en el frontend | `ErrorCodeTests`, `ApiErrorHandlerTests`, `AccessDeniedExceptionTests`, `SiteExceptionsTests`, `api-error-code.model.spec.ts`, `api-error-contract.spec.ts` |

## Comandos y resultados

- Antes de implementar, `./gradlew build`: `:model:compileTestJava` falló porque `RequesterValue` y `AccessDeniedException` aún no existían, como se esperaba. Las pruebas de los casos de uso de sedes se escribieron justo después de su código, no antes.
- `./gradlew clean build` (Java 25): correcto. 784 pruebas (`app-service` 272, `model` 283, `usecase` 97, `reactive-web` 92, `password-token` 26, `password-hasher` 7, `mail-log` 4, `request-fingerprint` 3), cobertura agregada de líneas 100 % (1077/1077) y de ramas 100 % (347/347).
- Revisión del 2026-12-18 (los roles van en el solicitante): primero se cambió `RequesterValueTests` y `:model:compileTestJava` falló porque `RequesterValue` aún no tenía roles ni `requireOrganizationRole`. Después, `./gradlew clean build`: correcto. 784 pruebas (`app-service` 272, `model` 284, `usecase` 97, `reactive-web` 91, `password-token` 26, `password-hasher` 7, `mail-log` 4, `request-fingerprint` 3), cobertura de líneas 100 % (1078/1078) y de ramas 100 % (349/349).
- Frontend, por el cambio en `ApiErrorCode`: `npx jest` de `api-error-code.model.spec.ts` y `api-error-contract.spec.ts` (5 pruebas, correctas), `prettier --check` y `cspell` del archivo cambiado, correctos. No se corrió `npm run verify` completo porque solo cambió la lista de códigos.

## Pendientes y riesgos

- **Frontend de `FR-ORG-003`.** Pantalla de sedes con opciones ocultas sin permiso.
- **Inhabilitar sedes.** Aprobado para más adelante; hoy `status` solo admite `ACTIVE`.
- **Sedes en la sesión.** La respuesta de ingreso y de sesión no trae sedes; llegan con `FR-ORG-002`.
- **Encabezado antes que el permiso.** Al crear, una `Idempotency-Key` ausente o inválida responde 400 antes de revisar el rol, porque se lee en el handler. No revela nada.
- **Permisos del catálogo y por sede.** El solicitante trae los roles; los permisos del catálogo y las comprobaciones por sede son de `FR-ACC-007`.
- **Notas antiguas.** Los planes ya ejecutados de `FR-ACC-001` y `FR-ACC-009` siguen diciendo que las sedes llegan con `FR-ORG-003`; son registros históricos y no se cambiaron.

## Commit sugerido

```
git commit -m "feat(FR-ORG-003): add admin-only site management"
```
