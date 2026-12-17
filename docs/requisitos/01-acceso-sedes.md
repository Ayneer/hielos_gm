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
- Nota: el estado inhabilitado aún no existe; "usuario inhabilitado" se prueba hoy con `PENDING_PASSWORD`, y [FR-ACC-004](#fr-acc-004--inhabilitar-usuarios) lo cubrirá con `User.canSignIn()`. Las sedes del usuario llegan con [FR-ORG-003](#fr-org-003--crear-y-editar-sedes); hoy la respuesta trae los roles.

**Frontend** · [x] hecho
- Pantalla de ingreso.
- Pruebas: Ingreso correcto y rechazado.
- Nota: `/auth/login` (`SignInPage`, dentro de `AuthLayout`) llama a `POST /auth/login` con `SessionsHttpService` y `SignInUseCase`. Pide un correo con forma válida y una contraseña no vacía, sin las reglas de [FR-ACC-002](#fr-acc-002--crear-y-recuperar-contraseña-por-correo). Al entrar abre `/`; un 401 `INVALID_CREDENTIALS` muestra el `detail` del backend, conserva el correo y borra la contraseña. El token queda en la cookie `HttpOnly` y el frontend no guarda nada de la sesión ([ADR-009](../adr/ADR-009-autenticacion-y-sesion.md#2-cookie-httponly), [plan](../planes/FR-ACC-001-frontend.md)).
- Nota: la contraseña escrita viaja como `RawPassword`, y `e2e/sign-in.e2e.ts` comprueba con `e2e/support/browser-storage.ts` que no queda en el almacenamiento del navegador ([NFR-SEC-001](00-no-funcionales.md#nfr-sec-001--almacenamiento-seguro-de-contraseñas)). El campo de contraseña tiene un ícono de ojo al final para mostrar lo escrito, también en las pantallas de FR-ACC-002.
- Nota: la respuesta (usuario, roles y vencimiento) no se guarda en memoria todavía; al recargar se pierde. Leer la sesión vigente y redirigir sin sesión llegan con [FR-ACC-003](#fr-acc-003--sesión-y-cierre).

## FR-ACC-003 · Sesión y cierre

Orden: 19 · Depende de: FR-ACC-001

**Criterio de aceptación:** La sesión dura al menos 24 horas; al cerrarla su token deja de servir.

**Backend** · [ ] pendiente
- Expiración y revocación.
- Pruebas: Sesión vigente, vencida y cerrada.
- Nota: la tabla `access.session` (solo el SHA-256 del token, `expires_at` a las 24 horas y `revoked_at`) y la cookie `HGM_SESSION` llegaron con [FR-ACC-001](#fr-acc-001--inicio-de-sesión). Falta leer la cookie en cada solicitud, rechazar la sesión vencida o revocada y `POST /auth/logout` ([ADR-009, sección 5](../adr/ADR-009-autenticacion-y-sesion.md#5-qué-llega-con-cada-requisito)).

**Frontend** · [ ] pendiente
- Mantiene la sesión y permite cerrarla.
- Pruebas: Redirección al vencer o cerrar.

## FR-ORG-003 · Crear y editar sedes

Orden: 20 · Depende de: FR-ACC-001

**Criterio de aceptación:** Solo el Administrador crea y edita sedes y almacenamientos.

**Backend** · [ ] pendiente
- Gestión de sedes restringida.
- Pruebas: Rechazo a otros roles.

**Frontend** · [ ] pendiente
- Pantalla de sedes.
- Pruebas: Opciones ocultas sin permiso.

## FR-ORG-002 · Separación de datos por sede

Orden: 21 · Depende de: FR-ORG-003

**Criterio de aceptación:** Operaciones, inventarios y cuentas quedan en su sede y no se mezclan.

**Backend** · [ ] pendiente
- Todo registro lleva sede y se filtra por ella.
- Pruebas: Aislamiento entre dos sedes.

**Frontend** · [ ] pendiente
- Selector de sede activa visible.
- Pruebas: Cambio de sede.

## FR-ACC-005 · Roles y catálogo de permisos

Orden: 22 · Depende de: FR-ACC-009

**Criterio de aceptación:** Existe `ADMINISTRATOR`; se crean roles con permisos del catálogo fijo, nunca códigos nuevos.

**Backend** · [ ] pendiente
- Catálogo fijo y gestión de roles.
- Pruebas: Rechazo de permisos inexistentes.

**Frontend** · [ ] pendiente
- Pantalla de roles.
- Pruebas: Crear y editar un rol.

## FR-ACC-006 · Roles por sede

Orden: 23 · Depende de: FR-ACC-005, FR-ORG-003

**Criterio de aceptación:** El Administrador abarca toda la organización, incluidas sedes futuras; los demás roles se asignan por sede, uno activo por usuario y sede.

**Backend** · [ ] pendiente
- Asignaciones y alcance.
- Pruebas: Rol único por sede; sede nueva visible al Administrador.

**Frontend** · [ ] pendiente
- Asignación de usuarios a sedes.
- Pruebas: Asignación y cambio de rol.

## FR-ACC-007 · Autorización en cada acción

Orden: 24 · Depende de: FR-ACC-006, FR-ORG-002

**Criterio de aceptación:** Se valida organización, sede, rol y permiso; el rechazo no revela datos de otra sede.

**Backend** · [ ] pendiente
- Autorización por acción.
- Pruebas: Sin permiso y sede ajena.

**Frontend** · [ ] pendiente
- Menús y acciones según permisos.
- Pruebas: Vista por rol.

## FR-ACC-004 · Inhabilitar usuarios

Orden: 26 · Depende de: FR-ACC-003, FR-ACC-007

**Criterio de aceptación:** El usuario inhabilitado no ingresa ni usa sesiones abiertas; su historial se conserva.

**Backend** · [ ] pendiente
- Baja lógica y revocación de sesiones.
- Pruebas: Sesión abierta al inhabilitar.
- Nota: el inicio de sesión ya rechaza a quien no cumple `User.canSignIn()` ([FR-ACC-001](#fr-acc-001--inicio-de-sesión)); el estado inhabilitado debe hacer que responda falso y traer su prueba de ingreso rechazado, y revocar es llenar `access.session.revoked_at` ([ADR-009](../adr/ADR-009-autenticacion-y-sesion.md)).

**Frontend** · [ ] pendiente
- Acción de inhabilitar.
- Pruebas: Confirmación y estado.

## FR-ACC-010 · Al menos un administrador activo

Orden: 27 · Depende de: FR-ACC-004, FR-ACC-006

**Criterio de aceptación:** No se puede inhabilitar ni quitar el rol al único administrador activo.

**Backend** · [ ] pendiente
- Regla de protección.
- Pruebas: Único administrador y cambios simultáneos.

**Frontend** · [ ] pendiente
- Mensaje que explica el rechazo.
- Pruebas: Mensaje de rechazo.

## FR-ACC-008 · Auditoría de cambios sensibles

Orden: 28 · Depende de: FR-ACC-007, NFR-SEC-004

**Criterio de aceptación:** Cambios de precio o costo, ajustes, cancelaciones, permisos y caja guardan actor, fecha, valores anterior y nuevo y motivo cuando aplique.

**Backend** · [ ] pendiente
- Eventos de auditoría por acción sensible.
- Pruebas: Contenido de cada evento.

**Frontend** · [ ] pendiente
- Captura del motivo cuando aplique.
- Pruebas: Motivo obligatorio.

## FR-ORG-004 · Perfil del negocio

Orden: 29 · Depende de: FR-ACC-007

**Criterio de aceptación:** El Administrador configura nombre, logo, teléfono/WhatsApp, ubicación y datos adicionales de los comprobantes.

**Backend** · [ ] pendiente
- Perfil y logo.
- Pruebas: Guardado y permiso.

**Frontend** · [ ] pendiente
- Formulario del perfil.
- Pruebas: Datos adicionales configurables.

## FR-ORG-001 · Almacenamientos y capacidad

Orden: 30 · Depende de: FR-ORG-003, FR-ACC-007

**Criterio de aceptación:** Uno o varios por sede con nombre, unidad (kg en Hielos G&M) y capacidad. Solo productos de unidad compatible; no se reduce la capacidad por debajo de lo almacenado ni se excede, salvo con advertencia en migración abierta.

**Backend** · [ ] pendiente
- Gestión y validaciones de capacidad.
- Pruebas: Unidad incompatible y reducción inválida.

**Frontend** · [ ] pendiente
- Pantalla de almacenamientos.
- Pruebas: Mensajes de validación.
