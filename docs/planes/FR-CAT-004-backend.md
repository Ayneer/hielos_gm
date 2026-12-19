# Plan — FR-CAT-004 · Unidades de medida

**Requisito:** [FR-CAT-004](../requisitos/02-catalogo-clientes.md#fr-cat-004--unidades-de-medida)  
**Parte:** backend  
**Fecha:** 2026-12-19  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

El Administrador crea, edita e inhabilita las unidades de medida de la organización, cada una con nombre y símbolo únicos en la organización sin distinguir mayúsculas. Almacenamientos, productos e insumos usan una unidad activa del catálogo; una unidad inhabilitada no se ofrece para registros nuevos y los existentes la conservan. Una unidad que ningún registro usa se elimina; una en uso no se elimina. La unidad de un almacenamiento se cambia por otra activa mientras no tenga producto asignado. Dos unidades son compatibles solo si son la misma.

Parte backend: catálogo de unidades por organización, editado con versión y auditado; los almacenamientos pasan del código `KG` a una unidad del catálogo y la migración convierte los existentes. Pruebas: nombre y símbolo repetidos, unidad inhabilitada al crear o editar un almacenamiento, eliminar una unidad en uso y sin uso, y permiso.

## Dependencias

- [FR-ORG-002](../requisitos/01-acceso-sedes.md#fr-org-002--separación-de-datos-por-sede), backend: hecho. Existen `organization.storage_location`, sus casos de uso y sus rutas.
- Propuesta de unidades de medida, aprobada por el responsable (2026-12-19): ningún dato del negocio queda en el código; cada organización configura sus unidades.

## Decisiones aprobadas (responsable, 2026-12-19)

| Tema | Decisión | Motivo |
|---|---|---|
| Alcance | Solo backend; se integra junto con el frontend de `FR-CAT-004`. Este cambio no toca la pantalla de almacenamientos del frontend. | El responsable eligió esta opción en la tarjeta: los dos PR se integran juntos. |
| Quién | Solo el Administrador (403 `ACCESS_DENIED` para otro rol). | Igual que sedes y almacenamientos; con `FR-ACC-007` se abre a permisos. |
| Datos | Nombre obligatorio, sin espacios alrededor y de hasta 50 caracteres (`MEASUREMENT_UNIT_NAME_INVALID`); símbolo obligatorio de hasta 10 (`MEASUREMENT_UNIT_SYMBOL_INVALID`); estado `ACTIVE` o `INACTIVE`; versión. Nombre y símbolo únicos en la organización sin distinguir mayúsculas (409 `MEASUREMENT_UNIT_NAME_TAKEN`, `MEASUREMENT_UNIT_SYMBOL_TAKEN`). | Propuesta aprobada. |
| Rutas | `GET/POST /api/v1/measurement-units` y `GET/PUT/DELETE /api/v1/measurement-units/{measurementUnitId}`. Crear lleva `Idempotency-Key`; inhabilitar y habilitar se hacen con `status` en el `PUT`. Una unidad de otra organización o inexistente responde 404 `RESOURCE_NOT_FOUND`. | Propuesta aprobada; "no encontrada" usa el código existente. |
| Eliminar (pedido del responsable después del plan) | `DELETE` elimina la unidad si ningún almacenamiento la usa (204, auditado como `catalog.delete-measurement-unit`); si está en uso, 409 `MEASUREMENT_UNIT_IN_USE` y no cambia nada. | "Agrega la ruta de eliminar una unidad, siempre y cuando no esté siendo usada por un almacenamiento". |
| Cambiar la unidad de un almacenamiento | `PUT /storage-locations/{id}` exige `unitId`. Solo se cambia a una unidad activa de la organización; conservar la actual se permite aunque esté inhabilitada. La regla "mientras no tenga producto asignado" se agrega con `FR-ORG-001`, cuando exista inventario. | Consecuencia del pedido anterior, aprobada por el responsable. |
| Sin ciclo entre módulos | `organization` usa los casos de uso de `catalog`. Para saber si una unidad está en uso, `catalog` declara el puerto `MeasurementUnitUsageService` y `ModuleBridgesConfig` lo implementa con `CountStorageLocationsByUnitUseCase` de `organization` ([ADR-004, sección 3](../adr/ADR-004-estructura-scaffold-backend.md#3-capas)). | `moduleCycles` de ArchUnit rechaza el ciclo. |
| Concurrencia | Asignar una unidad la lee con `SELECT ... FOR SHARE`; eliminarla, con `SELECT ... FOR UPDATE`. Editar usa la versión leída (409 `CONCURRENT_MODIFICATION`). | Una eliminación y una asignación a la vez no dejan un almacenamiento con una unidad borrada. |
| Migración | `V8__create_measurement_unit.sql` crea `catalog.measurement_unit`, crea "Kilogramo (kg)" para cada organización con almacenamientos, cambia `inventory_unit` por `unit_id` y borra la columna vieja. El código no siembra unidades. | Propuesta aprobada. |
| Respuesta del almacenamiento | `unit: { id, name, symbol }` en lugar de `inventoryUnit`. | El frontend muestra el símbolo sin otra consulta. |

## Tareas

1. [x] Registrar este plan con la aprobación del responsable.
2. [x] Crear la rama local `feat/FR-CAT-004-backend` desde `main` (`6f3c317`) y aplicar el parche de documentos aprobado.
3. [x] Escribir primero las pruebas del modelo, los casos de uso, el handler y el frontend (`ApiErrorCode`) y comprobar que fallan.
4. [x] Modelo `catalog`: `MeasurementUnit`, sus valores, estado, excepciones, `MeasurementUnitRepository` y `MeasurementUnitUsageService`; los cinco códigos nuevos de `ErrorCode`.
5. [x] Casos de uso `Create`, `List`, `Find`, `Reserve`, `Update` y `DeleteMeasurementUnitUseCase`; `RecordAuditCommand.forDeletedRecord`.
6. [x] `StorageLocation` con `unitId` en lugar de `InventoryUnit`; casos de uso de almacenamientos con la unidad del catálogo; `CountStorageLocationsByUnitUseCase`.
7. [x] Migración `V8`, `MeasurementUnitR2dbcAdapter`, cambios de `StorageLocationR2dbcAdapter`, `CatalogRouterRest`, `CatalogHandler`, textos de `ApiErrorHandler` y `ModuleBridgesConfig`.
8. [x] Pruebas de integración `MeasurementUnitManagementTests` y ajuste de `SiteIsolationTests`.
9. [x] Documentos: OpenAPI, SPEC, MODELO-DOMINIO, MODELO-LOGICO, fichas de `FR-CAT-004` y `FR-ORG-001`, ADR-004, glosario, guía senior y README del backend.
10. [x] Ejecutar `./gradlew clean build` completo.

## Diseño

```text
applications/app-service/src/main/resources/db/migration/V8__create_measurement_unit.sql
applications/app-service/src/main/java/co/hielosgm/config/ModuleBridgesConfig.java   MeasurementUnitUsageService
domain/model/.../model/catalog/
├── entity/MeasurementUnit.java                 create, change, sameData, isActive
├── enums/MeasurementUnitStatus.java            ACTIVE, INACTIVE
├── value/MeasurementUnitNameValue.java, MeasurementUnitSymbolValue.java
├── exception/                                  NameInvalid, SymbolInvalid, NameTaken, SymbolTaken, NotFound, InUse
└── gateways/repository/MeasurementUnitRepository.java, gateways/service/MeasurementUnitUsageService.java
domain/model/.../model/organization/            StorageLocation.unitId; StorageLocationRepository.countByUnit; sin InventoryUnit
domain/usecase/.../usecase/catalog/             create/list/find/reserve/update/deletemeasurementunit
domain/usecase/.../usecase/organization/        countstoragelocationsbyunit; storage locations con la unidad del catálogo
infrastructure/driven-adapters/r2dbc-postgresql/.../catalog/MeasurementUnitR2dbcAdapter.java
infrastructure/entry-points/reactive-web/.../catalog/   CatalogRouterRest, CatalogHandler, request/, response/
frontend/src/app/shared/model/api-error-code.model.ts   + los cinco códigos nuevos
```

## Criterio de aceptación → pruebas

| Criterio o regla | Pruebas |
|---|---|
| El Administrador crea, lista, lee, edita, inhabilita y habilita unidades, con versión y auditoría | `MeasurementUnitManagementTests.administratorManagesUnits`, `CreateMeasurementUnitUseCaseTests.administratorCreatesUnit`, `UpdateMeasurementUnitUseCaseTests` (`administratorEditsUnit`, `disableAndEnable`, `sameDataChangesNothing`, `oldVersionIsRejected`), `ListMeasurementUnitsUseCaseTests`, `FindMeasurementUnitUseCaseTests`, `CatalogHandlerTests`, `MeasurementUnitTests` |
| Nombre y símbolo válidos y únicos sin distinguir mayúsculas | `MeasurementUnitManagementTests.namesAndSymbolsAreUnique`, `MeasurementUnitManagementTests.otherViolationIsNotTakenUnit`, `CreateMeasurementUnitUseCaseTests` (`repeatedNameOrSymbol`, `invalidDataSavesNothing`), `UpdateMeasurementUnitUseCaseTests.rulesBeforeSaving`, `MeasurementUnitNameValueTests`, `MeasurementUnitSymbolValueTests`, `MeasurementUnitExceptionsTests`, `CatalogHandlerTests.brokenRulesAnswerTheirCodes` |
| Un almacenamiento usa solo una unidad activa de su organización, al crear y al cambiarla; uno que ya la tiene la conserva aunque se inhabilite | `MeasurementUnitManagementTests.storageLocationsUseActiveUnits`, `CreateStorageLocationUseCaseTests.invalidUnitSavesNothing`, `UpdateStorageLocationUseCaseTests` (`unitChangesToActiveUnit`, `unitRules`), `ReserveMeasurementUnitUseCaseTests`, `SiteIsolationTests.activeSiteIsChecked` |
| Una unidad sin uso se elimina con auditoría; una en uso responde 409 `MEASUREMENT_UNIT_IN_USE` y no cambia nada | `MeasurementUnitManagementTests.deleteOnlyUnusedUnits`, `DeleteMeasurementUnitUseCaseTests` (`deletesUnusedUnit`, `unitInUseIsKept`, `notFound`), `CountStorageLocationsByUnitUseCaseTests`, `CatalogHandlerTests.deleteAnswersNoContent`, `RecordAuditCommandTests` |
| Otro rol recibe 403 y no cambia nada | `MeasurementUnitManagementTests.otherRoleIsDenied`, `*MeasurementUnitUseCaseTests` (`otherRoleIsDenied`, `deniedOrIncomplete`, `notFoundOrDenied`) |
| Una unidad de otra organización no se ve ni se usa | `MeasurementUnitManagementTests.storageLocationsUseActiveUnits`, `ReserveMeasurementUnitUseCaseTests.foreignOrMissingGivesNothing`, `FindMeasurementUnitUseCaseTests.notFound` |
| La migración convierte el `KG` existente en una unidad "Kilogramo (kg)" de cada organización | `MeasurementUnitManagementTests.migrationTurnsKgIntoCatalogUnit` |
| Un reintento con la misma clave crea una sola unidad | `CreateMeasurementUnitUseCaseTests.retryCreatesOne`, `MeasurementUnitManagementTests.administratorManagesUnits` |
| Solicitudes mal formadas: sin clave, sin cuerpo, estado o versión faltante, id que no es UUID | `CatalogHandlerTests` (`createNeedsKeyAndBody`, `updateNeedsStateAndVersion`, `unitIdMustBeUuid`), `OrganizationHandlerTests.unitMustBeUuid` |
| Códigos iguales en el backend, OpenAPI y el frontend | `ErrorCodeTests`, `api-error-code.model.spec.ts`, `api-error-contract.spec.ts` |

## Comandos y resultados

En un contenedor Linux con Java 25 (OpenJDK 25) y Docker, desde `backend/`:

- Antes del cambio, en `main` (`6f3c317`): `./gradlew build`, 876 pruebas, todas aprobadas.
- Rojo: `./gradlew :model:compileTestJava` falló con 150 errores y `./gradlew :usecase:compileTestJava` con 16, porque los tipos nuevos aún no existían; `api-error-code.model.spec.ts` falló sin los códigos nuevos.
- Verde por subproyecto: `:model:test` 333, `:usecase:test` 157 y `:reactive-web:test` 128 pruebas aprobadas.
- Primer `./gradlew build` completo: 3 fallos en `app-service`. Dos expectativas de `MeasurementUnitManagementTests` no contaban el cambio de nombre del almacenamiento en la auditoría y la versión; Checkstyle rechazó dos líneas de más de 120 caracteres. La cobertura de ramas quedó en 99,8 % por la rama de `MeasurementUnitR2dbcAdapter` que deja pasar otra violación de integridad; se agregó `otherViolationIsNotTakenUnit`.
- `./gradlew clean build` final: correcto. 943 pruebas (`model` 333, `app-service` 285, `usecase` 157, `reactive-web` 128, `password-token` 26, `password-hasher` 7, `mail-log` 4, `request-fingerprint` 3), 0 fallos; Checkstyle y ArchUnit sin violaciones; cobertura agregada de líneas 100 % (1658/1658) y de ramas 100 % (523/523).
- Frontend, por el cambio en `ApiErrorCode`: `npx ng test --test-path-patterns "api-error"` (4 suites, 39 pruebas, correctas), `prettier --check` y `cspell` de los archivos cambiados, correctos. No se corrió `npm run verify` completo: la pantalla de almacenamientos se actualiza con el frontend de `FR-CAT-004`.

## Pendientes y riesgos

- **Pantalla de almacenamientos del frontend.** Hasta el frontend de `FR-CAT-004`, la pantalla actual envía `inventoryUnit` y lee `inventoryUnit`; con este backend falla al crear o editar. Por eso los dos PR se integran juntos.
- **No cambiar la unidad con producto asignado.** Se agrega con `FR-ORG-001`, cuando exista inventario, con su propio código de error.
- **Productos e insumos.** Cuando lleguen `FR-CAT-001` y `FR-CAT-002`, `ModuleBridgesConfig` debe sumar su uso a `MeasurementUnitUsageService`.
- **Entorno de esta ejecución.** El build se corrió en Linux con Java 25 y Docker; no se corrió en Windows.

## Commit sugerido

```
git commit -m "feat(FR-CAT-004): add configurable measurement units"
```
