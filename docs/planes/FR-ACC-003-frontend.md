# Plan ejecutado — FR-ACC-003 · Sesión y cierre

**Requisito:** [FR-ACC-003](../requisitos/01-acceso-sedes.md#fr-acc-003--sesión-y-cierre)  
**Parte:** frontend  
**Fecha:** 2026-12-17  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

La sesión dura al menos 24 horas; al cerrarla su token deja de servir.

Parte frontend: mantiene la sesión y permite cerrarla. Pruebas: redirección al vencer o cerrar.

## Dependencias

- [FR-ACC-003](../requisitos/01-acceso-sedes.md#fr-acc-003--sesión-y-cierre), backend: hecho (PR #27 en `main`, 6fa3dd8). `SessionWebFilter` exige la cookie en `/api/**` salvo ingreso, cierre y contraseña, y responde 401 `SESSION_INVALID` ("Tu sesión terminó. Inicia sesión de nuevo."). `GET /api/v1/auth/session` devuelve `{ data: { user, roles, expiresAt } }` y `POST /api/v1/auth/logout` responde siempre 204 y borra la cookie ([ADR-009, sección 6](../adr/ADR-009-autenticacion-y-sesion.md#6-sesión-en-cada-solicitud-y-cierre-fr-acc-003)).
- [FR-ACC-001](../requisitos/01-acceso-sedes.md#fr-acc-001--inicio-de-sesión), frontend: hecho. `SignInPage` en `/auth/login`, que abre `/` al entrar y no guardaba la sesión.
- `SESSION_INVALID` ya estaba en `ApiErrorCode`.

No hizo falta contrato OpenAPI ni ADR nuevos; ADR-001 y ADR-009 reciben precisiones.

## Decisiones aprobadas (responsable, 2026-12-17)

| Tema | Decisión | Motivo |
|---|---|---|
| Rama | `feat/FR-ACC-003-frontend` desde `main` con el PR #27 (6fa3dd8), en la carpeta local del responsable, sin commit. | El backend ya estaba en `main`. |
| Dónde vive la sesión | `CurrentSessionService` en `core/session`, solo en memoria (signal). | La usan los guards, el interceptor y `MainLayout`, que no pueden importar un módulo; ADR-001 ya preveía sesión y guards en `core`. |
| Modelo | `SignedInSession` pasa a `shared/model` como `UserSession`, con `RoleAssignment` y `RoleScope`. | Lo usan el ingreso y `core`. El cuerpo de `GET /auth/session` es `CurrentSessionResponseDto` en `shared/interfaces`, porque OpenAPI lo describe como un esquema aparte (`CurrentSessionResponse`) del de ingreso. |
| Guards | `sessionRequiredGuard` en la ruta de `MainLayout`; `noSessionGuard` en `/auth/login` y `/auth/forgot-password`. | Pedido del responsable: sin sesión no se entra a las pantallas protegidas, y con sesión no se puede estar en el ingreso. |
| Enlaces del correo | `/auth/create-password` y `/auth/reset-password` abren aunque haya sesión. | Su token es de un solo uso y se perdería en un equipo compartido; restablecer la contraseña ya cierra todas las sesiones. |
| Al iniciar sesión | `SignInPage` sigue abriendo `/`, y el guard lee la sesión con `GET /auth/session`. | Una solicitud más a cambio de que el módulo `access` no dependa de `core/session`. |
| Vencimiento | Temporizador hasta `expiresAt` que pregunta al backend, más `sessionExpiredInterceptor` para el 401 `SESSION_INVALID` de cualquier ruta. | La pantalla no queda abierta con datos al vencer, aunque nadie la toque; preguntar al backend evita cerrar antes por un reloj desajustado. |
| Aviso | El ingreso muestra el `detail` del backend solo cuando la sesión terminó sola, no al cerrarla el usuario. | Explica por qué hay que entrar de nuevo. |
| Cerrar sesión | Botón "Cerrar sesión" en el encabezado de `MainLayout`, con el nombre del usuario. Desactivado sin conexión; si falla, la sesión sigue y se muestra el mensaje. | Si el backend no recibe el cierre, la cookie seguiría sirviendo. |
| Archivo suelto | Se quita `fr-acc-003-backend-files.tgz` de la raíz del repositorio. | Entró por error con el PR #27; su contenido ya está en `main`. |

## Ajustes tras la revisión del responsable (2026-12-17)

| Hallazgo con red lenta | Ajuste |
|---|---|
| El nombre del método `isInForce` no decía qué hace. | Se llama `hasActiveSession()`; el ayudante de Playwright `sessionInForce()` pasa a `activeSession()`. |
| Al iniciar sesión no se veía carga, y se podía enviar un segundo ingreso antes de llegar a `/`. | `SignInPresenter` ya no apaga "Ingresando…" al recibir la respuesta: `SignInPage` lo apaga cuando termina la navegación a `/`, que espera a que el guard lea la sesión. `ButtonComponent` muestra un indicador de carga (`spinner-border`) mientras está ocupado, en todas las pantallas. |
| Mientras se cerraba la sesión se podía abrir y cerrar el menú, y otra acción podría llegar al backend. | Nuevo átomo `LoadingOverlayComponent` ("Cerrando sesión…") sobre toda la pantalla; el encabezado, la franja de conexión y el cuerpo de `MainLayout` quedan con `inert`, y `toggleMenu` y `optionChosen` no hacen nada mientras se cierra. Si el cierre falla, la pantalla se libera y se muestra el mensaje. |
| Mientras se ingresaba se podía abrir "¿Olvidaste tu contraseña?". | `SignInPage` muestra `LoadingOverlayComponent` ("Ingresando…") mientras ingresa y deja su contenido con `inert`; si el ingreso falla o la pantalla principal no abre, se libera. |
| Al cerrar sesión desaparecía el nombre pero quedaba "Cerrar sesión" mientras el ingreso preguntaba al backend. | `CurrentSessionService.knowsThereIsNoSession()` es verdadero tras cerrar o terminar la sesión, o cuando el backend respondió `SESSION_INVALID`; `noSessionGuard` abre entonces el ingreso sin preguntar. El botón sigue ocupado hasta que el layout se cierra. |

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama local `feat/FR-ACC-003-frontend` desde `main` actualizado y quitar el `.tgz` de la raíz.
3. [x] Escribir primero las pruebas y comprobar que fallan: `UserSession`, `SessionEndedNotice`, `CurrentSessionService`, los dos guards, `sessionExpiredInterceptor`, `MainLayout`, `SignInPage`, rutas, `app.config.ts`, la regla `core-guards` de `module-boundaries.spec.ts` y `e2e/session.e2e.ts`.
4. [x] Implementar el modelo, el servicio, los guards, el interceptor, las rutas, el encabezado y el aviso; ajustar las pruebas de principio a fin existentes con `e2e/support/session.ts`.
5. [x] Documentar: ficha, ADR-001, ADR-009, PROJECT_RULES, glosario, guía senior (2.7 y 4.10) y README del frontend.
6. [x] Ejecutar `npm run verify` completo.
7. [x] Ajustes de la revisión: nombre `hasActiveSession()`, "Ingresando…" hasta abrir `/`, indicador de carga en `ButtonComponent`, ingreso sin consulta tras cerrar sesión, capa de carga que bloquea la pantalla al cerrar sesión y al ingresar; pruebas primero y `npm run verify` de nuevo.

## Diseño

```text
src/app/shared/model/user-session.model.ts                     UserSession (antes SignedInSession), con isExpiredAt y millisecondsLeftAt
src/app/shared/model/role-assignment.model.ts, role-scope.model.ts  movidos desde pages/sign-in/model
src/app/shared/model/session-ended-notice.model.ts             el aviso en el estado de la navegación
src/app/shared/interfaces/current-session-response.dto.ts      cuerpo de GET /auth/session
src/app/core/session/current-session.service.ts                CurrentSessionService: memoria, restore, end, signInRedirect, signOut, temporizador
src/app/core/session/session-check.context.ts                  SESSION_CHECK: marca las lecturas de la propia sesión
src/app/core/guards/session-required.guard.ts                  sessionRequiredGuard
src/app/core/guards/no-session.guard.ts                        noSessionGuard
src/app/core/interceptors/session-expired.interceptor.ts       sessionExpiredInterceptor, antes de apiErrorInterceptor
src/app/app.routes.ts, app.config.ts                           guard de MainLayout e interceptor
src/app/features/access/access.routes.ts                       noSessionGuard en login y forgot-password
src/app/features/access/pages/sign-in/sign-in.page.*           aviso de sesión terminada
src/app/layouts/main/main.layout.*                             nombre del usuario y "Cerrar sesión"
eslint.config.js                                               elemento core-guards, permitido a <module>.routes.ts
e2e/support/session.ts, e2e/session.e2e.ts                     sesión simulada y pruebas de FR-ACC-003
```

## Criterios y pruebas

| Criterio | Prueba |
|---|---|
| Sin sesión no se entra a las pantallas protegidas | `session-required.guard.spec.ts`, `app.spec.ts` ("opens the sign-in instead of the main layout"), `e2e/session.e2e.ts` ("opens the sign-in instead of the main screen") |
| Mantiene la sesión al recargar | `current-session.service.spec.ts` ("reads the session in force"), `session-required.guard.spec.ts` ("reads the session from the backend on a reload"), `e2e/session.e2e.ts` ("keeps the session after a reload") |
| Con sesión no se puede estar en el ingreso | `no-session.guard.spec.ts`, `access.routes.spec.ts`, `e2e/session.e2e.ts` ("sends the user from /auth/login…", "…/auth/forgot-password…") |
| Los enlaces del correo abren con sesión | `access.routes.spec.ts`, `e2e/session.e2e.ts` ("still opens the link of the email") |
| Redirección al vencer | `user-session.model.spec.ts`, `current-session.service.spec.ts` ("when expiresAt arrives"), `session-expired.interceptor.spec.ts`, `app.config.spec.ts`, `sign-in.page.spec.ts` (aviso), `e2e/session.e2e.ts` ("goes back to the sign-in with the notice of the backend when the session expires") |
| Permite cerrarla, con redirección | `current-session.service.spec.ts` ("signing out", "knowing that there is no session…"), `no-session.guard.spec.ts` ("opens the screen at once when the session was just closed"), `main.layout.spec.ts` ("signing out from the header", "covers the whole screen and blocks every other control"), `loading-overlay.component.spec.ts`, `e2e/session.e2e.ts` ("closes the session and goes back to the sign-in", "covers the screen and blocks every control while the session closes", "keeps the session and says why…", "cannot close the session without connection") |
| Un solo ingreso con red lenta | `sign-in.presenter.spec.ts`, `sign-in.page.spec.ts` ("while the main screen reads the new session", "covers the page and blocks its links and fields"), `button.component.spec.ts` ("shows a spinner"), `e2e/session.e2e.ts` ("covers the screen and signs in once until the main screen opens") |

## Pendientes y riesgos

- Ninguna pantalla llama todavía a una ruta protegida de la API, así que `sessionExpiredInterceptor` se prueba con Jest y no con Playwright; el vencimiento de principio a fin se prueba con el temporizador.
- Tras iniciar sesión hay una solicitud de más (`GET /auth/session`) porque el ingreso no escribe en `CurrentSessionService`.
- Una sesión que ya venció cuando el usuario recarga la página lleva al ingreso sin aviso, porque la memoria está vacía y el backend no distingue entre "no hubo sesión" y "venció".
- `MainLayout` muestra el nombre del usuario; la sede activa llega con `FR-ORG-002`.

## Commit sugerido

```
git commit -m "feat(FR-ACC-003): keep the session in memory and add sign-out"
```
