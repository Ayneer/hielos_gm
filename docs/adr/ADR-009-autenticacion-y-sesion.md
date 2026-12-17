# ADR-009 · Autenticación y sesión con token opaco en cookie

**Estado:** aceptado  
**Fecha:** 2026-12-17  
**Amplía:** [ADR-001](ADR-001-arquitectura-base.md) (deja la autenticación y la sesión para un ADR propio) y [ADR-003](ADR-003-almacenamiento-contrasenas.md) (la comprobación de la contraseña al iniciar sesión).  
**Cambios:** 2026-12-17, el cuerpo del 200 va dentro del sobre `data` de [ADR-010](ADR-010-sobre-de-respuesta.md); su contenido no cambia.  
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
- Si después se quiere renovar la sesión mientras se usa, se decide con `FR-ACC-003`.

### 4. Inicio de sesión (`FR-ACC-001`)

- `POST /api/v1/auth/login` con `{ email, password }`. Sin `Idempotency-Key`, como los endpoints de [FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo): repetir el ingreso solo crea otra sesión.
- Éxito: 200 con la cookie y el cuerpo `{ user: { id, name, email }, roles: [{ name, scope, siteId }], expiresAt }`, dentro del sobre `data` de [ADR-010](ADR-010-sobre-de-respuesta.md). Los roles son las asignaciones activas del usuario; hoy solo existe `ADMINISTRATOR` con alcance de organización. Las sedes llegan con `FR-ORG-003`.
- Rechazo: correo sin cuenta, contraseña incorrecta o usuario no activo responden igual, 401 con el código `INVALID_CREDENTIALS`, el título "Correo o contraseña incorrectos" y el texto "El correo o la contraseña no son correctos.", para no revelar qué correos tienen cuenta. Si el correo no tiene cuenta, igual se calcula un Argon2id contra un hash fijo, para que el tiempo de respuesta no lo delate.
- Las reglas de contraseña de `FR-ACC-002` no se aplican al iniciar sesión. Un correo sin forma válida o una contraseña vacía son `INVALID_REQUEST` (400); una contraseña de más de 128 caracteres se rechaza como `INVALID_CREDENTIALS` sin calcular el hash.
- Hoy "no activo" es `PENDING_PASSWORD`. El estado de inhabilitado llega con `FR-ACC-004`, y `User.canSignIn()` lo cubrirá sin cambiar el caso de uso.
- No se audita el ingreso: no es un cambio sensible ([FR-ACC-008](../requisitos/01-acceso-sedes.md#fr-acc-008--auditoría-de-cambios-sensibles)) y la fila de `access.session` ya registra quién entró y cuándo.

### 5. Qué llega con cada requisito

- `FR-ACC-001`: tabla `access.session`, crear la sesión y la cookie.
- `FR-ACC-003`: leer la cookie en cada solicitud (filtro de WebFlux), rechazar la sesión vencida o revocada y `POST /auth/logout`.
- `FR-ACC-007` y `NFR-SEC-002`: exigir sesión y permisos en cada endpoint. Spring Security se evalúa ahí, no antes.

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
- `FR-ACC-003` agrega la lectura de la cookie, el rechazo de sesiones vencidas o revocadas y el cierre.
- `FR-ACC-004` agrega el estado inhabilitado y su prueba de ingreso rechazado.
