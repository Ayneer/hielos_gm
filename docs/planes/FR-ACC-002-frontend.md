# Plan ejecutado — FR-ACC-002 · Crear y recuperar contraseña por correo

**Requisito:** [FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo) (y la pantalla de [FR-ACC-009](../requisitos/01-acceso-sedes.md#fr-acc-009--administrador-inicial))  
**Parte:** frontend  
**Fecha:** 2026-12-15 (segunda revisión del responsable: 2026-12-16)  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Enlace de un solo uso, válido 30 minutos y almacenado de forma segura; usado o vencido no sirve.

Parte frontend: solicitud de recuperación y nueva contraseña. Pruebas: mensajes de enlace vencido y validaciones. FR-ACC-009, frontend: pantalla para crear la contraseña; pruebas de enlace válido e inválido.

## Dependencias

- [FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo), backend: hecho (PR #22 en `main`). `POST /auth/password-reset` responde 204 o 400 con `PASSWORD_LINK_INVALID`, `PASSWORD_LINK_EXPIRED` o `PASSWORD_TOO_WEAK`; `POST /auth/password-recovery` responde siempre 202. Los códigos ya estaban en `ApiErrorCode`.
- [NFR-SEC-001](../requisitos/00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas), frontend: hecho. `RawPassword` y `e2e/support/browser-storage.ts`.
- [NFR-UX-001](../requisitos/00-no-funcionales.md#nfr-ux-001--interfaz-en-español-y-conceptos-separados) y [NFR-UX-003](../requisitos/00-no-funcionales.md#nfr-ux-003--diseño-para-celular-y-con-conexión), frontend: hechos. `apiErrorInterceptor`, `ConnectionStatusService` y la franja sin conexión.

## Decisiones aprobadas (responsable, 2026-12-15)

| Tema | Decisión | Motivo |
|---|---|---|
| Rama | `feat/FR-ACC-002-frontend` desde `main` con el PR #22 (2be7ac4). | El backend y los códigos de error ya estaban en `main`. |
| Layout | `AuthLayout` (`layouts/auth/auth.layout.ts`) para las pantallas sin sesión: encabezado, franja sin conexión y tarjeta centrada, sin menú. Se precisa en ADR-001. | ADR-001 ya preveía `auth.layout.ts`; el menú no tiene sentido sin sesión. |
| FR-ACC-009 | `/auth/create-password` usa la misma página con el título "Crea tu contraseña", y se marca también esa parte. | Mismo endpoint y mismas reglas; solo cambia el título. |
| Proxy | `proxy.conf.json` en `ng serve` envía `/api` a `localhost:8080`. | Probar contra el backend real sin CORS, con un solo origen como en producción. |
| Confirmación | Campo "Repite la contraseña"; Guardar espera que las dos sean iguales. | Validación de interfaz, no regla de negocio. |
| Atomic design | Átomos y moléculas solo en `shared/components`; organismos en el módulo que conocen o en `shared`; los layouts son las plantillas. Se registra en [ADR-008](../adr/ADR-008-atomic-design-frontend.md). | Pedido del responsable; el criterio es de quién sabe la pieza, porque `shared` no puede depender de `features`. |
| Nombres | Referencias con el sufijo de su tipo (`passwordsService`, `httpClient`, `resetPasswordUseCase`) y métodos declarativos (`requestRecoveryLink`, `saveNewPassword`, `openLink`). | Convención del responsable ([PROJECT_RULES](../PROJECT_RULES.md#idioma-y-nomenclatura)). |

## Decisiones de la segunda revisión (responsable, 2026-12-16)

| Tema | Decisión | Motivo |
|---|---|---|
| Carpetas | Cada página, presentador, componente y layout vive en una carpeta con su nombre, con su `.html`, `.scss`, prueba y, en el presentador, su vista. Lo verifica la opción `ownFolder` de `local/layer-naming`. | "No quiero ver componentes sueltos en una sola carpeta." |
| Plantillas | Ningún componente tiene `template` ni `styles` en el `.ts`; se extrajeron a `.html` y `.scss`. Lo verifica `@angular-eslint/component-max-inline-declarations` con límite 0. | Cada componente tiene su `.html`. |
| Nombre del negocio | Archivos de entorno al compilar (`dev`, `qa`, `pdn`) en `core/config/environments/`, leídos con `APP_ENVIRONMENT`. Las plantillas y los layouts muestran `businessName`; `BusinessTitleStrategy` lo agrega al título de la pestaña. Nueva configuración `qa` en `angular.json`. | El HTML no debe quedar atado a "Hielos G&M". |
| Presentador | Vista pasiva (MVP): la página implementa `ResetPasswordView` o `ForgotPasswordView` y crea el presentador con `new …Presenter(this)`. El presentador llama al caso de uso, decide por el código de error y llama a los métodos de la vista. | Patrón que usa el responsable. |
| Validación | La página valida mientras se escribe (reglas, confirmación, forma del correo) con el `model` del módulo; al presentador solo llegan los datos que se envían. `pages` puede usar `model` y `core/config`. | Aclaración del responsable. |

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama local `feat/FR-ACC-002-frontend` desde `main` actualizado.
3. [x] Escribir primero las pruebas y comprobar que fallan: modelo (`NewPassword`, `PasswordRule`, `EmailAddress`), `API_BASE_URL`, `PasswordsHttpService`, casos de uso, presentadores, reglas de atomic design (`layer-naming.spec.ts`, `module-boundaries.spec.ts`), átomos, moléculas, organismos, páginas, `AuthLayout`, rutas, `app.spec.ts`, proxy (`project-setup.spec.ts`) y `e2e/password-reset.e2e.ts`.
4. [x] Implementar el modelo, el contrato, el servicio HTTP, los casos de uso, los presentadores y `provideAccessFeature()`.
5. [x] Agregar las reglas de atomic design a `eslint.config.js` y mover `OfflineNoticeComponent` a `shared/components/molecules`.
6. [x] Implementar átomos, moléculas, organismos, páginas, `AuthLayout`, `access.routes.ts`, la ruta `auth` y el proxy.
7. [x] Documentar: ADR-008 (nuevo), ADR-001, ADR-006, índice de ADR, ficha, glosario, guía senior, PROJECT_RULES y README del frontend.
8. [x] Ejecutar `npm run lint`, el build de producción, `ng test --coverage` y Playwright completos.
9. [x] Segunda revisión: pruebas primero de `ownFolder`, plantillas en archivo aparte, `core/config` y vista pasiva; mover cada pieza a su carpeta, extraer plantillas, crear los archivos de entorno, `APP_ENVIRONMENT` y `BusinessTitleStrategy`, y reescribir presentadores y páginas.
10. [x] Documentar la segunda revisión en ADR-001, ADR-008, glosario, guía senior (4.2, 4.8 y nueva 4.9), README del frontend y ficha.
11. [x] Volver a ejecutar lint, los builds de producción y `qa`, `ng test --coverage` y Playwright completos.

## Diseño

```text
src/app/core/http/api-base-url.ts                          API_BASE_URL ('/api/v1')
src/app/core/config/                                       APP_ENVIRONMENT, environments/ (dev, qa, pdn), BusinessTitleStrategy
src/app/shared/arguments/*.args.ts                         AlertArgs, ButtonArgs, TextInputArgs, FormFieldArgs, PasswordFieldArgs
src/app/shared/components/atoms/<name>/                    AlertComponent, ButtonComponent, TextInputComponent
src/app/shared/components/molecules/<name>/                FormFieldComponent, PasswordFieldComponent, OfflineNoticeComponent (movido)
src/app/layouts/auth/auth.layout.*                         AuthLayout (main/ se movió igual)
src/app/features/access/model/                             NewPassword, PasswordRule, EmailAddress (y RawPassword, de NFR-SEC-001)
src/app/features/access/interfaces/                        PasswordsService, PasswordResetRequestDto, PasswordRecoveryRequestDto
src/app/features/access/services/passwords-http.service.ts PasswordsHttpService: el único que llama a reveal()
src/app/features/access/use-cases/                         ResetPasswordUseCase, RequestPasswordRecoveryUseCase
src/app/features/access/presenters/<name>/                 ResetPasswordPresenter y ResetPasswordView; ForgotPasswordPresenter y ForgotPasswordView
src/app/features/access/components/organisms/<name>/       PasswordRulesComponent, ResetPasswordFormComponent, ForgotPasswordFormComponent
src/app/features/access/arguments/                         PasswordRulesArgs, ResetPasswordFormArgs, ForgotPasswordFormArgs
src/app/features/access/pages/<name>/                      ResetPasswordPage (create y reset), ForgotPasswordPage
src/app/features/access/config/access.config.ts            provideAccessFeature()
src/app/features/access/access.routes.ts                   create-password, reset-password y forgot-password
src/app/app.routes.ts                                      ruta 'auth' con AuthLayout y carga diferida del módulo
proxy.conf.json, angular.json                              proxy de desarrollo; fileReplacements de production (pdn) y qa
eslint.config.js                                           niveles de atomic design, ownFolder, *.view.ts, core-config, sin plantillas en línea;
                                                           las pruebas de un módulo pueden usar paquetes
e2e/password-reset.e2e.ts                                  flujos en escritorio y celular con la API simulada
```

Comportamiento:

- `ResetPasswordPage` lee el token y rechaza un enlace sin token sin llamar al backend. Calcula las reglas y si las dos contraseñas coinciden mientras se escribe; Guardar se activa con todas las reglas, la confirmación igual, sin guardado en curso y con conexión. Con Enter y datos inválidos no envía nada.
- `ResetPasswordPresenter.save(token, password)` avisa `showSaving(true)`, llama al caso de uso y termina en `showSaved()`, `showLinkRejected(message)` o `showError(message)`.
- `PASSWORD_LINK_INVALID` y `PASSWORD_LINK_EXPIRED` terminan el formulario: se muestra el `detail` del backend y "Pedir un enlace nuevo" lleva a `/auth/forgot-password`. Cualquier otro error (contraseña débil, red, error inesperado) conserva lo escrito y muestra el mensaje.
- `ForgotPasswordPage` valida la forma del correo mientras se escribe (la que acepta el backend, sin espacios alrededor); `ForgotPasswordPresenter.send(email)` llama al caso de uso y tras el 202 la página muestra el mismo texto exista o no la cuenta, con el nombre del negocio del ambiente.
- La regla de dependencias de las pruebas de un módulo ahora permite paquetes: el `access.routes.spec.ts`, en la raíz del módulo, no tenía capa que se los permitiera.

## Resultado

Segunda revisión (2026-12-16), en una copia limpia de la rama con Node 26.15.0:

- `npm run lint`: código de salida 0 (ESLint, cspell, Prettier y `typecheck`).
- `ng build --configuration production` y `ng build --configuration qa`: correctos; paquete inicial de 497,66 kB (96,69 kB comprimido).
- `ng test --coverage`: **61 suites y 667 pruebas** aprobadas; cobertura de **100 %** en sentencias, ramas, funciones y líneas.
- Playwright: **52 pruebas** aprobadas (26 en escritorio y 26 en celular), sin cambios en `e2e/password-reset.e2e.ts`.
- `src/main.spec.ts` ahora espera el nombre del negocio de `environment.ts` y a que termine la primera navegación, porque el encabezado ya no es texto fijo.

Primera versión (2026-12-15), con `CI=1`:

- `npm run lint`: código de salida 0 (ESLint, cspell con 140 archivos y 0 problemas, Prettier y `typecheck`).
- `ng build --configuration production`: correcto; paquete inicial de 499,02 kB (97,03 kB comprimido) y el módulo `access-routes` en un archivo diferido de 17,31 kB.
- `ng test --coverage`: **59 suites y 639 pruebas** aprobadas; cobertura de **100 %** en sentencias, ramas, funciones y líneas.
- Playwright: **52 pruebas** aprobadas (26 en escritorio y 26 en celular), 26 de ellas nuevas en `e2e/password-reset.e2e.ts`. Se ejecutó con el Chromium del entorno, porque la versión que pide `@playwright/test` no se podía descargar ahí.

| Criterio | Prueba |
|---|---|
| Un enlace vencido no sirve y se informa | `reset-password.presenter.spec.ts` (`PASSWORD_LINK_EXPIRED`), `reset-password.page.spec.ts`, `e2e`: "shows the message of a PASSWORD_LINK_EXPIRED link and offers a new one" |
| Un enlace usado o inexistente no sirve | `reset-password.presenter.spec.ts` (`PASSWORD_LINK_INVALID`), `e2e`: "PASSWORD_LINK_INVALID link" y "FR-ACC-009 shows the message of an invalid link" |
| Enlace sin token | `reset-password.page.spec.ts`, `e2e`: "rejects a link without token without calling the backend" |
| Validaciones de la contraseña | `new-password.model.spec.ts` (cada regla, 7, 8, 128 y 129 caracteres, emoji, ñ y tildes, espacio), `password-rules.component.spec.ts`, `e2e`: "marks each rule while typing and saves only a valid, repeated password" |
| Contraseña rechazada por el backend | `reset-password.presenter.spec.ts` (`PASSWORD_TOO_WEAK`), `e2e`: "keeps what was typed when the backend rejects the password" |
| Nueva contraseña guardada con el enlace (restablecer y crear) | `passwords-http.service.spec.ts`, `reset-password.page.spec.ts`, `e2e`: "saves a valid password…" y "FR-ACC-009 saves the password of the initial administrator" |
| Solicitud de recuperación | `email-address.model.spec.ts`, `request-password-recovery.use-case.spec.ts`, `forgot-password.presenter.spec.ts`, `forgot-password.page.spec.ts`, `e2e`: "ask for a new link" |
| La contraseña no queda en el navegador (`NFR-SEC-001`) | `e2e`: "saves a valid password and leaves nothing of it in the browser" |
| Sin conexión no se da por guardado (`NFR-UX-003`) | `reset-password.page.spec.ts`, `forgot-password.page.spec.ts`, `auth.layout.spec.ts`, `e2e`: "never shows the password as saved without connection" |
| Validación mientras se escribe, en la página | `reset-password.page.spec.ts` ("marks the rules while the user types…", "does not save when Enter is pressed…"), `forgot-password.page.spec.ts` ("explains the form of a valid email…", "does not send when Enter is pressed…") |
| Presentador de vista pasiva | `reset-password.presenter.spec.ts` y `forgot-password.presenter.spec.ts`, con un doble de la vista; `module-boundaries.spec.ts` y `layer-naming.spec.ts` (`*.view.ts`) |
| Nombre del negocio por ambiente | `app-environment.spec.ts`, `business-title.strategy.spec.ts`, `app.config.spec.ts`, las pruebas de páginas y layouts con "Hielos Prueba", `main.spec.ts` |
| Atomic design (ADR-008), una carpeta por pieza y plantillas aparte | `layer-naming.spec.ts` (`ownFolder` y `component-max-inline-declarations`), `module-boundaries.spec.ts`, `naming-review.spec.ts` |

## Pendientes y riesgos

- El paquete inicial quedó en 497,66 kB tras la segunda revisión (499,02 kB en la primera), a 2 kB del aviso de 500 kB del presupuesto de `angular.json` (antes 486,66 kB). Crece por la ruta `auth` y `AuthLayout`; las pantallas van en el archivo diferido. La próxima pantalla puede disparar el aviso: conviene revisar el presupuesto o mover más a carga diferida.
- No se probó contra el backend real: Playwright simula la API con las respuestas del contrato OpenAPI. Para probarlo a mano, arrancar el backend con el perfil `dev` y el frontend con `npm start`, y abrir el enlace que el backend escribe en el log.
- El token queda en la URL y en el historial del navegador. Vence a los 30 minutos y sirve una vez; quitarlo de la barra con `history.replaceState` sería una mejora futura.
- Dentro de un mismo nivel de atomic design (un átomo que usa otro átomo), ESLint no distingue; lo cuida la revisión de código (ADR-008).
- Después de guardar no hay enlace a "Iniciar sesión": esa pantalla llega con `FR-ACC-001`.
- El `<title>` estático de `index.html` sigue diciendo "Hielos G&M" hasta que termina la primera navegación; `index.html` no pasa por los archivos de entorno.
- Los tres archivos de entorno tienen hoy el mismo nombre del negocio; cambiar uno exige compilar de nuevo.
- Los nombres de las piezas movidas cambiaron de ruta; ADR y planes anteriores conservan la ruta vieja como historia (`layouts/main.layout.ts` en NFR-UX-003).

## Commit sugerido

```
git commit -m "feat(FR-ACC-002): add password reset and recovery screens"
```
