# Plan — FR-ORG-002 · Separación de datos por sede

**Requisito:** [FR-ORG-002](../requisitos/01-acceso-sedes.md#fr-org-002--separación-de-datos-por-sede)  
**Parte:** backend  
**Fecha:** 2026-12-19  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Operaciones, inventarios y cuentas quedan en su sede y no se mezclan.

Parte backend: todo registro lleva sede y se filtra por ella. Pruebas: aislamiento entre dos sedes.

## Dependencias

- [FR-ORG-003](../requisitos/01-acceso-sedes.md#fr-org-003--crear-y-editar-sedes), backend: hecho. Existen la tabla `organization.site`, `SiteRepository` y el solicitante (`RequesterValue`) con los roles de la sesión ([ADR-009, sección 7](../adr/ADR-009-autenticacion-y-sesion.md#7-quién-pide-en-cada-solicitud-fr-org-003)).
- Todavía no existe ningún registro por sede (ventas, inventario, cuentas). Para demostrar el aislamiento se adelanta lo básico de [FR-ORG-001](../requisitos/01-acceso-sedes.md#fr-org-001--almacenamientos-y-capacidad).

## Decisiones aprobadas (responsable, 2026-12-19)

El responsable eligió los almacenamientos en la tarjeta de opciones y aprobó el plan.

| Tema | Decisión | Motivo |
|---|---|---|
| Proceso que evidencia la separación | Almacenamientos por sede: crear, listar, consultar y editar almacenamientos (nombre, unidad y capacidad) en la sede activa. Las validaciones de capacidad contra existencias y la unidad compatible siguen en `FR-ORG-001`. | Ya existe el módulo `organization`, solo lo gestiona el Administrador y cada sede muestra datos distintos. Con las cuentas de caja las dos sedes mostrarían los mismos nombres. |
| Sede activa | Cada solicitud sobre datos de una sede envía el encabezado `X-Site-Id` ([ADR-011](../adr/ADR-011-sede-activa.md)). | Varias pestañas pueden trabajar en sedes distintas; la sesión no cambia al elegir sede. |
| Quién valida la sede | El caso de uso de cada registro por sede llama a `FindSiteUseCase` de `organization`, que exige que la sede exista, sea de la organización y la vea el solicitante (hoy toda sede está activa). Si no, 404 `RESOURCE_NOT_FOUND`. Sin el encabezado, 400 `ACTIVE_SITE_REQUIRED`; con un valor que no es UUID, 400 `INVALID_REQUEST`. | Los demás módulos usan el caso de uso de `organization`, que es su API pública; no hace falta otro filtro ni una consulta en las solicitudes que no son de una sede. |
| Sedes que ve un usuario | `RequesterValue.canSee(siteId)`: un rol de organización (hoy solo el Administrador) ve todas las sedes de su organización, incluidas las futuras; un rol de sede ve solo esa sede. | SPEC: el Administrador abarca toda la organización y los demás roles se asignan por sede. La asignación llega con `FR-ACC-006`. |
| Sedes en la sesión | El ingreso y `GET /auth/session` agregan `sites: [{ id, name }]`, las sedes activas que ve el usuario, por nombre (`ListVisibleSitesUseCase`). | El frontend arma el selector de sede activa con esa lista. |
| Almacenamiento | Tabla `organization.storage_location` con organización, sede, nombre, unidad `KG`, capacidad, estado `ACTIVE` y versión. `POST /api/v1/storage-locations` (con `Idempotency-Key`), `GET /api/v1/storage-locations` y `GET /api/v1/storage-locations/{storageLocationId}`, siempre de la sede activa. Solo el Administrador (403 `ACCESS_DENIED`). Crear se audita (`organization.create-storage-location`). | Solo el Administrador crea y edita almacenamientos (SPEC). Los permisos del catálogo llegan con `FR-ACC-007`. |
| Nombre y capacidad | Nombre obligatorio, sin espacios alrededor y de hasta 100 caracteres (400 `STORAGE_LOCATION_NAME_INVALID`). Capacidad en kg mayor que 0, con hasta 3 decimales y hasta 999999999.999, como cadena decimal (400 `STORAGE_CAPACITY_INVALID`). | Mismas reglas de forma que el nombre de la sede. El nombre único por sede no está en SPEC y queda como pregunta para `FR-ORG-001`. |
| Editar almacenamiento (2026-12-19, después de aprobar el plan) | `PUT /api/v1/storage-locations/{storageLocationId}` cambia nombre y capacidad con la versión leída (409 `CONCURRENT_MODIFICATION` si cambió), audita solo los campos que cambiaron (`organization.update-storage-location`) y desde otra sede responde 404 sin cambiar nada. La regla de no bajar la capacidad por debajo del inventario sigue en `FR-ORG-001`. | El responsable lo pidió en la tarjeta de opciones: crear sin poder editar dejaba incompleto el ejemplo, y la advertencia por capacidad ([FR-INV-007](../requisitos/04-inventario-produccion.md#fr-inv-007--advertencia-por-capacidad)) necesitará actualizar la capacidad. |
| Nombre del caso de uso que comprueba la sede (2026-12-19) | `FindSiteUseCase` y `FindSiteQuery`, en el paquete `findsite` (antes `FindActiveSiteUseCase`). | "Active" se confundía con el estado `ACTIVE` de la sede; el caso de uso busca la sede de la solicitud y comprueba que el usuario pueda trabajar en ella. |
| Unidad al crear (2026-12-19) | `POST /storage-locations` exige `inventoryUnit`, con el código exacto de una unidad permitida; hoy solo `KG` (SPEC: Hielos G&M mide en kg). Si falta o es otra, 400 `STORAGE_UNIT_INVALID` ("Elige la unidad del almacenamiento: kg."). La unidad no se edita con `PUT`: cambiarla con inventario guardado rompería la compatibilidad, que se decide con `FR-ORG-001`. | El responsable pidió definir la unidad al crear: SPEC dice que cada almacenamiento tiene su tipo de unidad. |
| Aislamiento | Toda consulta de almacenamientos filtra por organización y sede. Un almacenamiento de otra sede responde 404, igual que uno inexistente. | No revela datos de otra sede. |

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama local `feat/FR-ORG-002-backend` desde `main` (`68c3950`).
3. [x] Escribir primero las pruebas y comprobar que fallan.
4. [x] `RequesterValue.canSee`, `ActiveSiteRequiredException` y los códigos nuevos de `ErrorCode`.
5. [x] `FindSiteUseCase` y `ListVisibleSitesUseCase`.
6. [x] Migración `V7__create_storage_location.sql`, modelo `StorageLocation` con sus valores, excepciones y `StorageLocationRepository`.
7. [x] Casos de uso `CreateStorageLocationUseCase`, `ListStorageLocationsUseCase` y `FindStorageLocationUseCase`.
8. [x] `StorageLocationR2dbcAdapter`, rutas y handler, `ActiveSites` para leer `X-Site-Id`, y `sites` en las respuestas de ingreso y sesión.
9. [x] Pruebas de integración `SiteIsolationTests` contra PostgreSQL.
10. [x] Agregar los códigos nuevos a `ApiErrorCode` del frontend.
11. [x] Actualizar OpenAPI, ADR-011 (nuevo), ADR-009, PROJECT_RULES, la ficha de `FR-ORG-002` y la nota de `FR-ORG-001`, MODELO-LOGICO, el glosario, la guía senior y el README del backend.
12. [x] Ejecutar `./gradlew clean build` completo.
13. [x] Editar almacenamiento: `StorageLocation.change`, `StorageLocationRepository.update`, `UpdateStorageLocationUseCase`, `PUT /storage-locations/{storageLocationId}` con `StorageLocationUpdateRequest`, sus pruebas (primero en rojo), OpenAPI y documentos, y de nuevo `./gradlew clean build`.

## Diseño

```text
backend/applications/app-service/src/main/resources/db/migration/V7__create_storage_location.sql
                                                 organization.storage_location + índice (organization_id, site_id)
domain/model/.../model/shared/
├── value/RequesterValue.java                    + canSee(siteId)
├── enums/ErrorCode.java                         + ACTIVE_SITE_REQUIRED, STORAGE_LOCATION_NAME_INVALID, STORAGE_CAPACITY_INVALID, STORAGE_UNIT_INVALID
└── exception/ActiveSiteRequiredException.java   ACTIVE_SITE_REQUIRED (400)
domain/model/.../model/organization/
├── entity/StorageLocation.java                  create(...), change(name, capacity, readVersion), sameData(...)
├── enums/InventoryUnit.java, StorageLocationStatus.java   InventoryUnit.parse(code)
├── value/StorageLocationNameValue.java          sin espacios alrededor, hasta 100
├── value/StorageCapacityValue.java              > 0, hasta 3 decimales, hasta 999999999.999; parse()
├── exception/                                   StorageLocationNameInvalid, StorageCapacityInvalid, StorageUnitInvalid, StorageLocationNotFound
└── gateways/repository/StorageLocationRepository.java   findBySite, findInSite, create, update
domain/usecase/.../usecase/organization/
├── findsite/FindSiteUseCase.java                + Query; la usan los casos de uso por sede de cualquier módulo
├── listvisiblesites/ListVisibleSitesUseCase.java + Query; sedes de la sesión
├── createstoragelocation/                       Command, Result y UseCase; idempotencia y auditoría
├── liststoragelocations/                        Query y UseCase
├── findstoragelocation/                         Query y UseCase
└── updatestoragelocation/                       Command y UseCase; versión leída y auditoría de lo que cambió
infrastructure/driven-adapters/r2dbc-postgresql/.../organization/StorageLocationR2dbcAdapter.java
infrastructure/entry-points/reactive-web/.../entrypoint/api/
├── shared/ActiveSites.java                      lee X-Site-Id (null si falta; 400 si no es UUID)
├── shared/ApiErrorHandler.java                  textos de los tres códigos nuevos
├── access/AccessHandler.java                    sites en el ingreso y en la sesión
├── access/response/SignInResponse.java          + SiteData; CurrentSessionResponse también
└── organization/OrganizationRouterRest.java, OrganizationHandler.java, request/, response/
frontend/src/app/shared/model/api-error-code.model.ts   + los tres códigos nuevos
```

## Criterio de aceptación → pruebas

| Criterio o regla | Pruebas |
|---|---|
| Lo creado en una sede se lista y se lee solo en esa sede; desde otra sede responde 404 (aislamiento entre dos sedes) | `SiteIsolationTests.isolationBetweenTwoSites`, `ListStorageLocationsUseCaseTests.eachSiteListsItsOwn`, `ListStorageLocationsUseCaseTests.emptySiteListsNone`, `FindStorageLocationUseCaseTests.notFoundFromOtherSite`, `OrganizationHandlerTests.findStorageLocationFromActiveSite` |
| Todo registro lleva su sede y la de la solicitud | `SiteIsolationTests.isolationBetweenTwoSites` (fila con `site_id` y auditoría), `CreateStorageLocationUseCaseTests.administratorCreatesInActiveSite`, `StorageLocationTests` |
| Sin sede activa, 400 `ACTIVE_SITE_REQUIRED`; con un valor que no es UUID, 400 `INVALID_REQUEST`; con una sede ajena o inexistente, 404; no se guarda nada | `SiteIsolationTests.activeSiteIsChecked`, `FindSiteUseCaseTests.missingSiteIsRequired`, `FindSiteUseCaseTests.foreignOrMissingSiteIsNotFound`, `CreateStorageLocationUseCaseTests.needsActiveSiteOfTheOrganization`, `OrganizationHandlerTests.withoutHeaderAnswersActiveSiteRequired`, `OrganizationHandlerTests.malformedHeaderIsInvalid`, `ActiveSiteRequiredExceptionTests` |
| El Administrador ve todas las sedes, incluidas las futuras; un rol de sede, solo la suya | `RequesterValueTests.organizationRoleSeesEverySite`, `RequesterValueTests.siteRoleSeesOnlyItsSite`, `FindSiteUseCaseTests.administratorWorksInAnySite`, `FindSiteUseCaseTests.siteRoleWorksOnlyInItsSite`, `ListVisibleSitesUseCaseTests` |
| El ingreso y la sesión traen las sedes que ve el usuario, por nombre | `SiteIsolationTests.sessionListsVisibleSites`, `AccessHandlerTests.signInAnswersSessionCookie`, `AccessHandlerTests.currentSessionAnswersData` |
| Solo el Administrador crea, lista y ve almacenamientos; otro rol recibe 403 antes de revisar la sede | `SiteIsolationTests.otherRoleIsDenied`, `CreateStorageLocationUseCaseTests.otherRoleIsDenied`, `ListStorageLocationsUseCaseTests.deniedOrWrongSite`, `FindStorageLocationUseCaseTests.deniedOrWithoutSite` |
| Nombre y capacidad válidos; si no, sus códigos y no se guarda nada | `StorageLocationNameValueTests`, `StorageCapacityValueTests`, `StorageLocationExceptionsTests`, `CreateStorageLocationUseCaseTests.invalidDataSavesNothing`, `OrganizationHandlerTests.storageRulesAnswerTheirCodes`, `SiteIsolationTests.activeSiteIsChecked` |
| Editar nombre y capacidad solo desde la sede del almacenamiento, con la versión leída; desde otra sede 404 sin cambios; versión vieja 409; la auditoría guarda solo lo que cambió; los mismos datos no cambian nada | `SiteIsolationTests.editOnlyFromItsSite`, `UpdateStorageLocationUseCaseTests` (`administratorEditsFromItsSite`, `auditKeepsOnlyChangedFields`, `otherSiteIsNotFound`, `sameDataChangesNothing`, `oldVersionIsRejected`, `rulesBeforeSaving`), `StorageLocationTests`, `OrganizationHandlerTests.updateStorageLocationAnswersSaved`, `OrganizationHandlerTests.updateStorageLocationErrors` |
| Un reintento con la misma clave da el mismo almacenamiento | `SiteIsolationTests.retryCreatesOne`, `CreateStorageLocationUseCaseTests.retryCreatesOne` |
| Solicitudes mal formadas: sin clave, sin cuerpo o con un id que no es UUID | `OrganizationHandlerTests.createStorageLocationNeedsKeyAndBody`, `OrganizationHandlerTests.findStorageLocationNeedsUuid`, `OrganizationHandlerTests.updateStorageLocationNeedsVersion`, `OrganizationHandlerTests.updateStorageLocationNeedsUuid` |
| La unidad se elige al crear; sin ella o con una no permitida, 400 `STORAGE_UNIT_INVALID` y no se guarda nada | `InventoryUnitTests`, `StorageLocationExceptionsTests.invalidUnit`, `CreateStorageLocationUseCaseTests.invalidUnitSavesNothing`, `OrganizationHandlerTests.storageRulesAnswerTheirCodes`, `SiteIsolationTests.activeSiteIsChecked` |
| Códigos iguales en el backend, OpenAPI y el frontend | `ErrorCodeTests`, `api-error-code.model.spec.ts`, `api-error-contract.spec.ts` |

## Comandos y resultados

- Antes de implementar, `./gradlew :model:compileTestJava :usecase:compileTestJava`: falló porque `StorageLocation`, `ActiveSiteRequiredException`, `FindSiteUseCase` y los demás tipos nuevos aún no existían, como se esperaba. Las pruebas de los handlers y de integración se escribieron justo después del código de dominio, antes de las rutas.
- Primer `./gradlew clean build`: todas las pruebas pasaron, pero `checkstyleTest` rechazó dos líneas de más de 120 caracteres en las pruebas nuevas; se partieron. La cobertura de ramas quedó en 99,5 % porque `FindSiteUseCase` y `ListVisibleSitesUseCase` filtraban por estado `ACTIVE`, que hoy es el único: se quitó ese filtro, que llegará con inhabilitar sedes.
- `./gradlew clean build` final (Java 25, PostgreSQL 18 con Testcontainers): correcto. 847 pruebas (`model` 312, `app-service` 277, `usecase` 119, `reactive-web` 99, `password-token` 26, `password-hasher` 7, `mail-log` 4, `request-fingerprint` 3), cobertura agregada de líneas 100 % (1277/1277) y de ramas 100 % (407/407).
- Editar almacenamiento: antes de implementar, `./gradlew :model:compileTestJava :usecase:compileTestJava` falló porque `StorageLocation.change`, `StorageLocationRepository.update` y `UpdateStorageLocationUseCase` aún no existían. Un primer `./gradlew :model:test :usecase:test` falló porque la auditoría incluía un campo sin cambio; ahora guarda solo lo que cambió. El primer `./gradlew clean build` rechazó una línea de más de 120 caracteres en `UpdateStorageLocationUseCaseTests`; se partió.
- `./gradlew clean build` final con editar almacenamiento: correcto. 862 pruebas (`model` 313, `app-service` 278, `usecase` 126, `reactive-web` 105, `password-token` 26, `password-hasher` 7, `mail-log` 4, `request-fingerprint` 3), cobertura agregada de líneas y ramas 100 %.
- Unidad al crear: antes de implementar, `./gradlew :model:compileTestJava :usecase:compileTestJava` falló porque `StorageUnitInvalidException`, `InventoryUnit.parse` y el nuevo `StorageLocation.create` aún no existían, y `api-error-code.model.spec.ts` falló sin `STORAGE_UNIT_INVALID`. Un `./gradlew clean build` intermedio falló en las pruebas con PostgreSQL porque Docker se detuvo en el contenedor; al reiniciarlo pasaron.
- `./gradlew clean build` final con la unidad al crear: correcto. 876 pruebas (`model` 322, `app-service` 278, `usecase` 131, `reactive-web` 105, `password-token` 26, `password-hasher` 7, `mail-log` 4, `request-fingerprint` 3), cobertura agregada de líneas y ramas 100 %. Frontend: `npx jest src/app/shared` (196 pruebas) y `prettier --check`, correctos.
- Frontend, por el cambio en `ApiErrorCode`: `npx jest` de `api-error-code.model.spec.ts` y `api-error-contract.spec.ts` (5 pruebas, correctas), `prettier --check` y `cspell` de los archivos cambiados, correctos. No se corrió `npm run verify` completo porque solo cambió la lista de códigos.

## Pendientes y riesgos

- **Frontend de `FR-ORG-002`.** Selector de sede activa con las `sites` de la sesión, que agregue `X-Site-Id` en las rutas por sede, y pantalla mínima de almacenamientos si se quiere ver el aislamiento en la interfaz.
- **Resto de `FR-ORG-001`.** Inhabilitar almacenamientos, unidad compatible, no reducir la capacidad por debajo de lo almacenado y la advertencia con opción de actualizar la capacidad ([FR-INV-007](../requisitos/04-inventario-produccion.md#fr-inv-007--advertencia-por-capacidad)).
- **Pregunta abierta: nombre único del almacenamiento.** SPEC no dice si dos almacenamientos de la misma sede pueden llamarse igual; hoy se permite. Se decide con `FR-ORG-001`.
- **Leer almacenamientos con otros roles.** SPEC solo reserva al Administrador crear y editar almacenamientos. Listar y ver uno hoy también es solo del Administrador porque aún no hay otros roles ni permisos; con `FR-ACC-007` se abrirá a quien tenga en esa sede un permiso que los necesite (por ejemplo `PRODUCTION_MANAGE` o `INVENTORY_MANAGE`). Qué permisos exactos lo habilitan se decide con el responsable.
- **Roles de sede.** `canSee` ya distingue roles de sede, pero hoy solo se prueban con datos preparados en la base; las asignaciones llegan con `FR-ACC-006` y los permisos por sede con `FR-ACC-007`.
- **Sedes inhabilitadas.** Hoy toda sede está activa; cuando llegue inhabilitarlas, `FindSiteUseCase` y `ListVisibleSitesUseCase` deben excluirlas.
- **Informes consolidados.** Elegir varias sedes a la vez (`siteIds`) se decide con `FR-REP-002`.
- **Entorno de esta ejecución.** El build se corrió en Linux con Java 25 y Docker; no se corrió en Windows.

## Commit sugerido

```
git commit -m "feat(FR-ORG-002): isolate site data by active site and manage storage locations"
```
