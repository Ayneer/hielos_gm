# ADR-006 · Administrador inicial, enlaces de contraseña y ambientes

**Estado:** aceptado  
**Fecha:** 2026-12-15  
**Amplía:** [ADR-001, secciones 5 y 6](ADR-001-arquitectura-base.md#5-base-de-datos-en-desarrollo-local) (base local y correo por entorno), [ADR-003](ADR-003-almacenamiento-contrasenas.md) (el hash de los tokens de enlace, que dejaba para `FR-ACC-002`) y [ADR-004, sección 3](ADR-004-estructura-scaffold-backend.md#3-capas) (la regla de no suscribirse por cuenta propia).  
**Requisitos relacionados:** [FR-ACC-009](../requisitos/01-acceso-sedes.md#fr-acc-009--administrador-inicial), [FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo), [NFR-SEC-001](../requisitos/00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas), [NFR-SEC-004](../requisitos/00-no-funcionales.md#nfr-sec-004--trazabilidad-de-acciones), [NFR-DATA-002](../requisitos/00-no-funcionales.md#nfr-data-002--consistencia-transaccional)

Los términos técnicos de este documento se definen en el [glosario técnico](../GLOSARIO-TECNICO.md).

## Contexto

[SPEC](../SPEC.md) pide que la base de datos se provisione con la cuenta del Administrador y el rol Administrador, con nombre y correo, y que la contraseña inicial se cree con un enlace enviado a ese correo. [ADR-001, sección 6](ADR-001-arquitectura-base.md#6-correo-por-entorno) fijó que el flujo es el mismo en todos los entornos y que fuera de producción el correo se escribe en el log, pero no dijo cuándo ni cómo se provisiona.

Al planear `FR-ACC-009` quedaron cuatro vacíos:

- El enlace necesita un token guardado para servir, pero [ADR-003](ADR-003-almacenamiento-contrasenas.md) dejaba el hash de los tokens para `FR-ACC-002`, que va después.
- Una provisión al arrancar tiene que esperar a que termine el flujo reactivo, y [ADR-004](ADR-004-estructura-scaffold-backend.md#3-capas) prohíbe toda suscripción propia (`block`, `subscribe`) en el código de producción.
- El responsable pidió tres ambientes configurables, `dev`, `qa` y `pdn`, y que en `dev` no se envíen correos, porque todavía no hay un servicio de correo (2026-12-14).
- `User` pertenece a una organización, y aún no existía ninguna.

## Decisión

### 1. Provisión al arrancar

- `InitialAdministratorRunner` (`ApplicationRunner` en `co.hielosgm.config`) llama a `ProvisionInitialAdministratorUseCase` una vez al arrancar, antes de que el servidor acepte solicitudes, y espera su resultado (`block`, con un minuto como máximo).
- Si algún usuario ya tiene el rol `ADMINISTRATOR`, no hace nada y no necesita las variables.
- Si no lo hay, en una sola transacción crea la organización (sin nombre, que llega con el perfil del negocio en `FR-ORG-004`), el usuario en estado `PENDING_PASSWORD` sin contraseña, el rol `ADMINISTRATOR` con alcance de organización, su asignación sin sede, el enlace y el evento de auditoría. Por último envía el correo. Si algo falla, incluido el correo, se deshace todo y la aplicación no arranca.
- Los datos vienen de `INITIAL_ADMIN_NAME`, `INITIAL_ADMIN_EMAIL` y `APP_PUBLIC_URL` (la dirección del frontend, base del enlace). Una instalación nueva sin datos válidos no arranca, con un mensaje que nombra las variables.
- No existe un endpoint de instalación ni otra vía para fijar una contraseña. Así se mantiene la paridad de flujos de ADR-001, sección 6.
- La auditoría registra `access.provision-initial-administrator` con solo `role` y `status` (`NFR-SEC-004`). El actor es el actor de sistema, `SystemActor.APPLICATION` (el UUID nulo), porque aún no hay un usuario autenticado.

### 2. Única excepción a "no suscribirse"

`TransactionRules.noOwnSubscription` admite `block` en una clase de `config` que implemente `ApplicationRunner`, y en ninguna otra parte. Corre en el hilo principal, no en el de eventos, una sola vez y antes de atender solicitudes. La transacción del caso de uso viaja en el flujo que se bloquea, así que sigue completa.

### 3. Enlaces de contraseña

- El token tiene 256 bits de `SecureRandom` y se escribe en Base64 para URL, sin relleno (43 caracteres). Lo genera `SecureRandomPasswordTokenAdapter` (subproyecto `:password-token`) en `boundedElastic`.
- Solo se guarda su hash SHA-256 en hexadecimal (`access.password_reset_token.token_hash`), con vencimiento a los 30 minutos y `used_at` vacío. Un token aleatorio de 256 bits no se puede adivinar, así que basta un hash rápido. Argon2id es para contraseñas, que eligen las personas.
- El enlace es `{APP_PUBLIC_URL}/auth/create-password?token=<token>`. El plan del frontend confirma la ruta (confirmada el 2026-12-15, ver abajo).
- `FR-ACC-009` emite y envía el enlace. `FR-ACC-002` agrega su consumo (`POST /auth/password-reset`) y la recuperación. Por eso el frontend de `FR-ACC-009` espera al backend de `FR-ACC-002`.
- *Precisión del 2026-12-15 ([FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo), [plan](../planes/FR-ACC-002-backend.md)):* el consumo y la recuperación ya existen. `POST /auth/password-recovery` responde siempre 202 y, si el correo tiene cuenta, envía `{APP_PUBLIC_URL}/auth/reset-password?token=<token>` con el asunto "Restablece tu contraseña de Hielos G&M". Pedir un enlace nuevo o usar uno revoca los demás enlaces sin usar del usuario: su vencimiento pasa a ese instante. El enlace se marca usado con una actualización condicional (`WHERE used_at IS NULL`), así que de dos usos a la vez solo uno guarda la contraseña. Como la recuperación puede pedirse en cualquier momento, `APP_PUBLIC_URL` es obligatoria en todo arranque (`PublicUrlConfiguration`), no solo en una instalación nueva.
- *Precisión del 2026-12-15 ([FR-ACC-002, frontend](../planes/FR-ACC-002-frontend.md)):* el frontend confirma las rutas. `/auth/create-password?token=…` (`FR-ACC-009`) y `/auth/reset-password?token=…` (`FR-ACC-002`) abren la misma página, `ResetPasswordPage`, con distinto título, y las dos llaman a `POST /auth/password-reset`. `/auth/forgot-password` pide un enlace nuevo con `POST /auth/password-recovery`. Un enlace usado o vencido ofrece "Pedir un enlace nuevo", que lleva a `/auth/forgot-password`.

### 4. Ambientes `dev`, `qa` y `pdn`

| Perfil | Archivo | Base de datos y administrador | Correo (`app.mail.mode`) |
|---|---|---|---|
| `dev` | `application-dev.yml` | Valores por defecto de `compose.yaml` y un administrador de ejemplo (`admin@hielosgm.local`); las variables tienen prioridad | `log`, fijo |
| `qa` | `application-qa.yml` | Solo variables, sin valores por defecto | `log` mientras no haya servicio (`MAIL_MODE` lo cambia) |
| `pdn` | `application-pdn.yml` | Solo variables, sin valores por defecto | `smtp`, fijo |

El perfil `dev` reemplaza a `local` (ADR-001, sección 5); `qa` y `pdn` no tienen valores por defecto, para que una variable olvidada impida arrancar.

### 5. Correo por modo

`MailConfiguration` elige la implementación de `MailSenderService` por `app.mail.mode`:

- `log`: `LogMailSenderAdapter` (subproyecto `:mail-log`) no envía nada y escribe en el log el destinatario, el asunto y el texto con el enlace, en `boundedElastic`.
- `smtp`: el envío real. No se implementa hasta que el ADR de despliegue elija el proveedor, así que hoy `pdn` no arranca. Cuando exista, se agrega su adaptador sin tocar el caso de uso.
- Cualquier otro valor, o ninguno, impide arrancar. Así un enlace nunca se pierde sin aviso.

Mailpit, el buzón de prueba opcional de ADR-001, sección 6, no se agrega por ahora.

## Alternativas consideradas

| Alternativa | Por qué no |
|---|---|
| Provisión con una migración SQL de Flyway | Una migración no puede enviar el correo ni leer el nombre y el correo sin dejarlos en el repositorio. |
| Endpoint de instalación (`POST /setup`) | Expone una vía de alta sin autenticación y obliga a protegerla; el arranque no expone nada. |
| Escuchar `ApplicationReadyEvent` y suscribirse | El servidor ya estaría atendiendo solicitudes, y la suscripción propia rompería igual la regla. |
| Dejar la emisión del enlace para `FR-ACC-002` | El enlace enviado por `FR-ACC-009` no serviría hasta entonces y su prueba no podría comprobar nada guardado. |
| Hash del token con Argon2id | Es lento a propósito para contraseñas que eligen las personas; un token de 256 bits ya es imposible de adivinar. |
| Nombre de la organización en una variable (`INITIAL_ORGANIZATION_NAME`) | SPEC solo pide nombre y correo del administrador para instalar; el nombre es parte del perfil del negocio. |
| Actor de auditoría igual al propio administrador | Diría que el administrador hizo algo que hizo la instalación. |
| Conservar el perfil `local` y agregar `qa` y `pdn` | El responsable pidió `dev`, `qa` y `pdn`; dos nombres para el mismo ambiente confunden. |
| Enviar correos reales en `qa` | Todavía no hay servicio de correo; el modo se puede cambiar con `MAIL_MODE` cuando lo haya. |

## Consecuencias

**Positivas**

- El flujo del administrador es el mismo en los tres ambientes. Solo cambia por dónde sale el enlace.
- Nadie, ni siquiera quien tenga la base, puede usar un enlace guardado: solo está su hash.
- Una instalación mal configurada falla al arrancar, con un mensaje claro, en lugar de quedar sin administrador.

**Negativas y riesgos**

- `pdn` no arranca hasta que se implemente el envío real (`smtp`), con el ADR de despliegue.
- Si el enlace vence antes de que exista la recuperación (`FR-ACC-002`), no hay forma de pedir otro sin intervenir la base. *Resuelto el 2026-12-15:* con `FR-ACC-002`, el administrador pide otro enlace con "Olvidé mi contraseña".
- Dos instancias que arranquen a la vez sobre una base vacía competirían por la provisión: la segunda falla por el correo único y se deshace. El MVP corre en una sola instancia.

## Seguimiento

- Plan de ejecución: [FR-ACC-009-backend.md](../planes/FR-ACC-009-backend.md).
- ADR-001 (secciones 5 y 6), ADR-003, ADR-004, `MODELO-LOGICO.md`, PROJECT_RULES, los README, el glosario y la guía senior se actualizaron con este ADR.
