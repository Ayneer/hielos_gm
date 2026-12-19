# Requisitos no funcionales

Prioridad de todos: `MVP`. Convenciones y orden: [README](README.md).

## NFR-MNT-001 · Idioma técnico y de documentación

Orden: 1 · Depende de: —

**Criterio de aceptación:** Código, contratos API, estados, campos, enums y comentarios en inglés; documentación de producto en español.

**Backend** · [x] hecho
- Identificadores y comentarios en inglés.
- Pruebas: Revisión automática de estilo y nombres.
- Nota: desde el 2026-12-14 los paquetes y sufijos que revisa `LayerNamingRules` son los del scaffold de Bancolombia ([ADR-004](../adr/ADR-004-estructura-scaffold-backend.md), [plan](../planes/REFACTOR-backend-scaffold.md)).

**Frontend** · [x] hecho
- Identificadores y comentarios en inglés; textos visibles en español.
- Pruebas: Revisión automática de estilo y nombres.

## NFR-BE-001 · Creación del proyecto backend

Orden: 2 · Depende de: NFR-MNT-001

**Criterio de aceptación:** Proyecto en `backend/` con Java 25, Spring Boot 4.2.x, WebFlux y Gradle 9.1 o superior con su wrapper. Compila y prueba con un solo comando en un equipo limpio.

**Backend** · [x] hecho
- Proyecto Gradle con toolchain de Java 25, wrapper versionado y WebFlux reactivo, sin llamadas bloqueantes en los flujos reactivos.
- Pruebas: Arranque de la aplicación y verificación de que no hay llamadas bloqueantes.

**Frontend:** No aplica

## NFR-FE-001 · Creación del proyecto frontend

Orden: 3 · Depende de: NFR-MNT-001

**Criterio de aceptación:** Proyecto en `frontend/` con Angular 22. Instala, compila y prueba desde un equipo limpio con las versiones fijadas.

**Backend:** No aplica

**Frontend** · [x] hecho
- Proyecto Angular 22 con TypeScript estricto, dependencias fijadas y diseño para celular, tablet y escritorio.
- Pruebas: Arranque de la aplicación y compilación de producción.

## NFR-TST-001 · Pruebas del backend

Orden: 4 · Depende de: NFR-BE-001

**Criterio de aceptación:** Pruebas unitarias y de integración; al menos 80 % de líneas y ramas de todo el código, con el 100 % como meta. Cada criterio de aceptación tiene al menos una prueba.

**Backend** · [x] hecho
- JUnit, `StepVerifier` y `WebTestClient`; reporte de cobertura que falla por debajo de 80 % y advierte por debajo de 100 %. Las pruebas con base de datos se definen tras su ADR.
- Pruebas: El propio reporte de cobertura.

**Frontend:** No aplica

## NFR-TST-002 · Pruebas del frontend

Orden: 5 · Depende de: NFR-FE-001

**Criterio de aceptación:** Pruebas unitarias y de componentes con al menos 80 % de líneas y ramas de todo el código, con el 100 % como meta; flujos críticos (vender, cobrar, producir y cerrar la migración) probados de principio a fin.

**Backend:** No aplica

**Frontend** · [ ] pendiente
- Jest para unidades y componentes; Playwright para flujos críticos; reporte de cobertura que falla por debajo de 80 %.
- Pruebas: El propio reporte de cobertura.
- Avance: hechos el umbral de 80 % en Jest y Playwright con una prueba de humo ([plan](../planes/NFR-TST-002-frontend.md)). Faltan las pruebas de principio a fin de vender ([FR-COM-006](05-comercial.md#fr-com-006--pedidos-y-ventas-inmediatas)), cobrar ([FR-FIN-003](06-finanzas.md#fr-fin-003--anticipos-y-abonos)), producir ([FR-INV-001](04-inventario-produccion.md#fr-inv-001--producción-y-consumo-de-empaque)) y cerrar la migración ([FR-MIG-006](07-migracion.md#fr-mig-006--cerrar-la-migración)), que se escriben con cada uno.

## NFR-TST-003 · Integración solo con pruebas aprobadas

Orden: 6 · Depende de: NFR-TST-001, NFR-TST-002

**Criterio de aceptación:** Ningún cambio se integra si falla la compilación o una prueba, o si la cobertura baja de 80 %.

**Backend** · [x] hecho
- Verificación automática en cada cambio.
- Pruebas: Un cambio con una prueba fallida queda rechazado.

**Frontend** · [x] hecho
- Verificación automática en cada cambio.
- Pruebas: Un cambio con una prueba fallida queda rechazado.

## NFR-MNT-002 · Módulos con límites de dominio claros

Orden: 7 · Depende de: NFR-BE-001, NFR-FE-001

**Criterio de aceptación:** Módulos desacoplados; no se exigen microservicios. Partición, datos y despliegue se registran en ADR antes de implementarse.

**Backend** · [x] hecho
- Paquetes por módulo de dominio sin dependencias circulares.
- Pruebas: Prueba de arquitectura que rechaza dependencias no permitidas.
- Nota: desde el 2026-12-14 el backend es un proyecto Gradle multimódulo con la estructura del scaffold de Bancolombia; el módulo de negocio es un subpaquete de cada capa, su API pública son sus casos de uso, Gradle impide las dependencias prohibidas entre capas y `ModuleBoundaryRules` (ArchUnit) verifica los límites entre módulos ([ADR-004](../adr/ADR-004-estructura-scaffold-backend.md), [plan](../planes/REFACTOR-backend-scaffold.md)).

**Frontend** · [x] hecho
- Funcionalidades organizadas por módulo con carga diferida.
- Pruebas: Regla automática de dependencias entre módulos.

## NFR-DATA-001 · Importes en COP con decimales

Orden: 8 · Depende de: NFR-MNT-002

**Criterio de aceptación:** Sin errores de redondeo binario; la política de redondeo se documenta en OpenAPI.

**Backend** · [x] hecho
- Tipos decimales exactos para dinero y costos.
- Pruebas: Sumas, divisiones y redondeo.
- Nota: `co.hielosgm.model.shared.Money` (antes `co.hielosgm.shared`, movido por [ADR-004](../adr/ADR-004-estructura-scaffold-backend.md)) y el esquema `Money` de [OpenAPI](../openapi/hielos-gm.yaml) ([plan](../planes/NFR-DATA-001-backend.md)). La columna `NUMERIC` con escala fija queda pendiente para la primera migración con importes ([FR-COST-001](03-compras-costos.md#fr-cost-001--tarifas-por-sede)); PostgreSQL, R2DBC, Flyway y Testcontainers llegaron con [NFR-DATA-002](#nfr-data-002--consistencia-transaccional).

**Frontend** · [x] hecho
- Formato en pesos sin recalcular en punto flotante.
- Pruebas: Presentación y captura de importes.
- Nota: `Money` (centavos en `bigint`), `formatCop` y `parseCop` en `src/app/shared` ([plan](../planes/NFR-DATA-001-frontend.md)).

## NFR-DATA-005 · Fechas de negocio en `America/Bogota`

Orden: 9 · Depende de: NFR-MNT-002

**Criterio de aceptación:** Se conservan fecha efectiva y fecha de captura; los límites de día respetan la zona del negocio.

**Backend** · [x] hecho
- Reloj y zona horaria inyectables.
- Pruebas: Casos cercanos a medianoche.
- Nota: `co.hielosgm.model.shared.BusinessTime` y `EventTime`, con el `Clock` inyectable de `co.hielosgm.config.TimeConfiguration` (paquetes de [ADR-004](../adr/ADR-004-estructura-scaffold-backend.md)), y los esquemas `BusinessDate` e `Instant` de [OpenAPI](../openapi/hielos-gm.yaml) ([plan](../planes/NFR-DATA-005-backend.md)). Las columnas `timestamptz` y `date` quedan para la primera migración. Pendientes: la hora de `effectiveAt` cuando solo se captura el día se decide en [FR-MIG](07-migracion.md), y el día en que empieza la semana de los informes en [FR-REP](08-informes.md).

**Frontend** · [x] hecho
- Fechas mostradas y enviadas en la zona del negocio.
- Pruebas: Dispositivo configurado en otra zona.
- Nota: `business-date.helper.ts` en `src/app/shared/helpers` ([plan](../planes/NFR-DATA-005-frontend.md)).

## NFR-DATA-002 · Consistencia transaccional

Orden: 10 · Depende de: NFR-MNT-002

**Criterio de aceptación:** Caja, inventario, saldos, estado y auditoría se confirman juntos o no se registra nada.

**Backend** · [x] hecho
- Transacciones atómicas y control de concurrencia.
- Pruebas: Fallo intermedio sin cambios parciales.
- Nota: `@Transactional` en cada clase `*UseCase` y prohibido en `drivenadapter` y `entrypoint` (antes `adapter` y `controller`, ver [ADR-004](../adr/ADR-004-estructura-scaffold-backend.md)), sin `subscribe` ni `block` propios, con la regla `TransactionRules`; bloqueo optimista con `version` y `SELECT ... FOR UPDATE` con `CHECK` en los descuentos. Llegan PostgreSQL con R2DBC, Flyway, Testcontainers, `compose.yaml` y el perfil `local`. `TransactionalConsistencyTests` lo prueba con un módulo de ejemplo que solo existe en las pruebas ([plan](../planes/NFR-DATA-002-backend.md)). Cada requisito que escriba datos trae su propia prueba de fallo intermedio con sus tablas reales; un conflicto de concurrencia responde 409 con el código `CONCURRENT_MODIFICATION` ([NFR-UX-001](#nfr-ux-001--interfaz-en-español-y-conceptos-separados)).

**Frontend:** No aplica

## NFR-DATA-003 · Reintentos sin duplicados

Orden: 11 · Depende de: NFR-DATA-002

**Criterio de aceptación:** Una solicitud repetida con la misma clave de idempotencia produce un solo efecto y devuelve el resultado original.

**Backend** · [x] hecho
- Registro de claves de idempotencia.
- Pruebas: Dos envíos simultáneos de la misma venta.
- Nota: módulo `idempotency` (`co.hielosgm.model.idempotency`, `usecase.idempotency` y sus adaptadores, según [ADR-004](../adr/ADR-004-estructura-scaffold-backend.md)) con `ApplyIdempotencyUseCase` (antes `ApplyIdempotencyInPort`), que el caso de uso que crea efectos llama dentro de su transacción, y la tabla `idempotency.idempotency_record` (clave primaria por organización y clave, huella SHA-256 de la solicitud y resultado en `jsonb`). El encabezado `Idempotency-Key` es obligatorio y es un UUID (parámetro `IdempotencyKey` de [OpenAPI](../openapi/hielos-gm.yaml)); si falta o no es UUID, 400. La misma clave con otra solicitud lanza `IdempotencyKeyReusedException`, que la API responde con 409 y el código `IDEMPOTENCY_KEY_REUSED` ([NFR-UX-001](#nfr-ux-001--interfaz-en-español-y-conceptos-separados)). Las claves no vencen en el MVP. `IdempotencyTests` lo prueba con un módulo de ejemplo que solo existe en las pruebas ([plan](../planes/NFR-DATA-003-backend.md)). Cada requisito que cree efectos usa `ApplyIdempotencyUseCase` y su `Handler` exige el encabezado; la organización sale de la sesión cuando exista.

**Frontend** · [x] hecho
- Clave única por intento de guardado y bloqueo del doble toque.
- Pruebas: Doble toque y reintento por red.
- Nota: `IdempotencyKey` (UUID v4 con `crypto.getRandomValues`) y `SaveAttempt` en `src/app/shared/model`, que el caso de uso que guarda usa para obtener la clave: `null` mientras hay un guardado en curso, la misma clave al reintentar los mismos datos y una nueva si cambiaron o tras un éxito. El servicio HTTP pasa la clave con `withIdempotencyKey` y `idempotencyInterceptor` (`src/app/core/interceptors`) pone el encabezado. No hay reintento automático: tras una falla de red la pantalla muestra el error y el usuario decide guardar de nuevo ([plan](../planes/NFR-DATA-003-frontend.md)). Cada pantalla que guarde deshabilita su botón con `saving` y trae su prueba de principio a fin; el texto del error es de [NFR-UX-001](#nfr-ux-001--interfaz-en-español-y-conceptos-separados).

## NFR-SEC-001 · Almacenamiento seguro de contraseñas

Orden: 12 · Depende de: NFR-MNT-002

**Criterio de aceptación:** Contraseñas con hash adecuado; nunca en texto plano ni en logs.

**Backend** · [x] hecho
- Hash de contraseñas y filtrado de logs.
- Pruebas: Ninguna contraseña legible en datos ni logs.
- Nota: Argon2id con 19 MiB, 2 iteraciones y 1 hilo ([ADR-003](../adr/ADR-003-almacenamiento-contrasenas.md)), con el gateway `PasswordHasherService` (`co.hielosgm.model.access.gateways.service`, [ADR-007](../adr/ADR-007-modelo-por-tipo-de-pieza.md)) y su adaptador `Argon2PasswordHasherAdapter` en el subproyecto `:password-hasher` ([ADR-004](../adr/ADR-004-estructura-scaffold-backend.md)), que calcula en `boundedElastic`. La contraseña viaja como `RawPasswordValue`, que se imprime como `***`, y `logback-spring.xml` usa `SensitiveDataMaskingConverter` para ocultar el valor de todo campo cuyo nombre contiene "password" ([plan](../planes/NFR-SEC-001-backend.md)). La tabla `access.users` con `password_hash` llegó con [FR-ACC-009](01-acceso-sedes.md#fr-acc-009--administrador-inicial), junto con el hash SHA-256 de los tokens de enlace ([ADR-006](../adr/ADR-006-administrador-inicial-y-enlaces.md#3-enlaces-de-contraseña)); la prueba de que la base no guarda la contraseña llegó con [FR-ACC-002](01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo), que guarda la primera (`PasswordResetTests`).

**Frontend** · [x] hecho
- No guarda ni registra la contraseña.
- Pruebas: La contraseña no queda en el almacenamiento del navegador.
- Nota: la contraseña viaja como `RawPassword` (`features/access/shared/model`), que se imprime y se convierte a JSON como `***`. ESLint prohíbe la consola en `src/app` y el almacenamiento del navegador fuera de `core/storage/` ([ADR-001, sección 2](../adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture)). El ayudante `e2e/support/browser-storage.ts` lee todo el almacenamiento del navegador; hoy prueba que la aplicación lo deja vacío, y [FR-ACC-001](01-acceso-sedes.md#fr-acc-001--inicio-de-sesión) y [FR-ACC-002](01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo) lo reutilizan con sus formularios ([plan](../planes/NFR-SEC-001-frontend.md)).

## NFR-SEC-004 · Trazabilidad de acciones

Orden: 13 · Depende de: NFR-DATA-002

**Criterio de aceptación:** Acciones financieras, de inventario, roles y correcciones guardan actor, fecha y cambios; la auditoría no se edita ni borra desde la interfaz.

**Backend** · [x] hecho
- Registro de auditoría inmutable.
- Pruebas: Cada acción genera un evento; no existe edición ni borrado.
- Nota: módulo `audit` con la tabla `audit.audit_log` (migración `V2__create_audit_log.sql`). El caso de uso de cada acción llama a `RecordAuditUseCase` dentro de su transacción con solo los campos que cambiaron; `AuditEntry` rechaza campos sin cambio y campos sensibles (`password`, `token`, `secret`). El gateway `AuditLogRepository` solo tiene `append`, no hay endpoint y un trigger rechaza `UPDATE`, `DELETE` y `TRUNCATE` ([ADR-001, sección 4](../adr/ADR-001-arquitectura-base.md#4-datos-postgresql-con-r2dbc), [plan](../planes/NFR-SEC-004-backend.md)). El actor llega en el comando hasta que exista la sesión. Los eventos de cada acción sensible llegan con su requisito y con [FR-ACC-008](01-acceso-sedes.md#fr-acc-008--auditoría-de-cambios-sensibles).

**Frontend:** No aplica

## NFR-UX-001 · Interfaz en español y conceptos separados

Orden: 14 · Depende de: NFR-MNT-001

**Criterio de aceptación:** Interfaz, mensajes y comprobantes en español, distinguiendo ventas, cobros, caja, créditos y utilidad.

**Backend** · [x] hecho
- Errores con código estable que la interfaz traduce.
- Pruebas: Códigos de error.
- Nota: toda respuesta de error es Problem Details (`application/problem+json`) con `title` y `detail` en español y la extensión `code` del enum `ErrorCode` (`model.shared`): `INVALID_REQUEST`, `RESOURCE_NOT_FOUND`, `IDEMPOTENCY_KEY_REUSED`, `CONCURRENT_MODIFICATION` e `INTERNAL_ERROR`. Las reglas de negocio heredan de `BusinessRuleException`, y `ApiErrorHandler` (`entrypoint.api.shared`) las traduce sin mostrar mensajes internos. Un evento de auditoría inválido responde `INTERNAL_ERROR`, porque lo arma el código y no el usuario. El `detail` es el texto que muestra la interfaz; el backend es su único dueño (decisión del responsable, 2026-12-14). Cada capa puede tener su `shared` ([ADR-005](../adr/ADR-005-errores-api-y-shared-por-capa.md), [plan](../planes/NFR-UX-001-backend.md)). Los códigos de cada regla de negocio y los errores por campo llegan con sus requisitos funcionales.

**Frontend** · [x] hecho
- Textos en español sin identificadores técnicos.
- Pruebas: Mensajes y etiquetas de cada concepto.
- Nota: `apiErrorInterceptor` (`core/interceptors`) convierte toda respuesta de error en `ApiError` (`shared/model`), con el `code` del contrato (enum `ApiErrorCode`) y el `detail` en español del backend como mensaje; el código solo sirve para decidir qué hacer (decisión del responsable, 2026-12-14). Sin conexión responde `NETWORK_ERROR` con un texto propio y no da nada por guardado; un código desconocido es `UNKNOWN_ERROR` y también muestra el `detail`. Las pantallas toman los nombres de los conceptos del enum `BusinessConceptLabel`: Ventas, Cobros, Caja, **Cuentas por cobrar** (lo que deben los clientes), **Saldo a favor** (lo que el negocio le debe al cliente), Utilidad de ventas entregadas y Utilidad cobrada; "Créditos" no se usa sola (aprobado por el responsable, 2026-12-14). Una prueba rechaza identificadores en `UPPER_SNAKE_CASE` en las plantillas ([plan](../planes/NFR-UX-001-frontend.md)). Las etiquetas de estados y los textos de cada pantalla llegan con sus requisitos funcionales.

## NFR-UX-003 · Diseño para celular y con conexión

Orden: 15 · Depende de: NFR-FE-001

**Criterio de aceptación:** Venta, pago y consulta se completan en un celular; sin conexión se informa y no se da por guardado.

**Backend:** No aplica

**Frontend** · [x] hecho
- Diseño adaptable y estado de conexión.
- Pruebas: Flujos en pantalla de celular y pérdida de red.
- Nota: toda pantalla se muestra dentro de `MainLayout` (`layouts`). Cada opción del menú tiene ícono y nombre, y un botón de hamburguesa lo abre y lo cierra. Por debajo de 768 px el menú es una lista bajo el encabezado que empieza cerrada, aparece con una animación corta y se cierra al elegir. Desde 768 px es una barra lateral que empieza abierta y, contraída, queda angosta con solo los íconos, con una transición suave de ancho que se omite si el sistema pide menos movimiento. Botón y opciones miden al menos 48 px. `ConnectionStatusService` (`core/connection`) expone `online` como signal a partir de `navigator.onLine`, y mientras no hay conexión el layout muestra fija arriba la franja de `OfflineNoticeComponent` (`shared/components`). Una página puede usar `core/connection` para desactivar Guardar ([ADR-001, sección 2](../adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture)). Si la red falla igual, la solicitud llega como `NETWORK_ERROR` ([NFR-UX-001](#nfr-ux-001--interfaz-en-español-y-conceptos-separados)), el formulario conserva lo escrito y nada se da por guardado. No hay modo sin conexión: ni service worker ni datos guardados en el navegador para enviarlos después ([plan](../planes/NFR-UX-003-frontend.md)). Las pantallas de venta, pago y consulta traen su prueba de principio a fin en celular con sus requisitos funcionales.

## NFR-SEC-002 · Autorización verificada en servidor

Orden: 26 · Depende de: FR-ACC-007

**Criterio de aceptación:** El control se aplica aunque se invoque la API directamente.

**Backend** · [ ] pendiente
- Verificación en cada operación protegida.
- Pruebas: Llamadas directas sin permiso.

**Frontend:** No aplica

## NFR-UX-002 · Advertencias antes de confirmar

Orden: 73 · Depende de: FR-COST-004, FR-COM-006, FR-CAT-002, FR-INV-007

**Criterio de aceptación:** Margen, inventario, empaque, vencimiento y capacidad se advierten antes de confirmar (decisión del responsable, 2026-12-19).

**Backend** · [ ] pendiente
- Devuelve advertencias y bloqueos diferenciados.
- Pruebas: Cada advertencia.

**Frontend** · [ ] pendiente
- Presentación uniforme.
- Pruebas: Advertencia frente a bloqueo.

## NFR-COMP-003 · Contenido independiente del formato

Orden: 81 · Depende de: FR-DOC-001

**Criterio de aceptación:** Agregar impresión térmica (versión 2.0) no cambia datos ni operación.

**Backend** · [ ] pendiente
- Modelo de contenido separado de la salida.
- Pruebas: Mismo contenido en PDF e imagen.

**Frontend:** No aplica

## NFR-DATA-004 · Caja y utilidad separadas

Orden: 96 · Depende de: FR-REP-004, FR-FIN-014

**Criterio de aceptación:** La utilidad puede ser negativa; la caja no, salvo en migración abierta.

**Backend** · [ ] pendiente
- Cálculos independientes.
- Pruebas: Utilidad negativa.

**Frontend** · [ ] pendiente
- Visualización separada.
- Pruebas: Valor negativo.

## NFR-OPS-002 · Copias y restauración

Orden: 97 · Depende de: NFR-DATA-002

**Criterio de aceptación:** Pérdida máxima de 1 hora, recuperación el mismo día, copia diaria y registro de cambios aparte, correo ante fallo y prueba trimestral.

**Backend** · [ ] pendiente
- Copias, alertas y procedimiento de restauración.
- Pruebas: Restauración ensayada.

**Frontend:** No aplica

## NFR-OPS-004 · Conservación del historial

Orden: 98 · Depende de: NFR-OPS-002

**Criterio de aceptación:** Sin depuración automática de operaciones ni movimientos (las cotizaciones vencidas sí se eliminan).

**Backend** · [ ] pendiente
- Sin tareas de purga del historial.
- Pruebas: Datos antiguos disponibles.

**Frontend:** No aplica

## NFR-OPS-005 · Disponibilidad

Orden: 99 · Depende de: NFR-OPS-002

**Criterio de aceptación:** 24 horas todos los días, máximo 4 horas de interrupción al mes incluido el mantenimiento.

**Backend** · [ ] pendiente
- Monitoreo y despliegue según ADR.
- Pruebas: Verificación del monitoreo.

**Frontend** · [ ] pendiente
- Mensaje claro si el servicio no responde.
- Pruebas: Servicio caído.

## NFR-OPS-003 · Concurrencia

Orden: 100 · Depende de: NFR-DATA-003, FR-COM-009, FR-FIN-003

**Criterio de aceptación:** De 10 a 30 usuarios por organización y capacidad de crecer; 30 a la vez sin duplicar, perder ni sobrevender.

**Backend** · [ ] pendiente
- Control de concurrencia.
- Pruebas: Prueba de carga con 30 usuarios.

**Frontend:** No aplica

## NFR-PERF-001 · Tiempos de respuesta

Orden: 101 · Depende de: FR-COM-009, FR-REP-003

**Criterio de aceptación:** Con señal normal, guardar una venta hasta 3 s y tablero anual hasta 5 s.

**Backend** · [ ] pendiente
- Consultas optimizadas.
- Pruebas: Medición con un año de datos.

**Frontend** · [ ] pendiente
- Carga eficiente en celular.
- Pruebas: Medición de ambos flujos.
