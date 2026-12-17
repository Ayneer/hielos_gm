# Plan ejecutado — FR-ACC-003 · Sesión y cierre

**Requisito:** [FR-ACC-003](../requisitos/01-acceso-sedes.md#fr-acc-003--sesión-y-cierre)  
**Parte:** backend  
**Fecha:** 2026-12-17  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

La sesión dura al menos 24 horas; al cerrarla su token deja de servir.

Parte backend: expiración y revocación. Pruebas: sesión vigente, vencida y cerrada.

## Dependencias

- [FR-ACC-001](../requisitos/01-acceso-sedes.md#fr-acc-001--inicio-de-sesión), backend: hecho. Crea la tabla `access.session` (solo el SHA-256 del token, `expires_at` a las 24 horas y `revoked_at`) y la cookie `HGM_SESSION`.
- [ADR-009](../adr/ADR-009-autenticacion-y-sesion.md): aceptado. Deja para este requisito la lectura de la cookie (filtro de WebFlux), el rechazo de sesiones vencidas o revocadas y `POST /auth/logout`.

## Decisiones aprobadas (responsable, 2026-12-17)

| Tema | Decisión | Motivo |
|---|---|---|
| Vigencia | Fija: 24 horas desde el ingreso, sin renovación mientras se usa. | Cumple el "al menos 24 horas" de SPEC; renovar suma una escritura en cada solicitud sin que nadie lo pida. |
| Restablecer la contraseña | `ResetPasswordUseCase` cierra, en la misma transacción, todas las sesiones abiertas del usuario. | Quien recupera una cuenta comprometida deja fuera al intruso. Cambia el comportamiento de `FR-ACC-002`. |
| Sesión vigente | `GET /api/v1/auth/session` responde 200 con `{ data: { user, roles, expiresAt } }`, lo mismo que el ingreso. | El frontend recupera la sesión al recargar sin leer la cookie. Endpoint nuevo en MODELO-LOGICO. |
| Cierre | `POST /api/v1/auth/logout` responde siempre 204: revoca la sesión de la cookie si sigue abierta y borra la cookie (`Max-Age=0`). No exige sesión ni `Idempotency-Key`. | Cerrar sesión no debe fallar si ya venció, se cerró o no hay cookie; la respuesta no revela nada. |
| Rechazo | Un solo código nuevo, `SESSION_INVALID` (401), "Sesión no válida", "Tu sesión terminó. Inicia sesión de nuevo.": sin cookie, token desconocido, sesión vencida o cerrada. | El frontend solo necesita saber que debe volver a `/auth/login`. |
| Filtro | `SessionWebFilter` en `entrypoint.api.access` rechaza por defecto toda ruta `/api/**` sin sesión válida, salvo las públicas (login, password-recovery, password-reset y logout), y deja la sesión en los atributos de la solicitud. Sufijo `WebFilter` en la raíz del módulo de `entrypoint` (precisión de ADR-004 y reglas `entryPointNaming`, `entryPointFolders` y `suffixPlacement`). | Es el "filtro de WebFlux" de ADR-009; rechazar por defecto evita olvidar una ruta. Los permisos por ruta siguen siendo de `FR-ACC-007`. |
| Usuario que ya no puede entrar | Su sesión tampoco sirve (`User.canSignIn()` falso). | Hoy no ocurre; deja listo `FR-ACC-004`. |
| Sesiones vencidas | No se borran por ahora. | Pocas filas en el MVP; queda como pendiente. |

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama local `feat/FR-ACC-003-backend` desde `main` (`ce26103`).
3. [x] Escribir primero las pruebas y comprobar que fallan.
4. [x] Implementar el modelo, los casos de uso, los adaptadores, el filtro y las rutas hasta que pasen.
5. [x] Agregar `SESSION_INVALID` a `ApiErrorCode` del frontend, porque su prueba exige la misma lista que OpenAPI.
6. [x] Actualizar OpenAPI, la ficha (y las notas de `FR-ACC-001`, `FR-ACC-002` y `FR-ACC-004`), ADR-009, ADR-004, ADR-005, MODELO-LOGICO, PROJECT_RULES, el glosario, la guía senior y el README del backend.
7. [x] Ejecutar `./gradlew clean build` completo.
8. [x] Las rutas de ejemplo de `ApiErrorTests` e `IdempotencyTests` (`/api/v1/fixture/sales`) ahora exigen sesión: `IdempotencyFixtureConfiguration` registra un doble `@Primary` de `FindCurrentSessionUseCase` que siempre encuentra la sesión de un usuario de ejemplo, porque esas pruebas no tratan del ingreso. La sesión real la prueba `SessionLifecycleTests`.

## Diseño

```text
domain/model/.../model/access/
├── entity/Session.java                          + isActiveAt(now): abierta y sin vencer
├── exception/SessionInvalidException.java       SESSION_INVALID
├── gateways/repository/SessionRepository.java   + findByTokenHash, revokeIfOpen, revokeOpenSessionsOfUser
└── gateways/service/SessionTokenService.java    + hashReceivedToken(token)
domain/model/.../model/shared/enums/ErrorCode.java     + SESSION_INVALID
domain/usecase/.../usecase/access/
├── findcurrentsession/FindCurrentSessionUseCase.java   + Query (token enmascarado) y Result
├── signout/SignOutUseCase.java                         + Command (token enmascarado)
└── resetpassword/ResetPasswordUseCase.java             + cierra las sesiones abiertas
infrastructure/driven-adapters/
├── password-token/.../SecureRandomSessionTokenAdapter.java   + hashReceivedToken
└── r2dbc-postgresql/.../access/SessionR2dbcAdapter.java      + búsqueda y revocación
infrastructure/entry-points/reactive-web/.../entrypoint/api/
├── access/SessionWebFilter.java                 exige la sesión fuera de las rutas públicas
├── access/AccessRouterRest.java                 + GET /auth/session y POST /auth/logout
├── access/AccessHandler.java                    + findCurrentSession y signOut
├── access/response/CurrentSessionResponse.java
└── shared/ApiErrorHandler.java                  401 y textos en español de SESSION_INVALID
```

El flujo de `FindCurrentSessionUseCase` es: calcular el SHA-256 del token de la cookie (sin cookie o sin forma de token, no hay sesión), buscar la sesión por ese hash, aceptarla solo si `isActiveAt(now)`, buscar al usuario y aceptarlo solo si `canSignIn()`, y devolver el usuario, sus roles activos y el vencimiento; cualquier otro caso es `SessionInvalidException`. Solo lee (`@Transactional(readOnly = true)`).

## Criterios de aceptación y pruebas

| Criterio | Prueba que lo demuestra |
|---|---|
| La sesión dura al menos 24 horas (vigente: sirve y devuelve usuario, roles y vencimiento) | `SessionLifecycleTests.sessionInForceWorks`, `FindCurrentSessionUseCaseTests.activeSessionIsFound`, `SessionTests.openSessionIsActiveUntilExpiry`, `AccessHandlerTests.currentSessionAnswersData`, `SessionWebFilterTests.workingSessionPasses` |
| Vencida: al cumplir las 24 horas deja de servir | `SessionLifecycleTests.expiredSessionIsRejected`, `FindCurrentSessionUseCaseTests.expiredSessionIsRejected`, `SessionTests.expiredSessionIsNotActive` |
| Al cerrarla su token deja de servir (cerrada) | `SessionLifecycleTests.closedSessionIsRejected`, `SignOutUseCaseTests.signOutClosesSession`, `FindCurrentSessionUseCaseTests.closedSessionIsRejected`, `SessionTests.closedSessionIsNotActive`, `AccessHandlerTests.signOutClearsCookie` |
| Cerrar sesión responde 204 aunque no haya sesión, sin cambiar nada | `SessionLifecycleTests.signOutAlwaysAnswersNoContent`, `SignOutUseCaseTests.signOutWithoutTokenDoesNothing`, `AccessHandlerTests.signOutWithoutCookieAnswersNoContent` |
| Sin cookie, con un token desconocido o con un texto que no es token: 401 `SESSION_INVALID` | `SessionLifecycleTests.missingOrUnknownTokenIsRejected`, `FindCurrentSessionUseCaseTests.unknownTokenIsRejected`, `FindCurrentSessionUseCaseTests.missingOrMalformedTokenIsRejected`, `SecureRandomSessionTokenAdapterTests.malformedTokenIsReadAsNothing`, `AccessHandlerTests.currentSessionWithoutSessionIsRejected` |
| Toda ruta de la API no pública exige sesión (denegar por defecto); las públicas no | `SessionLifecycleTests.otherRoutesNeedSession`, `SessionWebFilterTests.otherRoutesNeedSession`, `SessionWebFilterTests.publicRoutesNeedNoSession`, `SessionWebFilterTests.outsideApiIsNotFiltered`, `AccessHandlerTests.currentSessionNeedsTheFilter` |
| Restablecer la contraseña cierra las sesiones abiertas | `SessionLifecycleTests.passwordResetClosesSessions`, `ResetPasswordUseCaseTests.resetClosesOpenSessions`, `ResetPasswordUseCaseTests.rejectedResetKeepsSessions` |
| La sesión de un usuario que ya no puede iniciar sesión no sirve | `FindCurrentSessionUseCaseTests.userWhoCannotSignInIsRejected`, `FindCurrentSessionUseCaseTests.sessionWithoutUserIsRejected` |
| El token nunca aparece en el cuerpo, la base ni el log | `SessionLifecycleTests.sessionInForceWorks`, `SessionLifecycleTests.passwordResetClosesSessions`, `FindCurrentSessionUseCaseTests.tokenIsMasked`, `SignOutUseCaseTests.tokenIsMasked` |
| 401 con código y textos en español | `ApiErrorHandlerTests`, `SessionInvalidExceptionTests`, `ErrorCodeTests` |
| Convención del sufijo `WebFilter` | `LayerNamingRulesTests` (muestras `valid/.../SalesWebFilter`, `webfilterinresponse`, `webfilteroutsidelayer`) |

## Comandos y resultados

- Antes de implementar, `./gradlew compileTestJava`: falló por lo que aún no existía (`FindCurrentSessionUseCase`, `SignOutUseCase`, `SessionWebFilter`, `hashReceivedToken`, etc.), como se esperaba.
- `./gradlew clean build` (Java 25): correcto. 720 pruebas (`app-service` 266, `model` 265, `usecase` 79, `reactive-web` 70, `password-token` 26, `password-hasher` 7, `mail-log` 4, `request-fingerprint` 3), cobertura agregada de líneas 100 % (900/900) y de ramas 100 % (303/303).
- Frontend, por el cambio en `ApiErrorCode`: `ng test --coverage` con 776 pruebas y 100 % de cobertura, y `npm run lint` correcto. No se corrieron el build de producción ni las pruebas de principio a fin, porque solo cambió la lista de códigos.

## Pendientes y riesgos

- **Frontend de `FR-ACC-003`.** Leer `GET /auth/session` al cargar, guardar el usuario en memoria, llevar a `/auth/login` ante `SESSION_INVALID` y el botón de cerrar sesión.
- **Sesiones vencidas o cerradas.** Las filas de `access.session` no se borran; una limpieza periódica queda para cuando el volumen lo pida.
- **Una consulta más por solicitud.** El filtro busca la sesión, el usuario y sus roles en cada solicitud protegida (tres consultas por índice). Aceptable para el MVP; si pesa, se puede unir en una sola consulta.
- **Rutas nuevas.** Toda ruta nueva de la API exige sesión; si alguna debe ser pública, se agrega a la lista de `SessionWebFilter` y a OpenAPI.
- **Permisos por ruta.** El filtro solo comprueba que hay sesión; organización, sede, rol y permiso son de `FR-ACC-007` y `NFR-SEC-002`.
- **Límite de intentos fallidos.** Sigue sin existir (pendiente de `FR-ACC-001`).
- Fuera de alcance: el frontend de `FR-ACC-003`.

## Commit sugerido

```
git commit -m "feat(FR-ACC-003): require session cookie and add sign-out"
```
