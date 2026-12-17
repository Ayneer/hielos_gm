# Plan ejecutado — NFR-SEC-004 · Trazabilidad de acciones

**Requisito:** [NFR-SEC-004](../requisitos/00-no-funcionales.md#nfr-sec-004--trazabilidad-de-acciones)  
**Parte:** backend  
**Fecha:** 2026-12-14  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Acciones financieras, de inventario, roles y correcciones guardan actor, fecha y cambios; la auditoría no se edita ni borra desde la interfaz.

Parte backend: registro de auditoría inmutable. Pruebas: cada acción genera un evento; no existe edición ni borrado.

## Dependencias

- [NFR-DATA-002](../requisitos/00-no-funcionales.md#nfr-data-002--consistencia-transaccional), backend: hecho. El evento se escribe en la misma transacción que la acción.
- El módulo `audit` ya está en la lista de [ADR-001, sección 1](../adr/ADR-001-arquitectura-base.md#1-topología-monolito-modular) y en `ModuleBoundaryRules`.

## Decisiones aprobadas (responsable, 2026-12-14)

| Tema | Decisión | Motivo |
|---|---|---|
| Alcance | El "módulo de logs" es el registro de auditoría `AuditLog` de [MODELO-LOGICO](../MODELO-LOGICO.md), en el módulo `audit`. Los logs técnicos de Logback no cambian. | Es lo que pide el criterio: quién, cuándo y qué cambió. |
| Campos | Los de `AuditLog`: `id`, `entityType`, `entityId`, `action`, `previousValue`, `newValue`, `createdBy`, `createdAt` y `reason?`. Sin `organizationId`. | El modelo lógico no lo tiene; la organización se deduce del usuario (`createdBy`). |
| Identificador de la entidad | `entity_id` es texto (`varchar(100)`). | Ningún documento fija el tipo de los identificadores. |
| Valores anterior y nuevo | Solo los campos que cambiaron, nunca la entidad completa, y nunca contraseñas ni otros datos sensibles. | Ocupa menos, se lee mejor y no copia datos sensibles por descuido. |
| Inmutabilidad | El gateway solo tiene `append`, no hay endpoint, y un trigger de PostgreSQL rechaza `UPDATE`, `DELETE` y `TRUNCATE` en la tabla. | La auditoría no se puede cambiar ni desde la aplicación ni con una consulta directa. |
| Actor | Llega en el comando, porque aún no hay sesión. | Lo tomará de la sesión el requisito que la traiga, igual que la organización en `NFR-DATA-003`. |
| Eventos reales | Cada acción financiera, de inventario o de roles registra su evento en su propio requisito y en [FR-ACC-008](../requisitos/01-acceso-sedes.md#fr-acc-008--auditoría-de-cambios-sensibles). | Esas acciones aún no existen; aquí se entrega el módulo con su inmutabilidad y atomicidad. |

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama local `feat/NFR-SEC-004-backend` desde `main`.
3. [x] Escribir primero las pruebas: `AuditEntryTests`, `AuditLogRepositoryTests`, `RecordAuditUseCaseTests` y `AuditLogTests` con el módulo de ejemplo `auditfixture`, y comprobar que fallan.
4. [x] Implementar `AuditEntry`, `AuditLogRepository`, `RecordAuditCommand`, `RecordAuditUseCase`, `AuditLogR2dbcAdapter`, `AuditLogRow` y la migración `V2__create_audit_log.sql` hasta que pasen.
5. [x] Actualizar la ficha, ADR-001, `MODELO-LOGICO.md` (valores solo con los campos que cambiaron, aprobado por el responsable), el README del backend, el glosario y la guía senior.
6. [x] Ejecutar `./gradlew clean build` completo.

## Diseño

```text
domain/model/.../model/audit/
├── AuditEntry.java                  evento: entidad, acción, cambios, actor, fecha y motivo; rechaza
│                                    campos sin cambio y sensibles
└── gateways/AuditLogRepository.java solo append
domain/usecase/.../usecase/audit/
├── RecordAuditCommand.java
└── RecordAuditUseCase.java          @Transactional; se une a la transacción de quien lo llama
infrastructure/driven-adapters/r2dbc-postgresql/.../drivenadapter/r2dbc/audit/
├── AuditLogR2dbcAdapter.java        INSERT en audit.audit_log, cambios en jsonb
└── AuditLogRow.java
applications/app-service/src/main/resources/db/migration/
└── V2__create_audit_log.sql         esquema audit, tabla y trigger de solo inserción
```

Flujo: el caso de uso de una acción hace sus cambios y llama a `RecordAuditUseCase` con lo que cambió. El evento toma su `createdAt` del `Clock` inyectable, PostgreSQL le da su `id` y se inserta en la misma transacción. Si la acción falla después, el evento se deshace con ella.

## Pasos ejecutados

1. La rama local `feat/NFR-SEC-004-backend` se creó desde `main` actualizado (`c11b477`, con el PR #16). Como la carpeta local no llega a GitHub desde la sesión, `main` se trajo con un `git bundle`.
2. El build y las pruebas se ejecutaron en un contenedor Linux con Java 25 (OpenJDK 25) y Docker, sobre una copia de la misma rama; los archivos se copiaron después a la carpeta local.
3. Se escribieron primero las pruebas, el módulo de ejemplo `auditfixture` y clases de relleno con las firmas definitivas (el caso de uso y el adaptador no hacían nada y no había migración). `./gradlew test --continue`: **29 fallos** esperados (16 de `AuditEntryTests`, 4 de `RecordAuditUseCaseTests`, 8 de `AuditLogTests` y 1 de Checkstyle por una línea de 121 caracteres en la prueba, que se corrigió).
4. Se implementaron el modelo, el caso de uso, el adaptador y la migración. Quedaron 3 fallos: BlockHound detectó que `UUID.randomUUID()` lee `/dev/urandom` en el hilo reactivo. El `id` pasó a generarse en PostgreSQL con `gen_random_uuid()`, y `AuditEntry` ya no lo lleva.
5. `AuditLogTests` se ejecutó 3 veces más con `--rerun`: 8 de 8 en cada una.

## Decisiones tomadas durante la ejecución

Ninguna cambia una regla del negocio. Quedan para la revisión del responsable:

| Tema | Decisión | Motivo |
|---|---|---|
| `id` del evento | Lo genera PostgreSQL (`DEFAULT gen_random_uuid()`); `AuditEntry` es el evento por guardar y no lo lleva. | `UUID.randomUUID()` bloquea el hilo reactivo (BlockHound). |
| Campos sensibles | Se rechaza todo campo cuyo nombre contenga `password`, `token` o `secret`, sin importar mayúsculas, también dentro de un valor anidado. | Concreta "nunca datos sensibles" con la misma idea del filtro de logs de `NFR-SEC-001`, que oculta "password". |
| Campos sin cambio | Se rechaza un campo que aparece en los dos lados con el mismo valor, y un evento sin ningún campo. | Garantiza que solo se guarden los campos que cambiaron. Un lado vacío es válido: creación o eliminación. |
| Motivo | Opcional; si llega, no puede estar en blanco. | Cuándo es obligatorio lo decide cada requisito (`FR-ACC-008`). |
| Errores | Un evento inválido o una falla del registro llegan como error del flujo y deshacen la acción. | Sin evento no hay acción (`NFR-DATA-002`). |
| Índices | Ninguno además de la clave primaria. | Las consultas de la auditoría llegan con su requisito. |

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `backend/domain/model/src/main/java/co/hielosgm/model/audit/` | Nuevo: `AuditEntry` y `gateways/AuditLogRepository` |
| `backend/domain/usecase/src/main/java/co/hielosgm/usecase/audit/` | Nuevo: `RecordAuditCommand` y `RecordAuditUseCase` |
| `backend/infrastructure/driven-adapters/r2dbc-postgresql/src/main/java/co/hielosgm/drivenadapter/r2dbc/audit/` | Nuevo: `AuditLogR2dbcAdapter` y `AuditLogRow` |
| `backend/applications/app-service/src/main/resources/db/migration/V2__create_audit_log.sql` | Nuevo: esquema `audit`, tabla y triggers |
| `backend/domain/model/src/test/java/co/hielosgm/model/audit/` | Nuevo: `AuditEntryTests` y `gateways/AuditLogRepositoryTests` |
| `backend/domain/usecase/src/test/java/co/hielosgm/usecase/audit/recordaudit/RecordAuditUseCaseTests.java` | Nuevo |
| `backend/applications/app-service/src/test/java/co/hielosgm/AuditLogTests.java` | Nuevo: 8 pruebas de integración |
| `backend/applications/app-service/src/test/java/auditfixture/` | Nuevo: módulo de ejemplo `finance` (6 clases) y `AuditFixtureConfiguration` |
| `backend/applications/app-service/src/test/resources/db/auditfixture/V1__create_audit_fixture_tables.sql` | Nuevo: tabla de pagos de ejemplo |
| `docs/requisitos/00-no-funcionales.md` | `NFR-SEC-004` backend `[x] hecho` con su nota |
| `docs/adr/ADR-001-arquitectura-base.md` | Precisión en la sección 4 y línea en **Cambios** |
| `docs/MODELO-LOGICO.md` | `AuditLog`: solo los campos que cambiaron, sin datos sensibles |
| `backend/README.md` | Sección "Auditoría" y migración `V2` |
| `docs/GLOSARIO-TECNICO.md` | Nuevos: auditoría, `gen_random_uuid()`, minimización de datos, registro de solo inserción y trigger; actualizado: `jsonb` |
| `docs/GUIA-SENIOR.md` | Nuevo tema 3.8 "Auditoría inmutable", enlazado desde 3.5 |
| `docs/planes/NFR-SEC-004-backend.md` | Este plan |

## Criterio de aceptación y pruebas

| Criterio | Prueba |
|---|---|
| Cada acción genera un evento con actor, fecha y cambios | `AuditLogTests`: "a financial correction saves one event with its actor, date, changes and reason", "each action generates its own event"; `RecordAuditUseCaseTests`: "an action saves one event with its actor, the date of the clock and its changes", "every action gets its own event" |
| La acción y su evento se confirman juntos | `AuditLogTests`: "an action that fails after its event leaves neither the change nor the event", "an event that cannot be saved, here without actor, undoes the action"; `RecordAuditUseCaseTests`: "an error of the audit log reaches the action ...", "an invalid event is rejected as an error of the flow ..." |
| No existe edición ni borrado | `AuditLogTests`: "an event cannot be edited, not even with a direct UPDATE", "an event cannot be deleted, not even with a direct DELETE", "the audit log cannot be emptied with TRUNCATE"; `AuditLogRepositoryTests`: "the audit gateway only appends events ..."; `AuditEntryTests`: "the saved changes cannot be modified afterwards" |
| Solo los campos que cambiaron, sin datos sensibles | `AuditLogTests`: "the event keeps only the changed fields"; `AuditEntryTests`: "a field that did not change is rejected ...", "an event without any change is rejected", "the sensitive field ... is rejected" (5), "a sensitive field inside a nested value is rejected" |
| Evento completo | `AuditEntryTests`: actor y fecha, entidad y acción (3), motivo opcional y en blanco (3), valores ausentes y lados vacíos, campo de vacío a valor |

## Resultados

En un contenedor Linux con Java 25 (OpenJDK 25) y Docker, desde `backend/`:

- Rojo: `./gradlew test --continue`, 29 fallos (paso 3).
- `./gradlew test --rerun --tests 'co.hielosgm.AuditLogTests'`, 3 veces: 8 de 8 en cada una.
- `./gradlew clean build`: BUILD SUCCESSFUL, código de salida 0; Checkstyle sin violaciones; **332 pruebas, 332 aprobadas**, 0 fallos, 0 omitidas (300 anteriores y 32 nuevas); cobertura de líneas **100 %** (256 de 256) y de ramas **100 %** (104 de 104).

## Riesgos y pendientes

- **No se ejecutó en Windows** ni en GitHub Actions; solo en Linux con Docker. La verificación automática del PR lo confirmará.
- **Que cada acción registre su evento no se verifica por regla:** nada impide hoy que un caso de uso financiero nuevo olvide llamar a `RecordAuditUseCase`. Cada requisito que traiga una acción sensible debe probar su evento, y `FR-ACC-008` prueba el contenido de cada uno; la revisión del plan lo verifica.
- **Actor:** llega en el comando. El ADR de autenticación y sesión debe decir que sale de la sesión.
- **El trigger no protege contra el dueño de la tabla:** quien aplica las migraciones puede quitar el trigger. Separar el usuario de la aplicación del dueño de las tablas, y quitarle `UPDATE` y `DELETE`, se decide con el despliegue.
- **Datos sensibles por nombre:** la regla revisa el nombre del campo, no su contenido. Un dato sensible con otro nombre (por ejemplo, un número de documento) no se detecta; cada requisito decide qué campos audita.
- **Código de error** de un evento inválido: hoy llega como `IllegalArgumentException` (500). Su código estable es de `NFR-UX-001`.
- **Lectura de la auditoría:** no hay consulta ni pantalla; llegan con el requisito que las pida.
- Fuera de alcance: los eventos de cada acción sensible (`FR-ACC-008` y cada requisito), y reemplazar la tabla de ejemplo `sales_fixture.audit_entry` de `NFR-DATA-002`, que sigue siendo solo de prueba.

## Commit sugerido

```
git add backend/domain/model/src/main/java/co/hielosgm/model/audit backend/domain/model/src/test/java/co/hielosgm/model/audit backend/domain/usecase/src/main/java/co/hielosgm/usecase/audit backend/domain/usecase/src/test/java/co/hielosgm/usecase/audit backend/infrastructure/driven-adapters/r2dbc-postgresql/src/main/java/co/hielosgm/drivenadapter/r2dbc/audit backend/applications/app-service/src/main/resources/db/migration/V2__create_audit_log.sql backend/applications/app-service/src/test/java/co/hielosgm/AuditLogTests.java backend/applications/app-service/src/test/java/auditfixture backend/applications/app-service/src/test/resources/db/auditfixture backend/README.md docs/requisitos/00-no-funcionales.md docs/adr/ADR-001-arquitectura-base.md docs/MODELO-LOGICO.md docs/GLOSARIO-TECNICO.md docs/GUIA-SENIOR.md docs/planes/NFR-SEC-004-backend.md
git commit -m "feat(NFR-SEC-004): add append-only audit log"
```
