# Plan ejecutado — FR-ACC-009 · Administrador inicial

**Requisito:** [FR-ACC-009](../requisitos/01-acceso-sedes.md#fr-acc-009--administrador-inicial)  
**Parte:** backend  
**Fecha:** 2026-12-15  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

La instalación nueva tiene un usuario con rol `ADMINISTRATOR`, nombre y correo; crea su contraseña por un enlace enviado a ese correo antes de usar la aplicación. El resto del perfil puede completarse después.

Parte backend: provisión inicial y envío del enlace. Pruebas: instalación nueva; acceso bloqueado sin contraseña.

## Dependencias

- [NFR-SEC-001](../requisitos/00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas), backend: hecho. La tabla de usuarios guarda solo el hash (`password_hash`), que aquí queda vacío hasta que el usuario cree su contraseña.
- [NFR-SEC-004](../requisitos/00-no-funcionales.md#nfr-sec-004--trazabilidad-de-acciones), backend: hecho. La provisión se registra con `RecordAuditUseCase`.
- [NFR-DATA-002](../requisitos/00-no-funcionales.md#nfr-data-002--consistencia-transaccional), backend: hecho. Todo se confirma en una transacción.
- Los módulos `access` y `organization` ya están en [ADR-001, sección 1](../adr/ADR-001-arquitectura-base.md#1-topología-monolito-modular) y en `ModuleBoundaryRules`.

## Decisiones aprobadas (responsable, 2026-12-14)

| Tema | Decisión | Motivo |
|---|---|---|
| Emisión del enlace | Este requisito emite el enlace: un token aleatorio de 256 bits, guardado solo como hash SHA-256 en `access.password_reset_token` (`PasswordResetToken` de [MODELO-LOGICO](../MODELO-LOGICO.md)), válido 30 minutos y enviado por correo. [FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo) se queda con el consumo (`POST /auth/password-reset`) y la recuperación. El frontend de `FR-ACC-009` espera al backend de `FR-ACC-002`. | Sin un token guardado, el enlace enviado no sirve. ADR-003 dejaba el hash de los tokens para `FR-ACC-002`; se adelanta aquí. |
| Disparo de la provisión | Al arrancar: `InitialAdministratorRunner` (`ApplicationRunner` de `config`) llama al caso de uso y espera su resultado una sola vez, antes de que el servidor acepte solicitudes. Es la única excepción a `noOwnSubscription`. Si ya hay un administrador, no hace nada; si no lo hay y faltan los datos, la aplicación no arranca. | El flujo es el mismo en todos los ambientes ([ADR-001, sección 6](../adr/ADR-001-arquitectura-base.md#6-correo-por-entorno)) y no expone ningún endpoint de instalación. |
| Variables | `INITIAL_ADMIN_NAME`, `INITIAL_ADMIN_EMAIL` y `APP_PUBLIC_URL` (base del enlace). El enlace es `{APP_PUBLIC_URL}/auth/create-password?token=…`; el plan del frontend confirma la ruta. | Solo se piden nombre y correo, como dice [SPEC](../SPEC.md). |
| Organización | Se crea `organization.organization` con el nombre opcional hasta [FR-ORG-004](../requisitos/01-acceso-sedes.md#fr-org-004--perfil-del-negocio). `MODELO-LOGICO` pasa a `name?`. | `User` necesita `organizationId`, y SPEC no pide el nombre del negocio para instalar. |
| Estado del usuario | `PENDING_PASSWORD` mientras no tenga contraseña y `ACTIVE` al crearla (`FR-ACC-002`). `User.canSignIn()` responde falso sin contraseña; `FR-ACC-001` lo usará. `MODELO-LOGICO` precisa esos valores. | Es la prueba de "acceso bloqueado sin contraseña" mientras no exista el inicio de sesión. |
| Auditoría | La provisión registra `access.provision-initial-administrator` con `RecordAuditUseCase`, solo con `role` y `status`, sin el correo. El actor es el actor de sistema fijo (UUID nulo). | Crear un usuario y asignarle un rol es un cambio de roles (`NFR-SEC-004`), y aún no hay usuario autenticado. |
| Ambientes | Tres perfiles de Spring: `dev` (reemplaza a `local`, con valores por defecto para el equipo), `qa` y `pdn` (todo desde variables de entorno, sin valores por defecto). | Pedido del responsable (2026-12-14). |
| Correo por ambiente | La propiedad `app.mail.mode` elige la implementación de `MailSenderService`: `log` escribe destinatario, asunto y enlace en el log sin enviar nada (fijo en `dev`, y en `qa` mientras no haya servicio de correo); `smtp` es el envío real, solo en `pdn`, y no se implementa aún porque no hay proveedor. Un modo sin implementación o desconocido impide arrancar. | Pedido del responsable: en `dev` no se envían correos y hoy no hay servicio de correo. |

## Tareas

1. [x] Registrar este plan.
2. [x] Actualizar `main` (`a8e9f92`) y crear la rama local `feat/FR-ACC-009-backend`.
3. [x] Escribir primero las pruebas y comprobar que fallan.
4. [x] Implementar el modelo, los casos de uso, los adaptadores, la configuración, los perfiles y las migraciones hasta que pasen.
5. [x] Registrar ADR-006 y actualizar ADR-001, ADR-003, ADR-004, `MODELO-LOGICO.md`, la ficha (y las notas de `FR-ACC-002` y `NFR-SEC-001`), `PROJECT_RULES.md`, los README, `compose.yaml`, el glosario y la guía senior.
6. [x] Ejecutar `./gradlew clean build` completo.

## Diseño

```text
domain/model/.../model/                   segmentado por tipo de pieza (ADR-007)
├── access/
│   ├── entity/User.java                  usuario PENDING_PASSWORD sin hash o ACTIVE con hash; canSignIn()
│   ├── entity/Role.java                  rol ADMINISTRATOR con alcance ORGANIZATION
│   ├── entity/PasswordResetToken.java    enlace guardado: solo el hash, 30 minutos, sin usar
│   ├── value/PersonNameValue.java        nombre sin espacios alrededor, hasta 150 caracteres
│   ├── value/EmailAddressValue.java      correo normalizado (minúsculas, sin espacios) y validado
│   ├── value/PublicUrlValue.java         URL pública http o https, sin query; arma los enlaces
│   ├── value/PasswordLinkTokenValue.java token del enlace con su hash; se imprime como ***
│   ├── value/MailMessageValue.java       correo de texto; createPasswordInvitation arma el de la contraseña
│   ├── enums/UserStatus.java, RoleScope.java
│   ├── gateways/repository/              UserRepository, RoleRepository, PasswordResetTokenRepository
│   └── gateways/service/                 PasswordTokenService, MailSenderService
├── organization/                         entity/Organization (nombre opcional), gateways/repository/OrganizationRepository
└── shared/enums/SystemActor.java         actor de sistema APPLICATION (UUID nulo)
domain/usecase/.../usecase/
├── access/ProvisionInitialAdministrator{UseCase,Command,Result}.java
└── organization/CreateOrganizationUseCase.java
infrastructure/driven-adapters/
├── r2dbc-postgresql/.../r2dbc/{access,organization}/   User, Role, PasswordResetToken y Organization R2dbcAdapter
├── password-token/   SecureRandomPasswordTokenAdapter (drivenadapter.securerandom.access)
└── mail-log/         LogMailSenderAdapter (drivenadapter.log.access), sin @Component
applications/app-service/
├── config/InitialAdministratorRunner.java    ApplicationRunner: provisión al arrancar
├── config/MailConfiguration.java             app.mail.mode → log o error al arrancar
└── resources/application{,-dev,-qa,-pdn}.yml, db/migration/V3__create_organization.sql, V4__create_access.sql
```

Flujo: `InitialAdministratorRunner` → `ProvisionInitialAdministratorUseCase` (una transacción): si existe una asignación del rol `ADMINISTRATOR`, termina; si no, valida nombre, correo y dirección pública → `CreateOrganizationUseCase` → `users.create` → `roles.create` → `roles.assignToOrganization` → `tokens.generate` → `links.save` → `RecordAuditUseCase` → `mail.send`. Los `id` los genera PostgreSQL (`gen_random_uuid()` con `RETURNING id`).

## Pasos ejecutados

1. La carpeta local estaba en `feat/FR-ACC-009-backend` desde `ff7d27c` con los archivos de `NFR-UX-003` sin confirmar: el cambio de rama del 2026-12-14 no pudo borrar archivos porque la sesión aún no tenía permiso de borrado en la carpeta. Se comprobó que eran idénticos a `ed166bd` (ya integrado en `main` con el PR #20), se descartaron y la rama se recreó desde `main` actualizado (`a8e9f92`), traído con un `git bundle`.
2. El build y las pruebas se ejecutaron en un contenedor Linux con OpenJDK 25 y Docker, sobre una copia de la misma rama; los archivos se copiaron después a la carpeta local.
3. Línea base: `./gradlew build` en verde con 371 pruebas.
4. Modelo: primero las pruebas (`UserTests`, `EmailAddressValueTests`, `RoleTests`, `PasswordLinkTokenValueTests`, `PasswordResetTokenTests`, `MailMessageValueTests`, `OrganizationTests`, `SystemActorTests`); sin las clases, `:model:test` no compiló (75 errores). Con la implementación: 179 pruebas en verde.
5. Casos de uso: primero `ProvisionInitialAdministratorUseCaseTests` y `CreateOrganizationUseCaseTests`; sin las clases, 12 errores de compilación. Con la implementación: en verde.
6. Adaptadores de token y de correo: primero `SecureRandomPasswordTokenAdapterTests` y `LogMailSenderAdapterTests`; sin las clases, 4 errores de compilación. Con la implementación: 8 pruebas en verde.
7. Integración: primero `InitialAdministratorTests`, `MailConfigurationTests`, `EnvironmentProfilesTests`, los ejemplos nuevos de `TransactionRulesTests` y `DatabaseConfigurationTests` con el perfil `dev`. Con una `MailConfiguration` de relleno y sin perfiles, migraciones ni adaptadores: **25 fallos** de 45. Con la implementación quedó 1 fallo, en la prueba nueva de `TransactionRulesTests`, que leía el ejemplo con la raíz equivocada; se corrigió la prueba.
8. Primer `./gradlew clean build`: 3 líneas de más de 120 caracteres en las pruebas (Checkstyle); se corrigieron. Después, en verde con cobertura de 100 % de líneas y 97,5 % de ramas. Se cerraron las 6 ramas sin cubrir: los adaptadores R2DBC pasan los valores opcionales con `Parameter.fromOrEmpty`, el `ApplicationRunner` usa `filter` y `blockOptional`, y se agregaron pruebas de la dirección pública con `http` (la de `dev`), sin host y con fragmento.
9. `./gradlew clean build` final: **BUILD SUCCESSFUL**, 471 pruebas (`:app-service` 209, `:model` 179, `:usecase` 40, `:reactive-web` 25, `:password-hasher` 7, `:password-token` 4, `:mail-log` 4, `:request-fingerprint` 3), 0 fallos, Checkstyle sin advertencias y cobertura de **100 % de líneas y 100 % de ramas**.

## Decisiones tomadas durante la ejecución

Ninguna cambia una regla del negocio. Quedan para la revisión del responsable:

| Tema | Decisión | Motivo |
|---|---|---|
| Nombre de la tabla de usuarios | `access.users`, en plural. | `user` es palabra reservada de PostgreSQL; ADR-003 ya la llamaba `users`. |
| Correo único | `UNIQUE (email)` en toda la base y guardado en minúsculas (`CHECK (email = lower(email))`). | El inicio de sesión será con correo, sin elegir organización. |
| Usuario activo solo con hash | `CHECK ((status = 'ACTIVE') = (password_hash IS NOT NULL))`. | Bloquea el acceso sin contraseña también en la base, no solo en el código. |
| Referencias entre módulos | `organization_id` y `site_id` sin llave foránea; dentro de `access`, sí. | Cada módulo es dueño de sus tablas ([ADR-001, sección 1](../adr/ADR-001-arquitectura-base.md#1-topología-monolito-modular)), igual que `idempotency`. |
| Estados | `ACTIVE` como único valor de `organization.status`, `role.status` y `user_site_role.status`. | El modelo nombra `status` sin valores; los demás llegan con `FR-ACC-004`, `FR-ACC-006` y `FR-ORG-003`. |
| Cuándo una instalación es nueva | Cuando ninguna asignación tiene el rol `ADMINISTRATOR`, activa o no. | Una instalación con historia nunca se vuelve a provisionar. |
| Validación del correo | Forma `nombre@dominio.tld`, sin espacios y con 254 caracteres como máximo. | Basta para no enviar el enlace a una dirección imposible; la verificación real es que el enlace llegue. |
| Nombre del usuario | Hasta 150 caracteres, sin espacios al inicio ni al final. | Igual que el nombre de la organización. |
| Dirección pública | `http` o `https`, con host, sin parámetros ni fragmento; la barra final se quita. | El enlace se arma pegando la ruta a la dirección. |
| Textos del correo | Asunto "Crea tu contraseña de Hielos G&M"; el texto saluda por nombre, trae el enlace y avisa que sirve una vez y vence en 30 minutos. | Son textos para el usuario, en español. |
| Log del correo | Una entrada `INFO` que empieza con `Email not sent (app.mail.mode=log)`, con destinatario, asunto y texto. | Es el texto técnico del log, en inglés; el correo mismo va en español. |
| Valores de `dev` | Administrador "Administrador local" con `admin@hielosgm.local` y `APP_PUBLIC_URL=http://localhost:4200`. | Coinciden con `ng serve`; las variables los cambian. |
| Pruebas de arranque | `InitialAdministratorTests` crea una base vacía propia por prueba en el contenedor compartido y arranca la aplicación completa con `SpringApplicationBuilder`, con un filtro que deja fuera de la búsqueda de componentes las clases de prueba. | Cada arranque es una instalación nueva real; las demás pruebas comparten la base `test`, ya provisionada. |
| Listas de subproyectos en las pruebas de convenciones | `LanguageAndStyleRulesTests`, `ContinuousVerificationRulesTests` y `CoverageGateTests` incluyen `password-token` y `mail-log`. | Así Checkstyle, el control de archivos ignorados y la cobertura los cubren. |

## Archivos creados o modificados

- Backend, código: los del diseño; `settings.gradle.kts` y `applications/app-service/build.gradle.kts` (subproyectos nuevos); `application.yml` (propiedades `app.*`); `application-local.yml` reemplazado por `application-dev.yml`; `application-qa.yml` y `application-pdn.yml`.
- Backend, pruebas: las de la sección de criterios; `DatabaseConfigurationTests` (perfil `dev`); `TransactionRules` (excepción del `ApplicationRunner`), `TransactionRulesTests` y sus ejemplos `transactionrulesfixture/valid/config` e `invalid/{blockinconfig,runneroutsideconfig}`; `src/test/resources/config/application.yml` (variables del administrador de prueba y `MAIL_MODE=log`); las listas de subproyectos de las pruebas de convenciones.
- Documentos: [ADR-006](../adr/ADR-006-administrador-inicial-y-enlaces.md) (nuevo) y el índice de ADR; ADR-001 (secciones 5 y 6), ADR-003 y ADR-004 (precisiones); `MODELO-LOGICO.md` (`Organization.name?` y estados de `User`, aprobados); las fichas `01-acceso-sedes.md` y `00-no-funcionales.md`; `PROJECT_RULES.md`; el README de la raíz y el del backend; `compose.yaml` (comentario); el glosario y la guía senior (temas 2.4, 2.6 nuevo, 6.2 y 6.3); este plan.

## Criterios de aceptación y pruebas

| Criterio | Pruebas |
|---|---|
| La instalación nueva tiene un usuario con rol `ADMINISTRATOR`, nombre y correo | `InitialAdministratorTests.newInstallationHasAdministrator`; `ProvisionInitialAdministratorUseCaseTests.newInstallationCreatesAdministrator` y `administratorGetsTheRole`; `RoleTests`; `EmailAddressValueTests` |
| Crea su contraseña por un enlace enviado a ese correo | `InitialAdministratorTests.linkIsSentAndStoredByHash` (enlace del log contra el SHA-256 guardado, 30 minutos, el token no está en la base); `ProvisionInitialAdministratorUseCaseTests.linkIsStoredByItsHash` y `linkIsSentByEmail`; `PasswordResetTokenTests`; `PasswordLinkTokenValueTests`; `SecureRandomPasswordTokenAdapterTests`; `LogMailSenderAdapterTests` |
| Antes de usar la aplicación (acceso bloqueado sin contraseña) | `InitialAdministratorTests.accessIsBlockedWithoutPassword` (sin hash, `PENDING_PASSWORD` y la base rechaza activarlo sin hash); `UserTests.accessIsBlockedWithoutPassword` y `stateMatchesPassword` |
| El resto del perfil puede completarse después | `OrganizationTests.nameIsOptional`; `InitialAdministratorTests.newInstallationHasAdministrator` (organización sin nombre) |
| Solo una vez, y nada a medias | `InitialAdministratorTests.secondStartChangesNothing`, `newInstallationWithoutDataDoesNotStart` y `failedEmailKeepsNothing`; `ProvisionInitialAdministratorUseCaseTests.existingAdministratorIsKept`, `failedEmailFailsProvisioning` y los rechazos de datos |
| Auditoría sin datos sensibles (`NFR-SEC-004`) | `InitialAdministratorTests.provisioningIsAudited`; `ProvisionInitialAdministratorUseCaseTests.provisioningIsAudited`; `SystemActorTests` |
| Ambientes y correo por modo (pedido del responsable) | `EnvironmentProfilesTests`; `MailConfigurationTests`; `DatabaseConfigurationTests`; `TransactionRulesTests` (excepción del `ApplicationRunner`) |

## Pendientes y riesgos

- `pdn` no arranca hasta que se implemente el modo `smtp` con el ADR de despliegue (decisión aprobada).
- Si el enlace vence antes de que exista la recuperación (`FR-ACC-002`), en `dev` se vuelve a empezar con `docker compose down -v`; en otro ambiente hay que intervenir la base.
- Dos instancias que arranquen a la vez sobre una base vacía: la segunda falla por el correo único y se deshace. El MVP corre en una sola instancia.
- El build se verificó en Linux; no se ejecutó en Windows. El arranque real con `bootRun --args='--spring.profiles.active=dev'` contra el PostgreSQL de `compose.yaml` no se probó a mano; lo cubre `InitialAdministratorTests`, que arranca la aplicación completa.
- Visto fuera del alcance: las listas de subproyectos de `LanguageAndStyleRulesTests`, `ContinuousVerificationRulesTests` y `CoverageGateTests` no incluían `password-hasher` desde `NFR-SEC-001`, así que Checkstyle de `LanguageAndStyleRulesTests` y el control de archivos ignorados no lo revisan (el Checkstyle de Gradle sí). Conviene agregarlo, o derivar las listas de `settings.gradle.kts`.

## Commit sugerido

El mismo commit lleva la segmentación del modelo por tipo de pieza ([ADR-007](../adr/ADR-007-modelo-por-tipo-de-pieza.md), [plan](REFACTOR-backend-model-layout.md)), que se hizo en esta rama antes del commit. Los nombres de este plan son los de después de ese cambio.

```
git commit -m "feat(FR-ACC-009): provision initial administrator with password link"
```
