# Plan ejecutado — FR-ACC-002 · Crear y recuperar contraseña por correo

**Requisito:** [FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo)  
**Parte:** backend  
**Fecha:** 2026-12-15  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Enlace de un solo uso, válido 30 minutos y almacenado de forma segura; usado o vencido no sirve.

Parte backend: emisión, almacenamiento con hash y consumo del enlace. Pruebas: enlace vigente, usado y vencido.

## Dependencias

- [FR-ACC-009](../requisitos/01-acceso-sedes.md#fr-acc-009--administrador-inicial), backend: hecho. Emite el enlace (`PasswordTokenService`, `PasswordResetToken`, tabla `access.password_reset_token`) y deja al administrador `PENDING_PASSWORD`.
- [NFR-SEC-001](../requisitos/00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas), backend: hecho. `PasswordHasherService` (Argon2id) y `RawPasswordValue`.
- [NFR-SEC-004](../requisitos/00-no-funcionales.md#nfr-sec-004--trazabilidad-de-acciones), [NFR-DATA-002](../requisitos/00-no-funcionales.md#nfr-data-002--consistencia-transaccional) y [NFR-UX-001](../requisitos/00-no-funcionales.md#nfr-ux-001--interfaz-en-español-y-conceptos-separados), backend: hechos.
- [ADR-006](../adr/ADR-006-administrador-inicial-y-enlaces.md) y [ADR-007](../adr/ADR-007-modelo-por-tipo-de-pieza.md): aceptados.

## Decisiones aprobadas (responsable, 2026-12-15)

| Tema | Decisión | Motivo |
|---|---|---|
| Reglas de la contraseña | Al crearla o cambiarla: al menos 8 caracteres y como máximo 128, con al menos una mayúscula, una minúscula, un número y un carácter especial. Especial es todo lo que no sea letra ni número, incluido el espacio; las letras con tilde y la ñ cuentan como letras. Al iniciar sesión no se aplican. | Pedido del responsable. El máximo evita enviar textos enormes a Argon2. |
| Solicitud de recuperación | `POST /auth/password-recovery` responde siempre 202, exista o no el correo. Aplica a usuarios `ACTIVE` y `PENDING_PASSWORD`, así el administrador inicial con el enlace vencido pide otro. | No revela qué correos tienen cuenta. |
| Enlaces anteriores | Pedir un enlace nuevo, o usar uno, anula los demás enlaces sin usar del usuario: su vencimiento pasa a ese instante. | Solo sirve el último enlace enviado. |
| Ruta del enlace de recuperación | `{APP_PUBLIC_URL}/auth/reset-password?token=…`, con su propio correo ("Restablece tu contraseña de Hielos G&M"). El de crear sigue en `/auth/create-password`. Las dos pantallas usan `POST /auth/password-reset`. | Cada pantalla dice lo que hace. |
| Auditoría | `access.reset-password` se registra solo cuando cambia el estado (`PENDING_PASSWORD` → `ACTIVE`), con el usuario como actor. | `AuditEntry` rechaza el campo contraseña y no cambia ningún otro campo. |
| Idempotencia | Los dos endpoints no exigen `Idempotency-Key`. | No hay organización ni sesión antes de iniciar sesión, y el enlace ya es de un solo uso. |
| Errores | `PASSWORD_LINK_INVALID` (usado o inexistente), `PASSWORD_LINK_EXPIRED` y `PASSWORD_TOO_WEAK`, todos con 400. Un correo sin la forma `nombre@dominio.tld` en la recuperación es `INVALID_REQUEST`. | La pantalla distingue el enlace vencido para ofrecer uno nuevo. |
| Dirección pública | `APP_PUBLIC_URL` pasa a ser obligatoria en todo arranque (`PublicUrlConfiguration`). | La recuperación puede pedirse en cualquier momento y su enlace se arma sobre esa dirección. |

## Tareas

1. [x] Registrar este plan.
2. [x] Actualizar `main` (`74ef868`) y crear la rama local `feat/FR-ACC-002-backend`.
3. [x] Escribir primero las pruebas y comprobar que fallan.
4. [x] Implementar el modelo, los casos de uso, los adaptadores y el punto de entrada hasta que pasen.
5. [x] Actualizar OpenAPI, la ficha (y la nota de `NFR-SEC-001`), ADR-003, ADR-005, ADR-006, el glosario, la guía senior y los README.
6. [x] Ejecutar `./gradlew clean build` completo.
7. [x] Revisión del responsable (2026-12-16): cada campo que guarda un colaborador conserva el sufijo de su tipo (`usersRepository`, `tokensService`, `tokensRepository`), en todo el backend; los métodos pasan a nombres declarativos (`hashReceivedToken`, `generateToken`, `markUsedIfStillValid`, `activateWithPasswordHash`, `findByTokenHash`, `markUsedIfUnused`, `revokeUnusedTokensOfUser`, `updatePasswordHashAndStatus`, `buildResetPasswordLink`, `forChangedRecord`, y fuera de `access` `hashPassword`, `passwordMatchesHash`, `saveKeyIfAbsent`, `saveResult`, `findStoredOutcome`, `captureEventTime`, `buildLink`). Nueva regla `referenceNaming` en `LayerNamingRules` con la muestra `referencewithoutsuffix`; precisión en ADR-004 (sección 4), ADR-007 y `PROJECT_RULES.md`.

## Diseño

```text
domain/model/.../model/access/
├── entity/User.java                      activateWithPasswordHash(hash): guarda el hash y deja al usuario ACTIVE
├── entity/PasswordResetToken.java        markUsedIfStillValid(now): usado → PasswordLinkInvalidException, vencido → PasswordLinkExpiredException
├── value/NewPasswordValue.java           política de contraseñas sobre RawPasswordValue
├── value/MailMessageValue.java           createPasswordRecovery: correo "Restablece tu contraseña de Hielos G&M"
├── value/PasswordLinkTokenValue.java     buildResetPasswordLink: {APP_PUBLIC_URL}/auth/reset-password?token=…
├── exception/                            PasswordLinkInvalidException, PasswordLinkExpiredException, PasswordTooWeakException
├── gateways/repository/                  UserRepository (findByEmail, findById, updatePasswordHashAndStatus),
│                                         PasswordResetTokenRepository (findByTokenHash, markUsedIfUnused,
│                                         revokeUnusedTokensOfUser)
└── gateways/service/PasswordTokenService hashReceivedToken(token): el token recibido con su SHA-256,
                                          o nada si no tiene la forma (no genera uno nuevo)
domain/model/.../model/shared/enums/ErrorCode.java     tres códigos nuevos
domain/usecase/.../usecase/access/
├── ResetPasswordUseCase.java             + ResetPasswordCommand (se imprime con ***)
└── RequestPasswordRecoveryUseCase.java   + RequestPasswordRecoveryCommand
domain/usecase/.../usecase/audit/RecordAuditCommand.java  forChangedRecord(...): auditoría de un registro cambiado
infrastructure/driven-adapters/
├── password-token/.../SecureRandomPasswordTokenAdapter.java   hashReceivedToken
└── r2dbc-postgresql/.../access/          UserR2dbcAdapter y PasswordResetTokenR2dbcAdapter (UPDATE condicional)
infrastructure/entry-points/reactive-web/.../entrypoint/api/
├── access/AccessRouterRest.java          POST /api/v1/auth/password-recovery y /password-reset
├── access/AccessHandler.java             202 y 204; un correo inválido es INVALID_REQUEST
├── access/PasswordRecoveryRequest.java, PasswordResetRequest.java (se imprime con ***)
└── shared/ApiErrorHandler.java           estado y textos en español de los tres códigos
applications/app-service/.../config/PublicUrlConfiguration.java  PublicUrlValue desde APP_PUBLIC_URL
```

El flujo de `ResetPasswordUseCase` es: calcular el SHA-256 del token recibido (`hashReceivedToken`), buscar el enlace por ese hash, `markUsedIfStillValid(now)`, validar la contraseña, marcar el enlace usado (si otro lo usó primero, `PASSWORD_LINK_INVALID`), calcular el hash Argon2id, guardar la contraseña, revocar los demás enlaces y auditar el cambio de estado. Nada se escribe antes de validar el enlace y la contraseña, y todo va en una transacción.

## Criterios de aceptación y pruebas

| Criterio | Prueba que lo demuestra |
|---|---|
| Enlace vigente: crea la contraseña | `PasswordResetTests.validLinkCreatesPassword`, `ResetPasswordUseCaseTests.validLinkCreatesPassword`, `PasswordResetTokenTests.validLinkIsUsed` |
| Enlace de un solo uso | `PasswordResetTests.usedLinkDoesNotServe`, `PasswordResetTests.concurrentUseServesOnce`, `ResetPasswordUseCaseTests.usedLinkDoesNotServe`, `ResetPasswordUseCaseTests.concurrentUseDoesNotServe`, `PasswordResetTokenTests.usedLinkDoesNotServe` |
| Válido 30 minutos; vencido no sirve | `PasswordResetTests.expiredLinkDoesNotServe`, `ResetPasswordUseCaseTests.expiredLinkDoesNotServe`, `PasswordResetTokenTests.expiredLinkDoesNotServe` (límite exacto del minuto 30) |
| Almacenado de forma segura (token y contraseña) | `PasswordResetTests.validLinkCreatesPassword` y `expiredAdministratorRecovers` (la base solo tiene hashes; ni el token ni la contraseña están en ninguna tabla ni en el log), `SecureRandomPasswordTokenAdapterTests.readKeepsTheHashOfTheToken` |
| Recuperación ("Olvidé mi contraseña") | `PasswordResetTests.expiredAdministratorRecovers`, `newLinkRevokesOldOnes`, `activeUserResetsPassword`, `unknownEmailAnswersTheSame`, `failedRecoveryEmailKeepsNothing`; `RequestPasswordRecoveryUseCaseTests` |
| Política de contraseñas | `NewPasswordValueTests`, `PasswordResetTests.weakPasswordKeepsLink`, `ResetPasswordUseCaseTests.weakPasswordKeepsLink` |
| Errores con código estable | `AccessHandlerTests`, `ApiErrorHandlerTests`, `ErrorCodeTests`, `PasswordResetTests.malformedRecoveryIsRejected` |

## Resultado

- `./gradlew clean build`: correcto. 594 pruebas (`model` 230, `usecase` 57, `password-token` 13, `reactive-web` 40, `app-service` 240 y el resto sin cambios), cobertura de líneas 100 % y de ramas 100 %. Se repitió después de la revisión de nombres del 2026-12-16 (tarea 7).
- Frontend: los tres códigos se agregaron a `ApiErrorCode`, porque `api-error-contract.spec.ts` exige la misma lista que OpenAPI.

## Pendientes y riesgos

- **Límite de solicitudes.** Nada impide pedir muchos enlaces seguidos para un correo; llega con el ADR de despliegue o un requisito de seguridad.
- **Sesiones abiertas.** Cambiar la contraseña no cierra sesiones, porque aún no existen; [FR-ACC-003](../requisitos/01-acceso-sedes.md#fr-acc-003--sesión-y-cierre) debe hacerlo.
- **Tiempo de respuesta.** La recuperación tarda más cuando el correo existe (envía el enlace), lo que podría revelar cuentas a quien mida tiempos. Con el correo real conviene enviarlo fuera de la solicitud.
- **Jackson y BlockHound.** La primera vez que llegan juntas dos solicitudes de un tipo de cuerpo, Jackson crea su lector con un bloqueo corto que BlockHound reporta. `PasswordResetTests.concurrentUseServesOnce` hace una solicitud previa para crearlo.
- `InitialAdministratorRunner` sigue leyendo `app.public-url` como texto; podría recibir el `PublicUrlValue` de `PublicUrlConfiguration`. Queda fuera del alcance.
- El frontend de `FR-ACC-009` y de `FR-ACC-002` sigue pendiente.

## Commit sugerido

```
git commit -m "feat(FR-ACC-002): add password reset and recovery by email link"
```
