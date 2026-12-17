# Plan ejecutado — FR-ACC-001 · Inicio de sesión

**Requisito:** [FR-ACC-001](../requisitos/01-acceso-sedes.md#fr-acc-001--inicio-de-sesión)  
**Parte:** backend  
**Fecha:** 2026-12-17  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Un usuario activo con correo y contraseña válidos accede a sus sedes y funciones; si no, se rechaza.

Parte backend: autenticación. Pruebas: credenciales válidas, inválidas y usuario inhabilitado.

## Dependencias

- [FR-ACC-009](../requisitos/01-acceso-sedes.md#fr-acc-009--administrador-inicial), backend: hecho. Crea el usuario, el rol `ADMINISTRATOR` y su asignación de organización.
- [FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo), backend: hecho. Guarda la contraseña (hash Argon2id) y deja al usuario `ACTIVE`.
- [NFR-SEC-001](../requisitos/00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas), backend: hecho. `PasswordHasherService.passwordMatchesHash` y `RawPasswordValue`.
- [ADR-009](../adr/ADR-009-autenticacion-y-sesion.md): aceptado con este plan (responsable, 2026-12-17).

## Decisiones aprobadas (responsable, 2026-12-17)

| Tema | Decisión | Motivo |
|---|---|---|
| Token | Opaco: 256 bits de `SecureRandom` en Base64 para URL; solo se guarda su SHA-256 en `access.session`. Sin JWT ni token de refresco. | Cerrar sesión, inhabilitar o quitar un rol actúa al instante, sin clave secreta que custodiar ([ADR-009](../adr/ADR-009-autenticacion-y-sesion.md)). |
| Dónde viaja | Cookie `HGM_SESSION` con `HttpOnly`, `Secure`, `SameSite=Strict`, `Path=/api` y `Max-Age` igual a la vigencia. | El JavaScript nunca lee el token; con `SameSite=Strict` y un solo origen no hace falta token CSRF. |
| Vigencia | 24 horas fijas desde el ingreso. | El mínimo de SPEC; la renovación, si se quiere, se decide con `FR-ACC-003`. |
| Rechazo | Correo sin cuenta, contraseña incorrecta o usuario no activo responden igual: 401 `INVALID_CREDENTIALS`, "El correo o la contraseña no son correctos.". Sin cuenta, igual se calcula un Argon2id contra un hash fijo. | No revela qué correos tienen cuenta, ni por la respuesta ni por el tiempo. |
| Usuario no activo | Hoy es `PENDING_PASSWORD`; el estado inhabilitado llega con `FR-ACC-004` y `User.canSignIn()` lo cubrirá. | No inventar el estado antes de su requisito. |
| Respuesta | 200 con `{ user: { id, name, email }, roles: [{ name, scope, siteId }], expiresAt }`. | Las "funciones" son los roles activos del usuario; las sedes llegan con `FR-ORG-003`. |
| Límites | Correo sin forma válida, contraseña vacía o cuerpo ausente: `INVALID_REQUEST` (400). Contraseña de más de 128 caracteres: `INVALID_CREDENTIALS` sin calcular el hash. Las reglas de contraseña de `FR-ACC-002` no se aplican. | Ninguna contraseña guardada pasa de 128 caracteres. |
| Auditoría e idempotencia | No se audita el ingreso ni se exige `Idempotency-Key`. | No es un cambio sensible; la fila de `access.session` ya registra quién entró y cuándo. |
| Modelo | En `MODELO-LOGICO`, `Session.refreshTokenHash` pasa a `tokenHash` y se quita `POST /auth/refresh`. | No hay token de refresco. |

## Tareas

1. [x] Registrar ADR-009 y este plan.
2. [x] Crear la rama local `feat/FR-ACC-001-backend` desde `main` (`6c40aac`).
3. [x] Escribir primero las pruebas y comprobar que fallan.
4. [x] Implementar el modelo, el caso de uso, los adaptadores, la migración y el punto de entrada hasta que pasen.
5. [x] Actualizar OpenAPI, la ficha (y notas en `FR-ACC-003` y `FR-ACC-004`), ADR-001, ADR-003, ADR-004, ADR-005, el índice de ADR, MODELO-LOGICO, PROJECT_RULES, el glosario, la guía senior y los README.
7. [x] Agregar `INVALID_CREDENTIALS` a `ApiErrorCode` del frontend, porque su prueba exige la misma lista que OpenAPI.
6. [x] Ejecutar `./gradlew clean build` completo.
8. [x] Revisión del responsable (2026-12-17): la comprobación del hash SHA-256 sale de `PasswordLinkTokenValue.isHash` a `model.access.value.utils.HashUtils.isSha256Hex`, en el nuevo paquete `value/utils` (clases `final` `*Utils` con solo métodos estáticos; precisión de ADR-007 y regla `modelPieces`). Cada caso de uso pasa a su propia carpeta, `usecase/<module>/<useCase>/` con su `Command`, `Query` y `Result`, en todos los módulos (precisión de ADR-004 y nueva regla `useCaseFolder`). Se aclara que el hash fijo de `SignInUseCase` solo iguala el tiempo: aunque una contraseña coincidiera con él, no hay usuario que entre (prueba `matchingFixedHashWithoutUserIsRejected`). En cada módulo de `entrypoint`, los `Request` pasan a la carpeta `request` y los `Response` a `response`, y en la raíz solo quedan el `RouterRest` y el `Handler` (precisión de ADR-004 y nueva regla `entryPointFolders`). Toda respuesta exitosa con cuerpo va en el sobre `{ data }` ([ADR-010](../adr/ADR-010-sobre-de-respuesta.md)): `ApiResponse` en `entrypoint.api.shared`, `POST /auth/login` responde `{ data: SignInResponse }`, el OpenAPI lo describe y el frontend recibe `ApiResponse<T>` y `unwrapData()` en `core/http`.

## Diseño

```text
domain/model/.../model/access/
├── entity/Session.java                   openFor(userId, tokenHash, now): vence 24 h después
├── value/SessionTokenValue.java          el token y su SHA-256; se imprime como ***
├── value/utils/HashUtils.java            isSha256Hex: la forma del hash de los tokens (revisión del 2026-12-17)
├── value/RoleAssignmentValue.java        nombre del rol, alcance y sede de una asignación activa
├── exception/InvalidCredentialsException.java
├── gateways/repository/SessionRepository.java   create(session)
├── gateways/repository/RoleRepository.java      + findActiveAssignmentsOfUser(userId)
└── gateways/service/SessionTokenService.java    generateToken()
domain/model/.../model/shared/enums/ErrorCode.java     + INVALID_CREDENTIALS
domain/usecase/.../usecase/access/
└── signin/SignInUseCase.java             + SignInCommand (la contraseña se imprime como ***) y SignInResult
infrastructure/driven-adapters/
├── password-token/.../SecureRandomSessionTokenAdapter.java
└── r2dbc-postgresql/.../access/          SessionR2dbcAdapter y la consulta de roles en RoleR2dbcAdapter
applications/app-service/.../db/migration/V5__create_session.sql
infrastructure/entry-points/reactive-web/.../entrypoint/api/
├── access/AccessRouterRest.java          + POST /api/v1/auth/login
├── access/AccessHandler.java             signIn: 200 con la cookie HGM_SESSION
├── access/request/SignInRequest.java     se imprime con ***
├── access/response/SignInResponse.java
└── shared/ApiErrorHandler.java           401 y textos en español de INVALID_CREDENTIALS
```

El flujo de `SignInUseCase` es: rechazar sin calcular el hash una contraseña de más de 128 caracteres, buscar el usuario por correo, comprobar la contraseña con Argon2id (contra un hash fijo si no hay usuario o no tiene contraseña), rechazar si no coincide o el usuario no puede iniciar sesión, generar el token, guardar la sesión con su hash y devolver el usuario, sus roles activos, el token y el vencimiento.

## Criterios de aceptación y pruebas

| Criterio | Prueba que lo demuestra |
|---|---|
| Un usuario activo con correo y contraseña válidos accede (sesión de 24 horas, solo el hash del token) | `SignInTests.validCredentialsSignIn`, `SignInTests.eachSignInOpensSession`, `SignInUseCaseTests.validCredentialsOpenSession`, `SessionTests.opensForTwentyFourHours` |
| … a sus sedes y funciones (roles activos en la respuesta) | `SignInTests.validCredentialsSignIn`, `AccessHandlerTests.signInAnswersSessionCookie`, `RoleAssignmentValueTests` |
| El token solo viaja en la cookie `HttpOnly`, `Secure`, `SameSite=Strict`, `Path=/api` | `SignInTests.validCredentialsSignIn`, `AccessHandlerTests.signInAnswersSessionCookie`, `SecureRandomSessionTokenAdapterTests`, `SessionTokenValueTests` |
| Credenciales inválidas: contraseña incorrecta | `SignInTests.wrongPasswordIsRejected`, `SignInUseCaseTests.wrongPasswordIsRejected` |
| Credenciales inválidas: correo sin cuenta, con la misma respuesta y el mismo cálculo | `SignInTests.unknownEmailIsRejectedTheSameWay`, `SignInUseCaseTests.unknownEmailIsRejectedTheSameWay`, `SignInUseCaseTests.fixedHashIsArgon2id` |
| Usuario inhabilitado (hoy, el que no puede iniciar sesión: `PENDING_PASSWORD`) | `SignInTests.userWhoCannotSignInIsRejected`, `SignInUseCaseTests.inactiveUserIsRejected` |
| Límites: contraseña de 128 y de más de 128 caracteres | `SignInUseCaseTests.longestPasswordIsChecked`, `SignInUseCaseTests.tooLongPasswordIsRejectedWithoutHashing`, `SignInTests.wrongPasswordIsRejected` |
| Solicitudes mal formadas | `SignInTests.malformedSignInIsRejected`, `AccessHandlerTests.signInWithoutValidDataIsRejected` |
| 401 con código y textos en español | `AccessHandlerTests.signInRejectedAnswersUnauthorized`, `ApiErrorHandlerTests`, `InvalidCredentialsExceptionTests`, `ErrorCodeTests` |
| La contraseña y el token no quedan en la base ni en el log | `SignInTests.validCredentialsSignIn`, `SignInUseCaseTests.textsAreMasked`, `AccessHandlerTests.signInRequestIsMasked` |

## Comandos y resultados

- Antes de implementar, `./gradlew compileTestJava`: falló por las clases que aún no existían (`Session`, `SessionTokenValue`, `SignInUseCase`, etc.), como se esperaba.
- `./gradlew clean build`: correcto. 641 pruebas (`model` 252, `usecase` 65, `password-token` 17, `reactive-web` 47, `app-service` 246 y el resto sin cambios), cobertura de líneas 100 % y de ramas 100 %.
- Revisión (tarea 8): `./gradlew clean build` correcto otra vez. 657 pruebas (`app-service` 253, `model` 260, `usecase` 66, `password-token` 17, `reactive-web` 47, `password-hasher` 7, `mail-log` 4, `request-fingerprint` 3), cobertura de líneas 100 % y de ramas 100 %.
- Avisos del editor (revisión): `Parameter.fromOrEmpty` de Spring está en desuso desde la versión 6.0; `UserR2dbcAdapter` y `PasswordResetTokenR2dbcAdapter` pasan ahora los valores opcionales con `io.r2dbc.spi.Parameters.in(R2dbcType, valor)`. En `SignInUseCase`, `Boolean.TRUE::equals` y una lambda evitan los avisos de nulos del editor. `./gradlew clean build` volvió a pasar con las mismas 657 pruebas y 100 % de cobertura.
- Carpetas `request` y `response` en `entrypoint` (revisión): `./gradlew clean build` correcto con 661 pruebas (`app-service` 257, con las 4 muestras nuevas de `entryPointFolders`) y 100 % de líneas y de ramas.
- Sobre `{ data }` (ADR-010): `./gradlew clean build` correcto con 663 pruebas (`reactive-web` 49, con `ApiResponseTests`) y 100 % de líneas y de ramas. Frontend: `npm run lint` correcto y `ng test --coverage` con 669 pruebas y 100 % de cobertura (`api-response.spec.ts`).
- Frontend: `ng test` (667 pruebas) y `npm run lint` correctos con `INVALID_CREDENTIALS` en `ApiErrorCode`. No se corrieron el build de producción ni las pruebas de principio a fin, porque solo cambió la lista de códigos.

## Pendientes y riesgos

- **Límite de intentos fallidos.** SPEC no lo pide y nada frena a quien pruebe muchas contraseñas; cada intento cuesta un Argon2id. Queda para el ADR de despliegue o un requisito de seguridad.
- **La sesión aún no se lee.** Ninguna ruta exige sesión todavía. Leer la cookie, rechazar sesiones vencidas o revocadas y `POST /auth/logout` llegan con [FR-ACC-003](../requisitos/01-acceso-sedes.md#fr-acc-003--sesión-y-cierre); exigirla en cada ruta, con `FR-ACC-007` y `NFR-SEC-002`.
- **Sesiones al cambiar la contraseña.** Restablecer la contraseña (`FR-ACC-002`) no cierra las sesiones abiertas; conviene decidirlo con `FR-ACC-003`.
- **Usuario inhabilitado.** El estado llega con [FR-ACC-004](../requisitos/01-acceso-sedes.md#fr-acc-004--inhabilitar-usuarios); su prueba de ingreso rechazado debe agregarse allí.
- **Sesiones vencidas.** Las filas de `access.session` no se borran; una limpieza periódica puede decidirse con `FR-ACC-003`.
- **Cookie `Secure` en `qa` y `pdn`.** Exige HTTPS; queda para el ADR de despliegue.
- **Hash fijo.** `SignInUseCase.UNKNOWN_USER_PASSWORD_HASH` usa los parámetros de ADR-003; si estos suben, hay que regenerarlo para que el tiempo siga igual.
- Fuera de alcance: la pantalla de ingreso (frontend de `FR-ACC-001`).

## Commit sugerido

```
git commit -m "feat(FR-ACC-001): add sign-in with opaque session cookie"
```
