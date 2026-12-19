# ADR-011 · Sede activa en cada solicitud

**Estado:** aceptado  
**Fecha:** 2026-12-19  
**Amplía:** [ADR-009, sección 7](ADR-009-autenticacion-y-sesion.md#7-quién-pide-en-cada-solicitud-fr-org-003) (el solicitante dice qué sedes ve) y [ADR-001, sección 3](ADR-001-arquitectura-base.md#3-comunicación-frontendbackend) (un encabezado más en el contrato).  
**Requisitos relacionados:** [FR-ORG-002](../requisitos/01-acceso-sedes.md#fr-org-002--separación-de-datos-por-sede), [FR-ORG-001](../requisitos/01-acceso-sedes.md#fr-org-001--almacenamientos-y-capacidad), [FR-ACC-006](../requisitos/01-acceso-sedes.md#fr-acc-006--roles-por-sede), [FR-ACC-007](../requisitos/01-acceso-sedes.md#fr-acc-007--autorización-en-cada-acción)

Los términos técnicos de este documento se definen en el [glosario técnico](../GLOSARIO-TECNICO.md).

## Contexto

SPEC pide que cada operación, inventario y cuenta pertenezca a una sede y que los datos de una sede no se mezclen con los de otra ([FR-ORG-002](../requisitos/01-acceso-sedes.md#fr-org-002--separación-de-datos-por-sede)). El usuario trabaja en una sede a la vez, la **sede activa**, que elige en un selector del frontend. Una cotización, por ejemplo, "queda vinculada a la sede activa de la sesión" (SPEC).

Había que decidir cómo llega la sede activa al backend, quién comprueba que el usuario puede trabajar en ella y cómo se garantiza que una consulta nunca lea datos de otra sede.

## Decisión

### 1. La sede activa viaja en el encabezado `X-Site-Id`

- Toda ruta sobre datos de una sede exige el encabezado `X-Site-Id` con el UUID de la sede activa (parámetro `ActiveSite` de [OpenAPI](../openapi/hielos-gm.yaml)). Las rutas que no son de una sede, como la sesión o la gestión de sedes, lo ignoran.
- El handler lo lee con `ActiveSites.siteId(request)` (`entrypoint.api.shared`) y lo pasa en el comando del caso de uso. Si falta, pasa `null`; si no es un UUID, la respuesta es 400 `INVALID_REQUEST`.
- La sesión no guarda la sede activa: elegir otra sede no cambia nada en el backend. Así dos pestañas pueden trabajar en sedes distintas sin pisarse.

### 2. El caso de uso comprueba la sede con `FindSiteUseCase`

- Cada caso de uso con registros por sede llama primero a `FindSiteUseCase` del módulo `organization`, que es parte de su API pública ([NFR-MNT-002](../requisitos/00-no-funcionales.md#nfr-mnt-002--módulos-con-límites-de-dominio-claros)). Los demás módulos (inventario, finanzas, ventas) lo usan igual.
- Sin sede, lanza `ActiveSiteRequiredException` (`model.shared.exception`): 400 `ACTIVE_SITE_REQUIRED`, "Falta la sede", "Elige la sede en la que estás trabajando e intenta de nuevo.".
- La sede debe existir, ser de la organización del solicitante y ser una que el solicitante ve. Hoy toda sede está `ACTIVE`; cuando llegue inhabilitar sedes, una inhabilitada responderá igual. Si no, lanza `SiteNotFoundException`: 404 `RESOURCE_NOT_FOUND`, la misma respuesta para una sede que no existe y para una ajena, para no revelar nada de otras sedes ni organizaciones.
- El orden es: primero el permiso del caso de uso (403 `ACCESS_DENIED`), luego la sede y al final los datos.

### 3. Qué sedes ve cada usuario

- `RequesterValue.canSee(siteId)`: un rol con alcance de organización (hoy solo el Administrador) ve todas las sedes de su organización, incluidas las que se creen después; un rol con alcance de sede ve solo esa sede (SPEC). Que la sede sea de la organización lo comprueba `FindSiteUseCase`.
- El ingreso (`POST /auth/login`) y la sesión (`GET /auth/session`) responden `sites: [{ id, name }]`, las sedes activas que ve el usuario, ordenadas por nombre (`ListVisibleSitesUseCase`). El frontend arma el selector con esa lista; `GET /auth/session` la vuelve a calcular, así que una sede nueva aparece al recargar.
- La asignación de roles por sede llega con [FR-ACC-006](../requisitos/01-acceso-sedes.md#fr-acc-006--roles-por-sede) y los permisos por sede con [FR-ACC-007](../requisitos/01-acceso-sedes.md#fr-acc-007--autorización-en-cada-acción); ninguno cambia cómo llega la sede activa.

### 4. Toda consulta filtra por organización y sede

- Cada tabla con datos de una sede tiene `organization_id` y `site_id` (con llave foránea a `organization.site`) y un índice por esas dos columnas.
- Los gateways reciben la organización y la sede en cada consulta (`findBySite`, `findInSite`) y nunca buscan un registro solo por su id. Un registro de otra sede responde 404, como uno que no existe.
- El primer registro por sede son los almacenamientos (`organization.storage_location`, [FR-ORG-001](../requisitos/01-acceso-sedes.md#fr-org-001--almacenamientos-y-capacidad)), que adelantan su creación y consulta para demostrar el aislamiento (decisión del responsable, 2026-12-19).

## Alternativas consideradas

| Alternativa | Por qué no |
|---|---|
| Guardar la sede activa en la sesión (`PUT /auth/session/site`) | Dos pestañas abiertas comparten la sesión: cambiar de sede en una cambiaría la otra sin aviso y podría registrar una venta en la sede equivocada. |
| Poner la sede en la ruta (`/sites/{siteId}/storage-locations`) | Alarga todas las rutas y mezcla el recurso con el contexto de trabajo. El encabezado deja las rutas limpias y el frontend lo agrega en un solo interceptor. |
| Un `WebFilter` que valide `X-Site-Id` en toda solicitud | Haría una consulta más en cada solicitud, también en las que no son de una sede, y tendría que ordenarse después del filtro de sesión. Con el caso de uso la regla se prueba sin HTTP y nadie la salta llamando al caso de uso desde otro lado. |
| Filtrar por sede con Row Level Security de PostgreSQL | Agrega configuración por conexión con R2DBC y esconde la regla en la base de datos. Las consultas con organización y sede, probadas con Testcontainers, bastan para el MVP. |

## Consecuencias

- Las rutas por sede hacen una consulta más (la sede) antes de leer o escribir; es por índice primario y aceptable para el volumen del MVP.
- El frontend debe enviar `X-Site-Id` en las rutas por sede; sin él recibe 400 `ACTIVE_SITE_REQUIRED` y puede pedir al usuario que elija sede.
- Los informes consolidados de varias sedes ([FR-REP-002](../requisitos/08-informes.md#fr-rep-002--consolidado-por-sedes)) necesitarán otra forma de elegir sedes, por ejemplo `siteIds` en la consulta, como ya prevé `GET /metrics` en [MODELO-LOGICO](../MODELO-LOGICO.md). Se decide con su plan.

## Seguimiento

- Hecho (2026-12-19, [plan de FR-ORG-002, backend](../planes/FR-ORG-002-backend.md)): `ActiveSites`, `ActiveSiteRequiredException`, `RequesterValue.canSee`, `FindSiteUseCase`, `ListVisibleSitesUseCase`, `sites` en el ingreso y la sesión, y los almacenamientos por sede (`V7__create_storage_location.sql`, `StorageLocationR2dbcAdapter`, `GET/POST /storage-locations` y `GET/PUT /storage-locations/{storageLocationId}`).
- Hecho (2026-12-19, [plan de FR-ORG-002, frontend](../planes/FR-ORG-002-frontend.md)): el selector "Sede activa" en el encabezado de `MainLayout`; `ActiveSiteService` (`core/session`), que guarda la sede elegida en el `sessionStorage` de la pestaña con `BrowserStorageService` (`core/storage`), así que una recarga la conserva y cada pestaña tiene la suya; `withActiveSite()` y `activeSiteInterceptor` (`core/interceptors`), que agregan `X-Site-Id` solo a las solicitudes marcadas y bloquean el selector mientras viaja un cambio sobre una sede; y la página de almacenamientos de la sede activa, que sigue los cambios de sede.
