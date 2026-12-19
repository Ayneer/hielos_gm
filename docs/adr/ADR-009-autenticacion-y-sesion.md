# ADR-009 · Autenticación y sesión con token opaco en cookie

**Estado:** aceptado  
**Fecha:** 2026-12-17  
**Amplía:** [ADR-001](ADR-001-arquitectura-base.md) (deja la autenticación y la sesión para un ADR propio) y [ADR-003](ADR-003-almacenamiento-contrasenas.md) (la comprobación de la contraseña al iniciar sesión).  
**Cambios:** 2026-12-17, el cuerpo del 200 va dentro del sobre `data` de [ADR-010](ADR-010-sobre-de-respuesta.md); su contenido no cambia. 2026-12-17, `FR-ACC-003` fija la vigencia sin renovación, agrega la sección 6 (lectura de la sesión, cierre y restablecimiento de la contraseña) y el endpoint `GET /auth/session`. 2026-12-17, la sección 6 precisa cómo el frontend guarda la sesión en memoria, protege sus rutas y vuelve al ingreso cuando la sesión termina (plan de [FR-ACC-003, frontend](../planes/FR-ACC-003-frontend.md)). 2026-12-18, se agrega la sección 7: el filtro deja también al solicitante (`RequesterValue`, con los roles de la sesión) para que cada módulo decida qué rol piden sus casos de uso sin depender de `access`, y las sedes del usuario en la respuesta pasan a `FR-ORG-002` (plan de [FR-ORG-003, backend](../planes/FR-ORG-003-backend.md)). 2026-12-19, el ingreso y `GET /auth/session` agregan `sites`, las sedes que ve el usuario, y el solicitante dice qué sedes ve (`canSee`); la sede activa de cada solicitud se decide en [ADR-011](ADR-011-sede-activa.md) (plan de [FR-ORG-002, backend](../planes/FR-ORG-002-backend.md)).  
**Requisitos relacionados:** [FR-ACC-001](../requisitos/01-acceso-sedes.md#fr-acc-001--inicio-de-sesión), [FR-ACC-003](../requisitos/01-acceso-sedes.md#fr-acc-003--sesión-y-cierre), [NFR-SEC-001](../requisitos/00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas), [NFR-SEC-002](../requisitos/00-no-funcionales.md#nfr-sec-002--autorización-verificada-en-servidor)

Los términos técnicos de este documento se definen en el [glosario técnico](../GLOSARIO-TECNICO.md).

## Contexto

[SPEC](../SPEC.md) pide que todo usuario interno inicie sesión con correo y contraseña, que la sesión dure al menos 24 horas y que al cerrarla su token deje de servir (`FR-ACC-003`). [MODELO-LOGICO](../MODELO-LOGICO.md) ya prevé la entidad `Session` (`id`, `userId`, `createdAt`, `expiresAt`, `revokedAt?`, `refreshTokenHash`) y los endpoints `POST /auth/login`, `POST /auth/logout` y `POST /auth/refresh`. [ADR-001](ADR-001-arquitectura-base.md) deja para este ADR dónde vive el token en el navegador, y [ADR-003](ADR-003-almacenamiento-contrasenas.md) ya decidió cómo se comprueba una contraseña (`PasswordHasherService.passwordMatchesHash`).

Faltaba decidir: qué token se usa, dónde lo guarda el navegador, cuánto dura, qué responde un ingreso rechazado y qué parte llega con cada requisito.

## Decisión

### 1. Token opaco guardado como hash

- Al iniciar sesión se crea una fila en `access.session` y un token aleatorio de 256 bits en Base64 para URL sin relleno (43 caracteres), como el de los enlaces de [ADR-006](ADR-006-administrador-inicial-y-enlaces.md#3-enlaces-de-contraseña). Solo se guarda su SHA-256 en hexadecimal (`token_hash`).
- No se usa JWT ni token de refresco: cada solicitud con sesión busca el hash en la base. Revocar es poner `revoked_at`, y deja de servir al instante.
- `Session.refreshTokenHash` de MODELO-LOGICO pasa a llamarse `tokenHash`, y `POST /auth/refresh` sale de la lista de endpoints (cambio de modelo aprobado el 2026-12-17).

### 2. Cookie `HttpOnly`

- El token viaja en la cookie `HGM_SESSION` con `HttpOnly`, `Secure`, `SameSite=Strict`, `Path=/api` y `Max-Age` igual a la vigencia. El JavaScript del frontend nunca lo lee ni lo guarda, así que no entra en `BrowserStorageService` ([ADR-001, sección 2](ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture)).
- El frontend y la API comparten origen (en desarrollo, por `proxy.conf.json`), y `SameSite=Strict` impide que otro sitio envíe la cookie, así que no hace falta un token CSRF aparte.

### 3. Vigencia

- La sesión vence 24 horas después de creada (`expiresAt = createdAt + 24 h`), el mínimo que pide SPEC. La vigencia es una constante del dominio, no una variable de entorno.
- No se renueva mientras se usa (decisión de `FR-ACC-003`, 2026-12-17): leer la sesión no escribe nada, y al cumplir las 24 horas hay que iniciar sesión de nuevo. Renovarla sumaría una escritura en cada solicitud sin que SPEC lo pida.

### 4. Inicio de sesión (`FR-ACC-001`)

- `POST /api/v1/auth/login` con `{ email, password }`. Sin `Idempotency-Key`, como los endpoints de [FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo): repetir el ingreso solo crea otra sesión.
- Éxito: 200 con la cookie y el cuerpo `{ user: { id, name, email }, roles: [{ name, scope, siteId }], sites: [{ id, name }], expiresAt }`, dentro del sobre `data` de [ADR-010](ADR-010-sobre-de-respuesta.md). Los roles son las asignaciones activas del usuario; hoy solo existe `ADMINISTRATOR` con alcance de organización. `sites` son las sedes activas que ve el usuario, por nombre, para elegir la sede activa ([ADR-011](ADR-011-sede-activa.md), precisión del 2026-12-19).
- Rechazo: correo sin cuenta, contraseña incorrecta o usuario no activo responden igual, 401 con el código `INVALID_CREDENTIALS`, el título "Correo o contraseña incorrectos" y el texto "El correo o la contraseña no son correctos.", para no revelar qué correos tienen cuenta. Si el correo no tiene cuenta, igual se calcula un Argon2id contra un hash fijo, para que el tiempo de respuesta no lo delate.
- Las reglas de contraseña de `FR-ACC-002` no se aplican al iniciar sesión. Un correo sin forma válida o una contraseña vacía son `INVALID_REQUEST` (400); una contraseña de más de 128 caracteres se rechaza como `INVALID_CREDENTIALS` sin calcular el hash.
- Hoy "no activo" es `PENDING_PASSWORD`. El estado de inhabilitado llega con `FR-ACC-004`, y `User.canSignIn()` lo cubrirá sin cambiar el caso de uso.
- No se audita el ingreso: no es un cambio sensible ([FR-ACC-008](../requisitos/01-acceso-sedes.md#fr-acc-008--auditoría-de-cambios-sensibles)) y la fila de `access.session` ya registra quién entró y cuándo.

### 5. Qué llega con cada requisito

- `FR-ACC-001`: tabla `access.session`, crear la sesión y la cookie.
- `FR-ACC-003`: leer la cookie en cada solicitud (filtro de WebFlux), rechazar la sesión vencida o revocada, `GET /auth/session` y `POST /auth/logout` (sección 6).
- `FR-ACC-007` y `NFR-SEC-002`: exigir permisos en cada endpoint, sobre la sesión que ya exige el filtro de `FR-ACC-003`. Spring Security se evalúa ahí, no antes.

### 6. Sesión en cada solicitud y cierre (`FR-ACC-003`)

- `SessionWebFilter` (un `WebFilter` en `entrypoint.api.access`) lee la cookie `HGM_SESSION` en toda ruta `/api/**`, salvo las públicas: `/auth/login`, `/auth/logout`, `/auth/password-recovery` y `/auth/password-reset`. Rechaza por defecto, así que una ruta nueva exige sesión salvo que se agregue a esa lista.
- La sesión sirve si está abierta (`revoked_at` vacío), no cumplió sus 24 horas y su usuario puede iniciar sesión (`User.canSignIn()`). Si no hay cookie, el token no tiene sesión o la sesión no sirve, responde 401 con el código `SESSION_INVALID`, el título "Sesión no válida" y el texto "Tu sesión terminó. Inicia sesión de nuevo.", igual en todos los casos y antes de llegar a la ruta. Si sirve, el filtro la deja en los atributos de la solicitud para la ruta.
- `GET /api/v1/auth/session` devuelve en `data` el usuario, sus roles y el vencimiento, lo mismo que el ingreso, para que el frontend recupere la sesión al recargar la página sin leer la cookie.
- `POST /api/v1/auth/logout` llena `revoked_at` si la sesión de la cookie sigue abierta y responde siempre 204 con la cookie borrada (`Max-Age=0`), también sin cookie o con una sesión ya cerrada o vencida. No exige sesión ni `Idempotency-Key`, y no se audita, como el ingreso.
- Restablecer la contraseña (`FR-ACC-002`) cierra, en la misma transacción, todas las sesiones abiertas del usuario: quien recupera una cuenta comprometida deja fuera a quien usaba la contraseña anterior.
- Las filas de sesiones vencidas o cerradas no se borran por ahora; una limpieza periódica queda pendiente.
- En el frontend (precisión del 2026-12-17), la sesión vive solo en memoria, en `CurrentSessionService` (`core/session`), con el usuario, sus roles y el vencimiento; nada de ella va al almacenamiento del navegador. `sessionRequiredGuard` exige una sesión vigente para todo lo que abre `MainLayout` y, si no la tiene en memoria, la lee con `GET /auth/session`; `noSessionGuard` devuelve a `/` desde el ingreso y la recuperación de la contraseña cuando hay sesión. Los enlaces del correo abren aunque haya sesión.
- La pantalla vuelve al ingreso cuando la sesión termina sola: al llegar `expiresAt` pregunta al backend, y `sessionExpiredInterceptor` atiende el 401 `SESSION_INVALID` de cualquier otra ruta. El ingreso muestra entonces el `detail` del backend. Cerrar sesión desde el encabezado llama a `POST /auth/logout` y abre el ingreso sin aviso; sin respuesta del backend, la sesión sigue abierta.

### 7. Quién pide en cada solicitud (`FR-ORG-003`)

- Precisión del 2026-12-18 (decisión del responsable): además de la sesión, `SessionWebFilter` deja en los atributos de la solicitud un `RequesterValue(userId, organizationId, roles)` de `model.shared.value`. `roles` son los `RoleAssignmentValue` de la sesión tal como llegan; el filtro no los interpreta. Por eso `RoleAssignmentValue` y `RoleScope` viven en `model.shared`, no en `model.access`.
- Los handlers de cualquier módulo lo leen con `Requesters.current` o `Requesters.require` (`entrypoint.api.shared`) y lo pasan en el comando. Cada módulo decide en sus casos de uso qué rol necesita: el caso de uso declara su rol (`REQUIRED_ROLE`) y llama a `requester.requireOrganizationRole(...)`, que lanza `AccessDeniedException` si el solicitante no tiene ese rol con alcance de organización; la API responde con 403 y el código `ACCESS_DENIED` ("Sin permiso", "No tienes permiso para esta acción."). Así, un rol nuevo no obliga a cambiar el filtro ni el solicitante. La organización y el actor de la idempotencia y de la auditoría también salen del solicitante, ya no llegan sueltos en el comando.
- Por qué un tipo compartido: `access` ya usa a `organization` (la provisión del administrador inicial llama a `CreateOrganizationUseCase`). Si un handler de `organization` leyera `SessionWebFilter.currentSession` o `FindCurrentSessionResult`, habría un ciclo entre módulos y un uso de un entry point ajeno, que rechazan las reglas `moduleCycles` y `modulePublicApi` de `NFR-MNT-002`. Con `RequesterValue` en `shared`, ningún módulo depende de otro para saber quién pide.
- Alternativas descartadas: invertir la dependencia para que `organization` orqueste la instalación y llame a `access`, que obliga a rehacer `FR-ACC-009` y deja a `access` sin poder usar nunca a `organization`; y mover el filtro a `entrypoint.api.shared`, que solo funciona con una interfaz más que `access` implemente y con el mismo tipo neutro.
- Los permisos del catálogo y la sede de cada acción llegan con `FR-ACC-007`, que amplía el solicitante sin cambiar cómo llega a los casos de uso.
- Precisión del 2026-12-19 (`FR-ORG-002`, frontend): `UserSession` trae `sites` (`VisibleSite`) del ingreso y de `GET /auth/session`. La sesión sigue solo en memoria; la sede activa no es parte de ella y la guarda `ActiveSiteService` por pestaña ([ADR-011](ADR-011-sede-activa.md)). Olvidar la sesión, al cerrarla o al terminar, borra la sede guardada.
- Precisión del 2026-12-19 (`FR-ORG-002`): `RequesterValue.canSee(siteId)` dice si el solicitante ve una sede: un rol de organización ve todas las de su organización y un rol de sede, solo la suya. La sede activa no va en el solicitante: llega en el encabezado `X-Site-Id` y la comprueba `FindSiteUseCase` ([ADR-011](ADR-011-sede-activa.md)).

## Alternativas consideradas

| Alternativa | Por qué no |
|---|---|
| JWT de acceso corto con token de refresco | Cerrar sesión no invalida un JWT ya emitido sin una lista de revocados, y suma firma, rotación de claves y el endpoint de refresco. Para un negocio pequeño, buscar el hash en PostgreSQL cuesta poco. |
| Token en `localStorage` o `sessionStorage` con encabezado `Authorization` | Cualquier script inyectado lo puede leer. Solo en memoria obliga a iniciar sesión de nuevo al recargar la página. |
| Spring Session con Redis | Agrega un servicio más que operar, sin necesidad. |
| Respuestas distintas para correo inexistente o usuario sin contraseña | Revelan qué correos tienen cuenta. |

## Consecuencias

- Cada solicitud con sesión hace una consulta por índice único; aceptable para el volumen del MVP.
- La cookie `Secure` funciona en `http://localhost` en los navegadores actuales; en `qa` y `pdn` exige HTTPS.
- La API no puede servir a otro origen con cookies sin revisar CORS y `SameSite`; hoy no hace falta.
- No hay límite de intentos fallidos. SPEC no lo pide; queda como riesgo para el ADR de despliegue o un requisito nuevo.

## Seguimiento

- Hecho (2026-12-17, [plan de FR-ACC-001, backend](../planes/FR-ACC-001-backend.md)): [MODELO-LOGICO](../MODELO-LOGICO.md) cambia `Session.refreshTokenHash` por `tokenHash` y quita `POST /auth/refresh`. El inicio de sesión vive en `SignInUseCase`, la tabla `access.session` (`V5__create_session.sql`), `SecureRandomSessionTokenAdapter` (subproyecto `:password-token`), `SessionR2dbcAdapter` y la ruta `POST /api/v1/auth/login` de `AccessRouterRest`, con el código `INVALID_CREDENTIALS` en [ADR-005](ADR-005-errores-api-y-shared-por-capa.md).
- Hecho (2026-12-17, [plan de FR-ACC-001, frontend](../planes/FR-ACC-001-frontend.md)): la pantalla `/auth/login` (`SignInPage`) llama a `POST /auth/login` con `SessionsHttpService`, que revela la contraseña solo para armar el cuerpo y no lee ni guarda nada de la sesión; al entrar abre `/`. Guardar en memoria el usuario y sus roles queda para `FR-ACC-003`, que debe leer la sesión vigente también al recargar la página.
- Hecho (2026-12-17, [plan de FR-ACC-003, backend](../planes/FR-ACC-003-backend.md)): `SessionWebFilter`, `FindCurrentSessionUseCase`, `SignOutUseCase`, las rutas `GET /api/v1/auth/session` y `POST /api/v1/auth/logout`, el cierre de sesiones en `ResetPasswordUseCase` y el código `SESSION_INVALID` en [ADR-005](ADR-005-errores-api-y-shared-por-capa.md). [MODELO-LOGICO](../MODELO-LOGICO.md) agrega `GET /auth/session`, y [ADR-004](ADR-004-estructura-scaffold-backend.md#4-nombres) acepta el sufijo `WebFilter` en la raíz de un módulo de `entrypoint`.
- Hecho (2026-12-17, [plan de FR-ACC-003, frontend](../planes/FR-ACC-003-frontend.md)): `CurrentSessionService`, `sessionRequiredGuard`, `noSessionGuard`, `sessionExpiredInterceptor`, el aviso de `SignInPage` y el botón "Cerrar sesión" de `MainLayout`, con `e2e/session.e2e.ts`.
- Hecho (2026-12-18, [plan de FR-ORG-003, frontend](../planes/FR-ORG-003-frontend.md)): el frontend lee los roles de la sesión en memoria con `UserSession.hasOrganizationRole`; `MainLayout` muestra "Sedes" solo al Administrador de la organización y `administratorRequiredGuard` protege `/sites`. El backend sigue decidiendo con el 403 `ACCESS_DENIED` de la sección 7.
- `FR-ACC-011` (sesiones abiertas) y `FR-ACC-012` (aviso por correo de cada nuevo ingreso), agregados a SPEC el 2026-12-17, guardan el `User-Agent` de cada sesión, listan y cierran las sesiones del usuario y envían el aviso; se deciden con su plan.
- `FR-ACC-004` agrega el estado inhabilitado y su prueba de ingreso rechazado.
