# Plan ejecutado — FR-ACC-001 · Inicio de sesión

**Requisito:** [FR-ACC-001](../requisitos/01-acceso-sedes.md#fr-acc-001--inicio-de-sesión)  
**Parte:** frontend  
**Fecha:** 2026-12-17  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Un usuario activo con correo y contraseña válidos accede a sus sedes y funciones; si no, se rechaza.

Parte frontend: pantalla de ingreso. Pruebas: ingreso correcto y rechazado.

## Dependencias

- [FR-ACC-001](../requisitos/01-acceso-sedes.md#fr-acc-001--inicio-de-sesión), backend: hecho (PR #25 en `main`, 6355191). `POST /api/v1/auth/login` responde 200 con `{ data: { user, roles, expiresAt } }` ([ADR-010](../adr/ADR-010-sobre-de-respuesta.md)) y el token en la cookie `HGM_SESSION`, o 401 con `INVALID_CREDENTIALS` ([ADR-009](../adr/ADR-009-autenticacion-y-sesion.md)). El código ya estaba en `ApiErrorCode`, y `ApiResponse<T>` y `unwrapData()` en `core/http/api-response.ts`.
- [FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo), frontend: hecho. `AuthLayout`, `EmailAddress`, `PasswordFieldComponent` y `/auth/forgot-password`.
- [NFR-SEC-001](../requisitos/00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas), frontend: hecho. `RawPassword` y `e2e/support/browser-storage.ts`.

No hizo falta contrato OpenAPI ni ADR nuevos.

## Decisiones aprobadas (responsable, 2026-12-17)

| Tema | Decisión | Motivo |
|---|---|---|
| Rama | `feat/FR-ACC-001-frontend` desde `main` con el PR #25 (6355191), en la carpeta local del responsable, sin commit. | El backend y el sobre `data` ya estaban en `main`. |
| Ruta | `/auth/login`, título "Inicia sesión", dentro de `AuthLayout`. | Igual que la ruta de la API; ADR-001 ya preveía el ingreso en `AuthLayout`. |
| Validación | Correo con la forma de `EmailAddress` y contraseña no vacía. Sin las reglas de `NewPassword`. | ADR-009, sección 4: las reglas de FR-ACC-002 no se aplican al iniciar sesión. |
| Resultado | 200: abre `/`. 401 `INVALID_CREDENTIALS`: muestra el `detail`, conserva el correo y borra la contraseña. Otra falla: muestra el mensaje y conserva los dos campos. | El rechazo es igual para toda causa; borrar la contraseña invita a escribirla de nuevo. |
| Sesión en memoria | No se guarda la respuesta (usuario, roles, vencimiento) todavía. | Hoy nada la usa y al recargar se perdería; leer la sesión vigente es de FR-ACC-003. |
| Enlaces | "¿Olvidaste tu contraseña?" en el ingreso y "Iniciar sesión" tras guardar una contraseña. | Era el pendiente del plan de FR-ACC-002. |
| Ojo en la contraseña | El botón "Mostrar" al lado del campo pasa a ser un ícono de ojo dentro del campo, al final (nuevo átomo `IconButtonComponent`). Cambia en todas las pantallas con contraseña. | Pedido del responsable durante la revisión del plan. |

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama local `feat/FR-ACC-001-frontend` desde `main` actualizado.
3. [x] Escribir primero las pruebas y comprobar que fallan: `IconButtonComponent`, `PasswordFieldComponent` (ojo al final), `TextInputComponent` (`endButton`), `SessionsHttpService`, `SignInUseCase`, `SignInPresenter`, `SignInFormComponent`, `SignInPage`, rutas, `provideAccessFeature()`, enlace "Iniciar sesión" de `ResetPasswordPage` y `e2e/sign-in.e2e.ts`.
4. [x] Implementar el átomo y el cambio de la molécula; el contrato, los DTO, el modelo (`SignedInSession`, `RoleAssignment`, `RoleScope`), el servicio HTTP, el caso de uso, el presentador, el organismo, la página, la ruta y los enlaces.
5. [x] Documentar: ficha, ADR-001, ADR-008, ADR-009, guía senior (2.7, 4.6 y 4.8) y README del frontend.
6. [x] Ejecutar `npm run lint`, el build de producción, `ng test --coverage` y Playwright completos.

## Diseño

```text
src/app/shared/arguments/icon-button.args.ts                     IconButtonArgs (icon, accessibleName, pressed, controls)
src/app/shared/components/atoms/icon-button/                     IconButtonComponent: botón de 48 px con un ícono SVG, nunca envía el formulario
src/app/shared/components/atoms/text-input/                      endButton: deja espacio a un botón al final del campo
src/app/shared/components/molecules/password-field/              el ojo (eye / eye-off) dentro del campo, al final
src/app/features/access/interfaces/                              SessionsService, SignInRequestDto, SignInResponseDto
src/app/features/access/model/                                   SignedInSession, RoleAssignment, RoleScope
src/app/features/access/services/sessions-http.service.ts        POST /auth/login con unwrapData(); revela la contraseña solo para el cuerpo
src/app/features/access/use-cases/sign-in.use-case.ts            SignInUseCase: correo sin espacios alrededor, contraseña tal cual
src/app/features/access/presenters/sign-in/                      SignInPresenter y SignInView (vista pasiva)
src/app/features/access/components/organisms/sign-in-form/       SignInFormComponent y SignInFormArgs
src/app/features/access/pages/sign-in/                           SignInPage
src/app/features/access/access.routes.ts, config/access.config.ts ruta login; SessionsService → SessionsHttpService y SignInUseCase
src/app/features/access/pages/reset-password/                    enlace "Iniciar sesión" tras guardar
e2e/sign-in.e2e.ts                                               ingreso correcto, rechazado, ojo, sin conexión y recuperación
```

## Resultado

En el contenedor de trabajo, con Node 26.15.1:

- `npm run lint`: código de salida 0 (ESLint, cspell con 185 archivos y 0 problemas, Prettier y `typecheck`).
- `ng build --configuration production`: correcto; paquete inicial de 497,80 kB (96,80 kB comprimido) y `access-routes` en un archivo diferido de 24,36 kB.
- `ng test --coverage`: **68 suites y 709 pruebas** aprobadas; cobertura de **100 %** en sentencias, ramas, funciones y líneas.
- Playwright: **62 pruebas** (31 en escritorio y 31 en celular), 10 de ellas nuevas en `e2e/sign-in.e2e.ts`; todas pasan menos "NFR-UX-003 opens and closes the menu as fits the screen" en escritorio, que en este contenedor también falla en `main` sin estos cambios (5 de 6 repeticiones en los dos casos), por el tiempo de la animación del menú. Se ejecutó con el Chromium del entorno, porque la versión que pide `@playwright/test` no se podía descargar ahí.

| Criterio | Prueba |
|---|---|
| Ingreso correcto: abre la aplicación | `sign-in.page.spec.ts` ("signs in with valid credentials and opens the main screen"), `sign-in.presenter.spec.ts`, `sessions-http.service.spec.ts`, `e2e`: "signs in with valid credentials and leaves nothing of the password in the browser" |
| Ingreso rechazado: mismo mensaje para toda causa | `sign-in.presenter.spec.ts` (`INVALID_CREDENTIALS`), `sign-in.page.spec.ts` ("rejects wrong credentials, keeps the email and clears the password"), `e2e`: "rejects wrong credentials and stays on the page" |
| Usuario, roles y vencimiento de la respuesta | `sessions-http.service.spec.ts` (sobre `data`, roles de organización y de sede, `expiresAt`) |
| Otras fallas conservan lo escrito | `sign-in.presenter.spec.ts` (red, solicitud inválida, error interno, error desconocido), `sign-in.page.spec.ts` |
| Validación sin reglas de contraseña nueva | `sign-in.use-case.spec.ts`, `sign-in.page.spec.ts` ("explains the form of a valid email…", "does not ask for the password rules…", "does not sign in when Enter is pressed with…") |
| Sin doble ingreso ni ingreso sin conexión (`NFR-UX-003`) | `sign-in.page.spec.ts`, `e2e`: "never signs in without connection" |
| La contraseña no queda en el navegador (`NFR-SEC-001`) | `e2e`: ingreso correcto y rechazado, con `readBrowserStorage` |
| Ojo al final del campo de contraseña | `icon-button.component.spec.ts`, `password-field.component.spec.ts`, `text-input.component.spec.ts`, `sign-in-form.component.spec.ts`, `e2e`: "shows the typed password with the eye at the end of the field" y "FR-ACC-002 shows and hides the typed password" |
| Enlaces entre pantallas | `sign-in-form.component.spec.ts`, `reset-password.page.spec.ts`, `e2e`: "offers to recover a forgotten password" |
| Ruta y proveedores | `access.routes.spec.ts`, `access.config.spec.ts` |

## Pendientes y riesgos

- La sesión no se guarda en memoria: tras recargar, la aplicación no sabe quién entró, y `/` se abre sin sesión. `FR-ACC-003` debe leer la sesión vigente (probablemente con un endpoint nuevo) y redirigir a `/auth/login` cuando no la hay o vence.
- "Accede a sus sedes y funciones": hoy no hay sedes (`FR-ORG-003`) ni opciones de menú que dependan del rol (`FR-ACC-007`); la pantalla solo abre `/`.
- No se probó contra el backend real: Playwright simula la API con las respuestas del contrato OpenAPI. Para probarlo a mano, arrancar el backend con el perfil `dev` y el frontend con `npm start`.
- El paquete inicial quedó en 497,80 kB, a 2,2 kB del aviso de 500 kB del presupuesto de `angular.json` (antes 497,66 kB).
- El ojo tapa el ícono de error de Bootstrap dentro del campo, así que el campo de contraseña con error ya no lo muestra; el mensaje bajo el campo sigue.
- No hay límite de intentos fallidos (riesgo ya anotado en ADR-009).

## Commit sugerido

```
git commit -m "feat(FR-ACC-001): add sign-in screen"
```
