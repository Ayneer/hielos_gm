# Acceso y sedes

Prioridad de todos: `MVP`. Convenciones y orden: [README](README.md).

## FR-ACC-009 · Administrador inicial

Orden: 16 · Depende de: NFR-SEC-001

**Criterio de aceptación:** La instalación nueva tiene un usuario con rol `ADMINISTRATOR`, nombre y correo; crea su contraseña por un enlace enviado a ese correo antes de usar la aplicación. El resto del perfil puede completarse después.

**Backend** · [x] hecho
- Provisión inicial y envío del enlace.
- Pruebas: Instalación nueva; acceso bloqueado sin contraseña.
- Nota: al arrancar, `InitialAdministratorRunner` llama a `ProvisionInitialAdministratorUseCase`, que crea en una transacción la organización sin nombre, el usuario `PENDING_PASSWORD` sin contraseña, el rol `ADMINISTRATOR` de organización, el enlace (solo el SHA-256 de su token, 30 minutos) y la auditoría, y envía el correo. Con un administrador ya existente no hace nada; una instalación nueva sin `INITIAL_ADMIN_NAME`, `INITIAL_ADMIN_EMAIL` o `APP_PUBLIC_URL` válidos no arranca. Perfiles `dev`, `qa` y `pdn`, con el correo en el log fuera de `pdn` ([ADR-006](../adr/ADR-006-administrador-inicial-y-enlaces.md), [plan](../planes/FR-ACC-009-backend.md)).

**Frontend** · [x] hecho
- Pantalla para crear la contraseña.
- Pruebas: Enlace válido e inválido.
- Nota: el enlace es `{APP_PUBLIC_URL}/auth/create-password?token=…` ([ADR-006](../adr/ADR-006-administrador-inicial-y-enlaces.md#3-enlaces-de-contraseña)). La pantalla usa el consumo del enlace (`POST /auth/password-reset`), que ya existe con el backend de [FR-ACC-002](#fr-acc-002--crear-y-recuperar-contraseña-por-correo).
- Nota: se hizo junto con el frontend de [FR-ACC-002](#fr-acc-002--crear-y-recuperar-contraseña-por-correo), con la aprobación del responsable (2026-12-15). `/auth/create-password` abre `ResetPasswordPage` con el título "Crea tu contraseña"; lo prueban `reset-password.page.spec.ts`, `access.routes.spec.ts` y `e2e/password-reset.e2e.ts` ([plan](../planes/FR-ACC-002-frontend.md)).

## FR-ACC-002 · Crear y recuperar contraseña por correo

Orden: 17 · Depende de: FR-ACC-009

**Criterio de aceptación:** Enlace de un solo uso, válido 30 minutos y almacenado de forma segura; usado o vencido no sirve.

**Backend** · [x] hecho
- Emisión, almacenamiento con hash y consumo del enlace.
- Pruebas: Enlace vigente, usado y vencido.
- Nota: desde [FR-ACC-003](#fr-acc-003--sesión-y-cierre), restablecer la contraseña también cierra, en la misma transacción, todas las sesiones abiertas del usuario ([plan](../planes/FR-ACC-003-backend.md)).
- Nota: la emisión y el almacenamiento con hash vienen de [FR-ACC-009](#fr-acc-009--administrador-inicial). `POST /auth/password-recovery` (`RequestPasswordRecoveryUseCase`) responde siempre 202 y, si el correo tiene cuenta, revoca sus enlaces sin usar y envía uno nuevo a `{APP_PUBLIC_URL}/auth/reset-password?token=…`. `POST /auth/password-reset` (`ResetPasswordUseCase`) responde 204: marca el enlace usado con una actualización condicional, guarda solo el hash Argon2id, deja al usuario `ACTIVE`, revoca los demás enlaces y audita `access.reset-password` cuando cambia el estado. Un enlace usado o inexistente responde `PASSWORD_LINK_INVALID`, uno vencido `PASSWORD_LINK_EXPIRED` y una contraseña fuera de la política (8 a 128 caracteres, con mayúscula, minúscula, número y carácter especial) `PASSWORD_TOO_WEAK`, todos con 400. Sin `Idempotency-Key` ni sesión ([ADR-006](../adr/ADR-006-administrador-inicial-y-enlaces.md#3-enlaces-de-contraseña), [plan](../planes/FR-ACC-002-backend.md)).

**Frontend** · [x] hecho
- Solicitud de recuperación y nueva contraseña.
- Pruebas: Mensajes de enlace vencido y validaciones.
- Nota: el enlace de recuperación es `{APP_PUBLIC_URL}/auth/reset-password?token=…`, y su pantalla llama a `POST /auth/password-reset`, como la de crear. Los códigos `PASSWORD_LINK_INVALID`, `PASSWORD_LINK_EXPIRED` y `PASSWORD_TOO_WEAK` ya están en `ApiErrorCode`; la política de contraseñas está en el esquema `PasswordResetRequest` de [OpenAPI](../openapi/hielos-gm.yaml).
- Nota: la contraseña escrita viaja como `RawPassword`, y la prueba de principio a fin comprueba con `e2e/support/browser-storage.ts` que no queda en el almacenamiento del navegador ([NFR-SEC-001](00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas)).
- Nota: módulo `features/access` bajo `/auth`, dentro de `AuthLayout`. `/auth/reset-password?token=…` (`ResetPasswordPage`) marca las reglas de la contraseña mientras se escribe (`NewPassword`, las mismas de `NewPasswordValue`), pide repetirla y solo guarda con todas las reglas, las dos iguales y conexión. Un enlace usado o vencido muestra el `detail` del backend y ofrece "Pedir un enlace nuevo"; una contraseña rechazada o una falla de red conservan lo escrito. `/auth/forgot-password` (`ForgotPasswordPage`) muestra la misma respuesta exista o no el correo. La página valida mientras se escribe e implementa la vista de su presentador, que llama al caso de uso y decide por el código de error; el nombre del negocio sale de los archivos de entorno (`dev`, `qa`, `pdn`). Los componentes siguen atomic design, cada uno en su carpeta ([ADR-001](../adr/ADR-001-arquitectura-base.md#frontend), [ADR-008](../adr/ADR-008-atomic-design-frontend.md), [plan](../planes/FR-ACC-002-frontend.md)).

## FR-ACC-001 · Inicio de sesión

Orden: 18 · Depende de: FR-ACC-009, FR-ACC-002

**Criterio de aceptación:** Un usuario activo con correo y contraseña válidos accede a sus sedes y funciones; si no, se rechaza.

**Backend** · [x] hecho
- Autenticación.
- Pruebas: Credenciales válidas, inválidas y usuario inhabilitado.
- Nota: `POST /auth/login` (`SignInUseCase`) comprueba la contraseña con Argon2id y, si el usuario está `ACTIVE`, guarda en `access.session` solo el SHA-256 de un token aleatorio de 256 bits, con vencimiento a las 24 horas. Responde 200 con `{ user, roles, expiresAt }` y el token solo en la cookie `HGM_SESSION` (`HttpOnly`, `Secure`, `SameSite=Strict`, `Path=/api`). Un correo sin cuenta, una contraseña incorrecta o un usuario que no puede iniciar sesión responden igual, 401 con `INVALID_CREDENTIALS`, y sin cuenta se calcula igual un Argon2id para no delatarla por el tiempo. Sin auditoría ni `Idempotency-Key` ([ADR-009](../adr/ADR-009-autenticacion-y-sesion.md), [plan](../planes/FR-ACC-001-backend.md)).
- Nota: el estado inhabilitado aún no existe; "usuario inhabilitado" se prueba hoy con `PENDING_PASSWORD`, y [FR-ACC-004](#fr-acc-004--inhabilitar-usuarios) lo cubrirá con `User.canSignIn()`. Desde [FR-ORG-002](#fr-org-002--separación-de-datos-por-sede), la respuesta también trae en `sites` las sedes que ve el usuario (decisión del responsable, 2026-12-18).

**Frontend** · [x] hecho
- Pantalla de ingreso.
- Pruebas: Ingreso correcto y rechazado.
- Nota: `/auth/login` (`SignInPage`, dentro de `AuthLayout`) llama a `POST /auth/login` con `SessionsHttpService` y `SignInUseCase`. Pide un correo con forma válida y una contraseña no vacía, sin las reglas de [FR-ACC-002](#fr-acc-002--crear-y-recuperar-contraseña-por-correo). Al entrar abre `/`; un 401 `INVALID_CREDENTIALS` muestra el `detail` del backend, conserva el correo y borra la contraseña. El token queda en la cookie `HttpOnly` y el frontend no guarda nada de la sesión ([ADR-009](../adr/ADR-009-autenticacion-y-sesion.md#2-cookie-httponly), [plan](../planes/FR-ACC-001-frontend.md)).
- Nota: la contraseña escrita viaja como `RawPassword`, y `e2e/sign-in.e2e.ts` comprueba con `e2e/support/browser-storage.ts` que no queda en el almacenamiento del navegador ([NFR-SEC-001](00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas)). El campo de contraseña tiene un ícono de ojo al final para mostrar lo escrito, también en las pantallas de FR-ACC-002.
- Nota: la pantalla no guarda la respuesta del ingreso. Desde [FR-ACC-003](#fr-acc-003--sesión-y-cierre), al abrir `/` el guard lee la sesión con `GET /auth/session` y la deja en memoria, y con una sesión vigente `/auth/login` lleva a `/`. `UserSession`, `RoleAssignment` y `RoleScope` pasaron a `shared/model` de la aplicación porque también los usan `core` y el layout.

## FR-ACC-003 · Sesión y cierre

Orden: 19 · Depende de: FR-ACC-001

**Criterio de aceptación:** La sesión dura al menos 24 horas; al cerrarla su token deja de servir.

**Backend** · [x] hecho
- Expiración y revocación.
- Pruebas: Sesión vigente, vencida y cerrada.
- Nota: la tabla `access.session` (solo el SHA-256 del token, `expires_at` a las 24 horas y `revoked_at`) y la cookie `HGM_SESSION` llegaron con [FR-ACC-001](#fr-acc-001--inicio-de-sesión). La sesión dura 24 horas fijas, sin renovarse al usarla.
- Nota: `SessionWebFilter` lee la cookie en toda ruta `/api/**` salvo las públicas (`/auth/login`, `/auth/logout`, `/auth/password-recovery` y `/auth/password-reset`) y, con `FindCurrentSessionUseCase`, la acepta solo si está abierta, no venció y su usuario puede iniciar sesión (`User.canSignIn()`). Si no, responde 401 `SESSION_INVALID` ("Tu sesión terminó. Inicia sesión de nuevo.") antes de llegar a la ruta. `GET /auth/session` devuelve `{ data: { user, roles, expiresAt } }`, lo mismo que el ingreso, para recuperar la sesión al recargar. `POST /auth/logout` (`SignOutUseCase`) responde siempre 204: llena `revoked_at` si la sesión sigue abierta y borra la cookie (`Max-Age=0`). Restablecer la contraseña cierra todas las sesiones abiertas del usuario ([FR-ACC-002](#fr-acc-002--crear-y-recuperar-contraseña-por-correo)). Un usuario puede tener varias sesiones abiertas; verlas y cerrar cualquiera llega con [FR-ACC-011](#fr-acc-011--sesiones-abiertas), y el aviso por correo de cada ingreso con [FR-ACC-012](#fr-acc-012--aviso-de-nuevo-inicio-de-sesión). Las sesiones vencidas no se borran todavía ([ADR-009](../adr/ADR-009-autenticacion-y-sesion.md), [plan](../planes/FR-ACC-003-backend.md)).

**Frontend** · [x] hecho
- Mantiene la sesión y permite cerrarla.
- Pruebas: Redirección al vencer o cerrar.
- Nota: `CurrentSessionService` (`core/session`) guarda la sesión solo en memoria, como signal: el usuario, los roles y el vencimiento, nunca el token ni nada en el almacenamiento del navegador. `sessionRequiredGuard` protege todo lo que abre `MainLayout`: con una sesión vigente en memoria entra; si no, como al recargar, la lee con `GET /auth/session` y, sin sesión, abre `/auth/login`. `noSessionGuard` protege `/auth/login` y `/auth/forgot-password`: con una sesión vigente lleva a `/`. Los enlaces del correo (`/auth/create-password` y `/auth/reset-password`) abren aunque haya sesión, porque su token es de un solo uso y restablecer la contraseña cierra todas las sesiones (decisión del responsable, 2026-12-17).
- Nota: la sesión termina sola de dos formas. Al llegar `expiresAt`, un temporizador pregunta al backend y, si responde 401 `SESSION_INVALID`, abre `/auth/login`; si el backend todavía la acepta, vuelve a preguntar un minuto después. Además, `sessionExpiredInterceptor` recibe el 401 `SESSION_INVALID` de cualquier ruta de la API (salvo la lectura de la sesión) y hace lo mismo. En los dos casos el ingreso muestra el `detail` del backend ("Tu sesión terminó. Inicia sesión de nuevo."), que viaja en el estado de la navegación (`SessionEndedNotice`).
- Nota: el encabezado de `MainLayout` muestra el nombre del usuario y el botón "Cerrar sesión" (solo el ícono en celular). El botón llama a `POST /auth/logout` y abre `/auth/login` sin aviso. Sin conexión queda desactivado, y si el cierre falla la sesión sigue abierta y el layout muestra el mensaje. Mientras se cierra, una capa de carga ("Cerrando sesión…", `LoadingOverlayComponent`) cubre la pantalla y el resto del layout queda `inert`, sin clics ni teclado. Tras cerrar o terminar la sesión, el ingreso abre sin volver a preguntar al backend (`knowsThereIsNoSession()`), para que con red lenta no quede el encabezado a medio cerrar.
- Nota (revisión del responsable con red lenta, 2026-12-17): al iniciar sesión, "Ingresando…" sigue activo, con un indicador de carga, hasta que la pantalla principal termina de leer la sesión, así que no se puede enviar un segundo ingreso. Mientras tanto, la misma capa de carga ("Ingresando…") cubre la pantalla y la página queda `inert`, sin poder abrir "¿Olvidaste tu contraseña?" ni editar los campos. El indicador está en `ButtonComponent` y aparece en todo botón ocupado ([ADR-001](../adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture), [ADR-009](../adr/ADR-009-autenticacion-y-sesion.md#6-sesión-en-cada-solicitud-y-cierre-fr-acc-003), [plan](../planes/FR-ACC-003-frontend.md)).

## FR-ORG-003 · Crear y editar sedes

Orden: 20 · Depende de: FR-ACC-001

**Criterio de aceptación:** Solo el Administrador crea y edita sedes. Los almacenamientos son de [FR-ORG-001](#fr-org-001--almacenamientos-y-capacidad) (decisión del responsable, 2026-12-18).

**Backend** · [x] hecho
- Gestión de sedes restringida.
- Pruebas: Rechazo a otros roles.
- Nota: `GET /sites` lista las sedes de la organización por nombre, `POST /sites` (`CreateSiteUseCase`, con `Idempotency-Key`) crea una sede `ACTIVE` en la versión 0 y `PUT /sites/{siteId}` (`RenameSiteUseCase`) cambia el nombre si la sede sigue en la versión leída; si no, 409 `CONCURRENT_MODIFICATION`. El nombre es obligatorio, sin espacios alrededor y de hasta 100 caracteres (`SITE_NAME_INVALID`), y único en la organización sin distinguir mayúsculas (`SITE_NAME_TAKEN`, índice `site_name_uk`). Una sede ajena o inexistente responde 404. Crear y renombrar se auditan (`organization.create-site`, `organization.rename-site`) en la misma transacción, con el usuario de la sesión. Las tres rutas son solo del Administrador: `SessionWebFilter` deja en la solicitud el solicitante (`RequesterValue`) y el caso de uso responde 403 `ACCESS_DENIED` a cualquier otro rol ([ADR-009, sección 7](../adr/ADR-009-autenticacion-y-sesion.md#7-quién-pide-en-cada-solicitud-fr-org-003), [plan](../planes/FR-ORG-003-backend.md)). Inhabilitar una sede queda para más adelante.

**Frontend** · [x] hecho
- Pantalla de sedes.
- Pruebas: Opciones ocultas sin permiso.
- Nota: el módulo `organization` abre `SitesPage` en `/sites`, con el formulario "Nueva sede" y la lista por nombre, donde cada sede se renombra en su fila con la versión leída. La opción "Sedes" del menú de `MainLayout` solo aparece con `ADMINISTRATOR` de alcance de organización (`UserSession.hasOrganizationRole`), y `administratorRequiredGuard` devuelve a `/` a cualquier otro usuario sin llamar a la API. Crear usa `Idempotency-Key` con `SaveAttempt`; un nombre repetido o no válido se muestra bajo el campo, y `CONCURRENT_MODIFICATION` o 404 cierran la edición y vuelven a leer la lista ([ADR-001, sección 2](../adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture), [plan](../planes/FR-ORG-003-frontend.md)).

## FR-ORG-002 · Separación de datos por sede

Orden: 21 · Depende de: FR-ORG-003

**Criterio de aceptación:** Operaciones, inventarios y cuentas quedan en su sede y no se mezclan.

**Backend** · [x] hecho
- Todo registro lleva sede y se filtra por ella.
- Pruebas: Aislamiento entre dos sedes.
- Nota: cada solicitud sobre datos de una sede envía la sede activa en el encabezado `X-Site-Id`, y el caso de uso la comprueba con `FindSiteUseCase` antes de leer o escribir: sin ella responde 400 `ACTIVE_SITE_REQUIRED` ("Elige la sede en la que estás trabajando e intenta de nuevo."); una sede que no existe, es de otra organización o el usuario no ve responde 404. El Administrador ve todas las sedes de la organización, incluidas las futuras, y un rol de sede solo la suya (`RequesterValue.canSee`); el ingreso y `GET /auth/session` traen esas sedes en `sites` para el selector ([ADR-011](../adr/ADR-011-sede-activa.md), [plan](../planes/FR-ORG-002-backend.md)).
- Nota: como aún no hay ventas, inventario ni cuentas, el aislamiento se demuestra con los almacenamientos de [FR-ORG-001](#fr-org-001--almacenamientos-y-capacidad), que se adelantan en lo básico: crear, listar y ver uno, siempre en la sede activa (decisión del responsable, 2026-12-19). Lo creado en una sede no aparece en otra, y pedirlo desde otra sede responde 404. Cada tabla por sede lleva `organization_id` y `site_id`, y toda consulta filtra por las dos.

**Frontend** · [x] hecho
- Selector de sede activa visible.
- Pruebas: Cambio de sede.
- Nota: el encabezado de `MainLayout` muestra siempre el selector "Sede activa" con las `sites` de la sesión (`UserSession.sites`, `VisibleSite`); en celular ocupa su propia línea bajo el título. `ActiveSiteService` (`core/session`) guarda la sede elegida en el `sessionStorage` de la pestaña, por medio de `BrowserStorageService` (`core/storage`, la única puerta al almacenamiento del navegador): al recargar se conserva y otra pestaña puede trabajar en otra sede. Sin elección, o si la sede guardada ya no está en la sesión, la activa es la primera por nombre; sin sedes, el selector dice "Sin sedes". Cerrar sesión o su fin borra la sede guardada. Los servicios HTTP marcan cada solicitud de una sede con `withActiveSite()` y `activeSiteInterceptor` agrega `X-Site-Id`; mientras viaja un cambio sobre una sede el selector espera ([ADR-011](../adr/ADR-011-sede-activa.md), [plan](../planes/FR-ORG-002-frontend.md)).
- Nota: el cambio de sede se ve en la página "Almacenamientos" (`/storage-locations`, solo del Administrador), que adelanta lo básico de [FR-ORG-001](#fr-org-001--almacenamientos-y-capacidad): lista, crea y edita los almacenamientos de la sede activa (decisión del responsable, 2026-12-19). Al cambiar de sede la página vuelve a leer la lista, descarta la de la sede anterior que aún no llegaba y cierra los formularios. Crear o renombrar una sede vuelve a leer la sesión para que el selector la muestre sin recargar, y un 404 de la sede activa también, para quitar una sede que el usuario ya no ve.

## FR-ACC-005 · Roles y catálogo de permisos

Orden: 23 · Depende de: FR-ACC-009

**Criterio de aceptación:** Existe `ADMINISTRATOR`; se crean roles con permisos del catálogo fijo, nunca códigos nuevos.

**Backend** · [ ] pendiente
- Catálogo fijo y gestión de roles.
- Pruebas: Rechazo de permisos inexistentes.

**Frontend** · [ ] pendiente
- Pantalla de roles.
- Pruebas: Crear y editar un rol.

## FR-ACC-006 · Roles por sede

Orden: 24 · Depende de: FR-ACC-005, FR-ORG-003

**Criterio de aceptación:** El Administrador abarca toda la organización, incluidas sedes futuras; los demás roles se asignan por sede, uno activo por usuario y sede.

**Backend** · [ ] pendiente
- Asignaciones y alcance.
- Pruebas: Rol único por sede; sede nueva visible al Administrador.

**Frontend** · [ ] pendiente
- Asignación de usuarios a sedes.
- Pruebas: Asignación y cambio de rol.

## FR-ACC-007 · Autorización en cada acción

Orden: 25 · Depende de: FR-ACC-006, FR-ORG-002

**Criterio de aceptación:** Se valida organización, sede, rol y permiso; el rechazo no revela datos de otra sede.

**Backend** · [ ] pendiente
- Autorización por acción.
- Pruebas: Sin permiso y sede ajena.

**Frontend** · [ ] pendiente
- Menús y acciones según permisos.
- Pruebas: Vista por rol.

## FR-ACC-004 · Inhabilitar usuarios

Orden: 27 · Depende de: FR-ACC-003, FR-ACC-007

**Criterio de aceptación:** El usuario inhabilitado no ingresa ni usa sesiones abiertas; su historial se conserva.

**Backend** · [ ] pendiente
- Baja lógica y revocación de sesiones.
- Pruebas: Sesión abierta al inhabilitar.
- Nota: el inicio de sesión ya rechaza a quien no cumple `User.canSignIn()` ([FR-ACC-001](#fr-acc-001--inicio-de-sesión)); el estado inhabilitado debe hacer que responda falso y traer su prueba de ingreso rechazado, y revocar es llenar `access.session.revoked_at` ([ADR-009](../adr/ADR-009-autenticacion-y-sesion.md)). Desde [FR-ACC-003](#fr-acc-003--sesión-y-cierre), `FindCurrentSessionUseCase` también rechaza la sesión de un usuario sin `canSignIn()`, y `SessionRepository.revokeOpenSessionsOfUser` ya cierra todas las sesiones abiertas de un usuario.

**Frontend** · [ ] pendiente
- Acción de inhabilitar.
- Pruebas: Confirmación y estado.

## FR-ACC-010 · Al menos un administrador activo

Orden: 28 · Depende de: FR-ACC-004, FR-ACC-006

**Criterio de aceptación:** No se puede inhabilitar ni quitar el rol al único administrador activo.

**Backend** · [ ] pendiente
- Regla de protección.
- Pruebas: Único administrador y cambios simultáneos.

**Frontend** · [ ] pendiente
- Mensaje que explica el rechazo.
- Pruebas: Mensaje de rechazo.

## FR-ACC-008 · Auditoría de cambios sensibles

Orden: 29 · Depende de: FR-ACC-007, NFR-SEC-004

**Criterio de aceptación:** Cambios de precio o costo, ajustes, cancelaciones, permisos y caja guardan actor, fecha, valores anterior y nuevo y motivo cuando aplique.

**Backend** · [ ] pendiente
- Eventos de auditoría por acción sensible.
- Pruebas: Contenido de cada evento.

**Frontend** · [ ] pendiente
- Captura del motivo cuando aplique.
- Pruebas: Motivo obligatorio.

## FR-ACC-011 · Sesiones abiertas

Orden: 30 · Depende de: FR-ACC-003

**Criterio de aceptación:** Cada usuario ve sus sesiones vigentes, con el navegador y el sistema, el inicio, el vencimiento y cuál es la actual, y puede cerrar cualquiera o todas las demás; la sesión cerrada deja de servir al instante. Nunca ve ni cierra sesiones de otro usuario.

**Backend** · [ ] pendiente
- Guardar el navegador y el sistema de cada sesión, listar las vigentes del usuario y cerrarlas.
- Pruebas: Lista solo con las vigentes propias; cerrar otra sesión, cerrar la actual y cerrar las demás; rechazo de una sesión ajena.
- Nota: al iniciar sesión se guarda el `User-Agent` en `access.session` (`userAgent?` de [MODELO-LOGICO](../MODELO-LOGICO.md)); no se guarda la IP. Cerrar reutiliza `revoked_at` de [FR-ACC-003](#fr-acc-003--sesión-y-cierre). Rutas previstas: `GET /auth/sessions`, `DELETE /auth/sessions/{sessionId}` y `POST /auth/sessions/close-others`; se fijan en OpenAPI con el plan.

**Frontend** · [ ] pendiente
- Apartado de sesiones abiertas con la opción de cerrar cada una y las demás.
- Pruebas: Lista, cierre de una sesión y de las demás; cerrar la actual lleva a `/auth/login`.

## FR-ACC-012 · Aviso de nuevo inicio de sesión

Orden: 31 · Depende de: FR-ACC-001, FR-ACC-011

**Criterio de aceptación:** Cada inicio de sesión exitoso envía un correo al usuario con la fecha y la hora (en `America/Bogota`), el navegador y el sistema, y le indica cambiar su contraseña si no reconoce el ingreso. Un ingreso rechazado no envía correo, y una falla del correo no impide entrar.

**Backend** · [ ] pendiente
- Correo al abrir cada sesión.
- Pruebas: Ingreso exitoso con correo; ingreso rechazado sin correo; falla del correo sin bloquear el ingreso.
- Nota: el correo sale después de guardar la sesión e incluye el enlace a `{APP_PUBLIC_URL}/auth/forgot-password`; restablecer la contraseña cierra todas las sesiones ([FR-ACC-003](#fr-acc-003--sesión-y-cierre)). Como los demás correos, el envío real solo ocurre en `pdn` y en `dev`, `qa` y las pruebas se escribe en el log ([ADR-006](../adr/ADR-006-administrador-inicial-y-enlaces.md)). Toma el navegador y el sistema que guarda [FR-ACC-011](#fr-acc-011--sesiones-abiertas).

**Frontend:** No aplica

## FR-ORG-004 · Perfil del negocio

Orden: 32 · Depende de: FR-ACC-007

**Criterio de aceptación:** El Administrador configura nombre, logo, teléfono/WhatsApp, ubicación y datos adicionales de los comprobantes.

**Backend** · [ ] pendiente
- Perfil y logo.
- Pruebas: Guardado y permiso.

**Frontend** · [ ] pendiente
- Formulario del perfil.
- Pruebas: Datos adicionales configurables.

## FR-ORG-001 · Almacenamientos y capacidad

Orden: 33 · Depende de: FR-ORG-003, FR-ACC-007, FR-CAT-004

**Criterio de aceptación:** Uno o varios por sede con nombre, unidad de medida del catálogo ([FR-CAT-004](02-catalogo-clientes.md#fr-cat-004--unidades-de-medida)) y capacidad. Solo productos de su misma unidad; no se reduce la capacidad por debajo de lo almacenado. Excederla se advierte, no se bloquea, y desde la advertencia se puede actualizar la capacidad (decisión del responsable, 2026-12-19).

**Backend** · [ ] pendiente
- Gestión y validaciones de capacidad.
- Pruebas: Unidad incompatible y reducción inválida.
- Nota: [FR-ORG-002](#fr-org-002--separación-de-datos-por-sede) adelantó lo básico (decisión del responsable, 2026-12-19): la tabla `organization.storage_location` y `GET/POST /storage-locations` y `GET/PUT /storage-locations/{storageLocationId}` de la sede activa, solo del Administrador. Editar cambia nombre y capacidad con la versión leída y audita solo lo que cambió. El nombre es obligatorio, sin espacios alrededor y de hasta 100 caracteres (`STORAGE_LOCATION_NAME_INVALID`); la unidad era el código fijo `KG` (`STORAGE_UNIT_INVALID` si falta o es otra) hasta [FR-CAT-004](02-catalogo-clientes.md#fr-cat-004--unidades-de-medida), que la reemplaza por una unidad activa del catálogo y permite cambiarla al editar (decisión del responsable, 2026-12-19); la capacidad es mayor que 0, con hasta 3 decimales y hasta 999999999.999 (`STORAGE_CAPACITY_INVALID`). Listar y ver almacenamientos es hoy solo del Administrador porque no hay otros roles; con [FR-ACC-007](#fr-acc-007--autorización-en-cada-acción) se abre a otros permisos de la sede. Faltan aquí inhabilitar, la regla de misma unidad con el producto, no cambiar la unidad si el almacenamiento tiene producto asignado (con su propio código de error), la reducción por debajo de lo almacenado y decidir si el nombre es único en la sede.

**Frontend** · [ ] pendiente
- Pantalla de almacenamientos.
- Pruebas: Mensajes de validación.
- Nota: [FR-ORG-002](#fr-org-002--separación-de-datos-por-sede) adelantó lo básico (decisión del responsable, 2026-12-19): la página `StorageLocationsPage` en `/storage-locations`, solo del Administrador, lista, crea y edita nombre y capacidad en la sede activa, con los mensajes de nombre y capacidad bajo cada campo. La capacidad se escribe en formato colombiano, como el dinero (`1.500,25`: punto entre miles y coma antes de hasta 3 decimales), y viaja al backend como cadena con punto (`StorageCapacity`). La unidad es un selector con "kg" que no se edita. El formulario de crear se abre en una modal con "Nuevo almacenamiento" y termina en Cancelar y Crear (ajuste del responsable, 2026-12-19). Cada almacenamiento es una tarjeta con su capacidad, un menú de tres puntos (hoy solo Editar, que abre otra modal) y una barra de lo almacenado contra la capacidad: verde, ámbar desde 80 % y roja con aviso al superarla, porque la capacidad es una referencia (elección del responsable, 2026-12-19). Lo almacenado llega con [FR-INV-004](04-inventario-produccion.md#fr-inv-004--consulta-de-existencias); hasta entonces la barra muestra 0. Faltan aquí lo que falta en el backend: inhabilitar, la unidad compatible y la capacidad por debajo de lo almacenado.
