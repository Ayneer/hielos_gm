# Plan ejecutado — NFR-DATA-002 · Consistencia transaccional

**Requisito:** [NFR-DATA-002](../requisitos/00-no-funcionales.md#nfr-data-002--consistencia-transaccional)  
**Parte:** backend  
**Fecha:** 2026-12-09  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Caja, inventario, saldos, estado y auditoría se confirman juntos o no se registra nada.

Parte backend: transacciones atómicas y control de concurrencia. Pruebas: fallo intermedio sin cambios parciales.

## Alcance aprobado

1. La infraestructura de datos de [ADR-001, secciones 4 y 5](../adr/ADR-001-arquitectura-base.md#4-datos-postgresql-con-r2dbc) llega con este requisito y no con `FR-ACC-009`: Spring Data R2DBC con `r2dbc-postgresql`, Flyway con el controlador JDBC de PostgreSQL solo para las migraciones, Testcontainers en las pruebas, `compose.yaml` en la raíz y el perfil `local`. La prueba del criterio solo es válida contra PostgreSQL real, y `NFR-DATA-002` (orden 10) va antes que `FR-ACC-009` (orden 16).
2. La transacción se define en el caso de uso: una regla de ArchUnit exige `@Transactional` en toda clase `*UseCase` de `co.hielosgm` y lo prohíbe en `adapter` y `controller`. Una llamada al `port.in` de otro módulo se une a la misma transacción.
3. La misma regla prohíbe en `src/main` las llamadas a `subscribe` de `Mono` y `Flux` y a `block`, `blockOptional`, `blockFirst`, `blockLast`, `toFuture`, `toStream` y `toIterable`: lo que se suscribe aparte queda fuera de la transacción. Quien se suscribe es WebFlux.
4. Las pruebas usan un módulo de ejemplo en `src/test/java/transactionfixture/` (caja, inventario, saldo, estado y auditoría, repartidos en dos módulos) con migraciones Flyway que solo existen en las pruebas. Ninguna tabla real se define antes de su requisito.
5. Un conflicto de concurrencia llega como `OptimisticLockingFailureException`; traducirlo a un código de error estable es de `NFR-UX-001`.
6. Convención: cada requisito que escriba datos trae su propia prueba de éxito y de fallo intermedio con sus tablas reales. Se documenta en el README del backend y en la guía senior; la revisión del plan de cada requisito la verifica.

Fuera de alcance: claves de idempotencia (`NFR-DATA-003`), tablas de auditoría reales (`NFR-SEC-004`), códigos de error (`NFR-UX-001`), la excepción de saldos negativos durante la migración `OPEN` (`FR-MIG`) y la prueba de carga con 30 usuarios (`NFR-OPS-003`).

## Decisiones aprobadas

| Tema | Decisión | Motivo |
|---|---|---|
| Frontera de la transacción | `@Transactional` en la clase `*UseCase`; prohibido en `adapter` y `controller`. | ADR-001, sección 2: el caso de uso define la transacción. |
| Propagación entre módulos | Por el contexto de Reactor; el `port.in` de otro módulo se une a la transacción abierta. | ADR-001, sección 1: una sola transacción local, sin eventos asíncronos. |
| Suscripciones propias | Prohibidas en `src/main`; una excepción futura (tareas programadas) se decide en su plan. | Una suscripción aparte pierde la transacción. |
| Ediciones simultáneas | Bloqueo optimista con columna `version` (`@Version`). | ADR-001, sección 4. |
| Descuento de saldos | `SELECT ... FOR UPDATE` y restricción `CHECK` como última defensa. | ADR-001, sección 4. |
| Base en pruebas | PostgreSQL real con Testcontainers y `@ServiceConnection`, compartido por todos los `@SpringBootTest`. | ADR-001, sección 4; sin base en memoria. |
| Configuración | `application.yml` lee `DB_URL`, `DB_USER` y `DB_PASSWORD`; `application-local.yml` les da valores por defecto que coinciden con `compose.yaml`. | ADR-001, sección 5. |

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama `feat/NFR-DATA-002-transactions`.
3. [x] Agregar dependencias (R2DBC, Flyway, JDBC de PostgreSQL, Testcontainers) y `PostgresTestConfiguration`; los `@SpringBootTest` existentes siguen pasando.
4. [x] Escribir primero `TransactionRulesTests` (fixtures válidos e inválidos) y `TransactionalConsistencyTests` (módulo de ejemplo), y comprobar que fallan.
5. [x] Implementar `TransactionRules`, la configuración y el módulo de ejemplo hasta que pasen.
6. [x] Agregar `compose.yaml`, `application-local.yml` y la configuración de `application.yml`.
7. [x] Actualizar la ficha, ADR-001, notas de `NFR-DATA-001` y `NFR-DATA-005`, README del backend y de la raíz, glosario y guía senior.
8. [x] Ejecutar `./gradlew clean build` completo, marcar la ficha y completar este plan con resultados y commits sugeridos.

## Pruebas previstas (NFR-DATA-002)

- Éxito: caja, inventario, saldo, estado y auditoría quedan guardados juntos.
- Fallo después de escribir caja e inventario: no queda nada.
- Fallo en la auditoría, último paso: no queda nada.
- Cancelación a mitad del flujo: no queda nada.
- Fallo dentro del `port.in` de otro módulo: se deshace también lo del primero.
- Actualización con `version` vieja: se rechaza y se deshace toda la transacción.
- Dos retiros simultáneos sobre el mismo saldo con `FOR UPDATE` y `CHECK`: uno se rechaza y el saldo nunca queda negativo.
- Regla de ArchUnit con casos válidos e inválidos.
- Existen `ReactiveTransactionManager` y `TransactionalOperator` de R2DBC.

## Pasos ejecutados

1. Se creó la rama `feat/NFR-DATA-002-transactions` desde `feat/NFR-DATA-005-business-time` (`d539f4b`), porque `NFR-DATA-005` aún no está en `main`. Los cambios sin confirmar del responsable en `docs/` viajaron con la rama sin tocarse.
2. Se agregaron las dependencias sin versión y se comprobó con `gradlew dependencies` que el BOM de Spring Boot 4.2.0 las resuelve: `spring-boot-starter-data-r2dbc`, `r2dbc-postgresql` 1.1.3.RELEASE, `spring-boot-starter-flyway` con Flyway 12.11.0, `flyway-database-postgresql`, `postgresql` 42.7.14 (solo en ejecución), y en pruebas `spring-boot-testcontainers`, `testcontainers-junit-jupiter`, `testcontainers-postgresql` y `testcontainers-r2dbc` 2.0.5. Los nombres de Testcontainers 2.x se confirmaron en su documentación.
3. Se escribieron primero las pruebas: `PostgresTestConfiguration`, `TransactionRulesTests` con sus ejemplos en `transactionrulesfixture/`, `TransactionalConsistencyTests` con los módulos de ejemplo `sales` y `finance` en `transactionfixture/` y su migración de prueba, y `ApplicationMainTests` con las variables de la base. Sin `TransactionRules`, la compilación falló. Con una versión vacía de la regla y los casos de uso de ejemplo sin `@Transactional`, fallaron 22 de 35 pruebas por lo esperado: escrituras parciales, reglas que no detectan nada y la aplicación sin URL de R2DBC.
4. Se implementaron `TransactionRules`, `application.yml`, `application-local.yml` y `compose.yaml`, y se devolvió `@Transactional` a los casos de uso de ejemplo. Spring Boot resuelve `spring.r2dbc.url` antes de aplicar `@ServiceConnection`, así que las pruebas fallaban con `Could not resolve placeholder 'DB_URL'`. Se resolvió con `src/test/resources/config/application.yml`, que da a las variables una dirección inalcanzable solo para cargar la configuración. Una `NullPointerException` de la regla con clases fuera de una capa (`Set.of(...).contains(null)`) se corrigió.
5. Además de lo planeado, se agregó `DatabaseConfigurationTests`: comprueba que R2DBC y Flyway leen las mismas variables, que el perfil `local` coincide con `compose.yaml` y que las variables tienen prioridad.
6. `TransactionalConsistencyTests` se ejecutó 5 veces seguidas con `--rerun`: 9 de 9 en cada una, sin fallos intermitentes.
7. Se actualizaron los documentos. La nota de `NFR-DATA-005` en la ficha no mencionaba `FR-ACC-009` y quedó igual; la de `NFR-DATA-001` sí, y se corrigió. Los planes ya ejecutados de `NFR-DATA-001` y `NFR-DATA-005` no se cambian, porque registran lo que se sabía entonces.
8. `.\gradlew.bat clean build` final, con `TEMP` y `TMP` en `C:\tmp`.
9. **Corrección después del primer pull request (2026-12-09).** En GitHub Actions (`ubuntu-latest`) falló `TransactionalConsistencyTests` con `Failed to obtain R2DBC Connection`. La causa era un `BlockingOperationError` de BlockHound. Al abrir una conexión, `r2dbc-postgresql` inicia sesión con SCRAM-SHA-256 en un hilo de Netty, y `com.ongres.scram.common.ScramFunctions.nonce` pide números a `SecureRandom`. En Linux, `NativePRNG` lee `/dev/urandom` con `FileInputStream.readBytes`; en Windows no se lee ningún archivo, por eso pasaba en el equipo.
   - Se escribió primero `BlockHoundAllowancesTests` (3 pruebas; 2 fallaron sin la corrección) y después `ScramBlockHoundIntegration`, registrada en `src/test/resources/META-INF/services/`. Solo permite bloquear dentro de `ScramFunctions.nonce` (`scram-common` 3.2). No se permitió `SecureRandom` ni `FileInputStream` en general, ni se desactivó BlockHound.
   - Para reproducir el fallo, se corrieron las pruebas en un contenedor Linux `eclipse-temurin:25` con el Docker del equipo. Sin la corrección, las 2 pruebas nuevas fallan; con ella, pasan.
   - Pero `TransactionalConsistencyTests` pasó en Linux incluso sin la corrección, en la clase sola y en la suite completa: **el fallo de GitHub no se pudo reproducir en el equipo**. Depende del momento: Java guarda en un búfer los bytes leídos de `/dev/urandom`, y si el inicio de sesión de Flyway (JDBC, en el hilo de la prueba) ya lo llenó, el de R2DBC no lee el archivo. La traza de GitHub confirma la causa, y las pruebas nuevas cubren el caso sin depender del momento.

## Decisiones tomadas durante la ejecución

Ninguna cambia una regla del negocio. Quedan para la revisión del responsable:

| Tema | Decisión | Motivo |
|---|---|---|
| Formato de `DB_URL` | La dirección sin esquema (`//localhost:5432/hielos_gm`); `application.yml` arma `r2dbc:postgresql:${DB_URL}` y `jdbc:postgresql:${DB_URL}`. | ADR-001 pide una sola `DB_URL`, pero R2DBC y JDBC usan esquemas distintos. Así las dos conexiones no pueden apuntar a bases distintas. Se registró en ADR-001, sección 5. |
| Valores por defecto | Ninguno en `application.yml`; solo en `application-local.yml`. | Un despliegue sin variables falla al arrancar en lugar de conectarse a otra base. |
| Variables en las pruebas | `src/test/resources/config/application.yml` les da una dirección inalcanzable (`//localhost:1/...`). | Solo para que la configuración cargue; si una prueba no usara `@ServiceConnection`, fallaría en lugar de pasar. |
| Versión de PostgreSQL | `postgres:18-alpine` en `compose.yaml` y en las pruebas. Primero se usó la 19 (salió el 2026-11-19), pero Flyway 12.11.0 advertía que solo está verificado hasta la 18; el responsable eligió la 18 el 2026-12-09. | Flyway verificado con esa versión, más tiempo para que los proveedores administrados ofrezcan la 19 y soporte de la 18 hasta noviembre de 2030. Pasar a la 19 después es cambiar la imagen y probar. |
| Contenedor compartido | Un `PostgreSQLContainer` estático, iniciado una vez, registrado con `@Bean(destroyMethod = "")` y `@ServiceConnection`. | Un contexto que se cierra (por ejemplo, el de `ApplicationMainTests`) no detiene el contenedor que usan los demás. Testcontainers lo elimina al terminar. |
| Tablas de ejemplo | Migración `db/transactionfixture`, aplicada solo por `TransactionalConsistencyTests` en los esquemas `sales_fixture` y `finance_fixture`, con su propia tabla de historial de Flyway. | No se mezclan con las migraciones reales ni con el historial de los otros contextos que comparten el contenedor. |
| Fallos a propósito | `FaultPlan`, un componente de prueba que los adaptadores `*CheckpointAdapter` consultan en pasos con nombre: fallar, quedarse esperando para cancelar o pausar. | Los fallos se inyectan por un puerto de salida, como cualquier infraestructura, sin código de prueba en el caso de uso. |

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `backend/build.gradle.kts` | Dependencias de R2DBC, Flyway, JDBC de PostgreSQL y Testcontainers, sin versión (las fija Spring Boot) |
| `backend/src/main/resources/application.yml` | Conexión de R2DBC y Flyway con `DB_URL`, `DB_USER` y `DB_PASSWORD` |
| `backend/src/main/resources/application-local.yml` | Nuevo: perfil `local` con los valores de `compose.yaml` |
| `compose.yaml` | Nuevo: PostgreSQL 18 local con volumen |
| `backend/src/test/java/co/hielosgm/PostgresTestConfiguration.java` | Nuevo: contenedor compartido con `@ServiceConnection` |
| `backend/src/test/resources/config/application.yml` | Nuevo: variables inalcanzables solo para las pruebas |
| `backend/src/test/java/co/hielosgm/BackendStartupTests.java`, `TimeConfigurationTests.java` | `@Import(PostgresTestConfiguration.class)` |
| `backend/src/test/java/co/hielosgm/ApplicationMainTests.java` | `main` recibe la dirección del contenedor en `DB_URL`, `DB_USER` y `DB_PASSWORD`, y se comprueban las URL resultantes |
| `backend/src/test/java/co/hielosgm/DatabaseConfigurationTests.java` | Nuevo |
| `backend/src/test/java/co/hielosgm/conventions/TransactionRules.java`, `TransactionRulesTests.java` | Nuevos |
| `backend/src/test/java/transactionrulesfixture/` | Nuevo: 1 ejemplo válido (6 clases) y 15 inválidos |
| `backend/src/test/java/co/hielosgm/TransactionalConsistencyTests.java` | Nuevo |
| `backend/src/test/java/transactionfixture/` | Nuevo: módulos de ejemplo `sales` y `finance` (38 clases) |
| `backend/src/test/resources/db/transactionfixture/V1__create_transaction_fixture_tables.sql` | Nuevo: tablas de ejemplo con `version` y `CHECK` |
| `docs/requisitos/00-no-funcionales.md` | `NFR-DATA-002` backend `[x] hecho` con su nota; nota de `NFR-DATA-001` corregida |
| `docs/adr/ADR-001-arquitectura-base.md` | Línea en **Cambios** y precisiones en las secciones 2, 4 y 5; **Seguimiento** actualizado |
| `backend/README.md` | Docker en requisitos, comandos con el perfil `local`, versiones, secciones "Base de datos: PostgreSQL" y "Transacciones", pruebas con base de datos; excepción de BlockHound y cómo reproducir Linux con Docker |
| `README.md` | `compose.yaml` en la estructura, comandos con el perfil `local` y Docker para las pruebas |
| `docs/GLOSARIO-TECNICO.md` | Nuevos: atomicidad, autocommit, cancelación, commit, contexto de Reactor, `DatabaseClient`, `OptimisticLockingFailureException`, publicador frío y caliente, `R2dbcEntityTemplate`, `ReactiveTransactionManager`, rollback, `@ServiceConnection`, suscripción, `@Transactional`, `TransactionalOperator`; actualizados: bloqueo de fila, bloqueo optimista, fixture, perfil de Spring, restricción `CHECK`, Testcontainers, transacción. En la corrección: nuevos `/dev/urandom`, nonce, SCRAM-SHA-256, `SecureRandom` y `ServiceLoader`; actualizado BlockHound |
| `docs/GUIA-SENIOR.md` | Temas 3.1, 3.2, 3.3, 3.5, 5.5, 6.1 y 6.2 pasan a implementados; 5.1 menciona `TransactionRulesTests`; 2.2 explica la excepción de BlockHound |
| `backend/src/test/java/co/hielosgm/ScramBlockHoundIntegration.java`, `src/test/resources/META-INF/services/reactor.blockhound.integration.BlockHoundIntegration` | Nuevos (corrección): única excepción de BlockHound, para `ScramFunctions.nonce` |
| `backend/src/test/java/co/hielosgm/BlockHoundAllowancesTests.java` | Nuevo (corrección): la excepción está registrada, se permite dentro del nonce y se rechaza fuera de él |
| `docs/planes/NFR-DATA-002-backend.md` | Este plan |

## Criterio de aceptación y pruebas

| Criterio | Prueba |
|---|---|
| Caja, inventario, saldo, estado y auditoría se guardan juntos | `TransactionalConsistencyTests`: "a sale saves cash, inventory, balance, state and audit together" |
| Fallo intermedio sin cambios parciales | "a failure after writing cash and inventory leaves nothing saved"; "a failure in the audit, the last step, leaves nothing saved" |
| Cancelación a mitad del flujo | "a flow cancelled halfway leaves nothing saved and its transaction is rolled back" (comprueba que había una transacción abierta con las escrituras y que se cerró) |
| Una transacción entre módulos | "a failure inside the input port of another module undoes the first module" |
| Bloqueo optimista | "an update with an old version is rejected and the whole transaction is undone" |
| Bloqueo de fila y saldo nunca negativo | "of two simultaneous withdrawals on one balance, one is rejected and none goes negative"; "the CHECK constraint rejects a negative balance even without the application check" |
| Transacciones reactivas de R2DBC | "the application has the R2DBC transaction manager and a transactional operator" |
| `@Transactional` en el caso de uso, nunca en `adapter` ni `controller`, sin suscripciones propias | `TransactionRulesTests`: ejemplo válido, 15 ejemplos inválidos (uno por regla y por cada método prohibido, también en lambda y referencia a método), el código real y los módulos de ejemplo |
| Configuración de la base | `DatabaseConfigurationTests` (3) y `ApplicationMainTests` |

## Resultados

En el equipo del desarrollador (Windows, Docker Desktop, `TEMP` y `TMP` en `C:\tmp`), desde `backend/`:

- Rojo: 35 pruebas, 22 fallos (código de salida 1).
- `.\gradlew.bat test --rerun --tests co.hielosgm.TransactionalConsistencyTests`, 5 veces: 9 de 9 en cada una.
- `.\gradlew.bat clean build` con PostgreSQL 19: BUILD SUCCESSFUL, código de salida 0; Checkstyle sin violaciones; 227 pruebas, 227 aprobadas, 0 fallos, 0 omitidas (197 anteriores y 30 nuevas: 18 de `TransactionRulesTests`, 9 de `TransactionalConsistencyTests` y 3 de `DatabaseConfigurationTests`); `Coverage: lines 100.0 %, branches 100.0 %` (84 líneas y 26 ramas). Este requisito no agrega código Java de producción: lo nuevo de `src/main` es configuración.
- BlockHound no detectó llamadas bloqueantes en Windows. En Linux (GitHub Actions) sí: ver el paso 9 y la corrección.
- Cambio a PostgreSQL 18 (2026-12-09, decisión del responsable): `.\gradlew.bat clean build` final, BUILD SUCCESSFUL, código de salida 0; 227 pruebas, 227 aprobadas; `Coverage: lines 100.0 %, branches 100.0 %`. Los registros de las pruebas muestran `PostgreSQL 18.7` y ningún aviso de Flyway sobre la versión.
- Corrección de BlockHound (2026-12-09): `BlockHoundAllowancesTests` en rojo, 3 pruebas y 2 fallos; después, 7 de 7 junto con `BlockingCallDetectionTests`. `.\gradlew.bat clean build`: BUILD SUCCESSFUL, código de salida 0; 230 pruebas, 230 aprobadas; `Coverage: lines 100.0 %, branches 100.0 %`. En el contenedor Linux, `TransactionalConsistencyTests` y `BlockHoundAllowancesTests`: 12 de 12 con la corrección y 10 de 12 sin ella (las 2 que fallan son las nuevas).

## Riesgos y pendientes

- **Versión de PostgreSQL:** se usa la 18. Con la 19, Flyway 12.11.0 avisaba `Using PostgreSQL 19.0 which is newer than the version Flyway has been verified with`; con la 18 ese aviso ya no aparece. Antes de pasar a la 19, hay que comprobar que la versión de Flyway que trae Spring Boot la verifique. La versión de producción se fija con el proveedor en el ADR de despliegue.
- **Verificación automática:** el primer pull request falló en GitHub por BlockHound (paso 9). La corrección se probó en Windows y en un contenedor Linux, pero **el fallo original no se pudo reproducir en el equipo**, porque depende del momento. Hay que confirmar con la siguiente ejecución en GitHub. Si `r2dbc-postgresql` cambia de biblioteca SCRAM o de método, la excepción deja de aplicar y el fallo vuelve con el nombre de la llamada nueva. La primera ejecución descarga la imagen de PostgreSQL, y un límite de descargas de Docker Hub podría hacerla fallar.
- **Docker obligatorio:** sin Docker en ejecución, `test`, `check` y `build` fallan en las pruebas de Spring. Está en los requisitos del README del backend.
- **El arranque local con el perfil `local` no se probó a mano** con `docker compose up -d` y `bootRun`. Lo cubren `DatabaseConfigurationTests` (valores) y `ApplicationMainTests` (arranque con variables).
- La prueba de concurrencia demuestra el bloqueo de fila con dos retiros; la carga con 30 usuarios es de `NFR-OPS-003`.
- Fuera de alcance, como se aprobó: idempotencia (`NFR-DATA-003`), auditoría real (`NFR-SEC-004`), códigos de error (`NFR-UX-001`) y la excepción de saldos negativos durante la migración `OPEN` (`FR-MIG`).

## Commits sugeridos

Cuatro commits, en este orden; cada uno debería dejar el build en verde, aunque solo se comprobó el conjunto completo. `docs/requisitos/00-no-funcionales.md` mezcla cambios de este requisito con cambios del responsable: se agrega con `git add -p` y solo se aceptan los dos bloques de `NFR-DATA-001` (nota) y `NFR-DATA-002` (estado y nota). Los demás cambios del responsable en `docs/SPEC.md` y `docs/requisitos/` no entran.

```
git add backend/build.gradle.kts backend/src/main/resources/application.yml backend/src/main/resources/application-local.yml compose.yaml backend/src/test/java/co/hielosgm/PostgresTestConfiguration.java backend/src/test/resources/config/application.yml backend/src/test/java/co/hielosgm/ApplicationMainTests.java backend/src/test/java/co/hielosgm/BackendStartupTests.java backend/src/test/java/co/hielosgm/TimeConfigurationTests.java backend/src/test/java/co/hielosgm/DatabaseConfigurationTests.java
git commit -m "build(NFR-DATA-002): add PostgreSQL with R2DBC, Flyway and Testcontainers"
```

```
git add backend/src/test/java/transactionfixture backend/src/test/resources/db/transactionfixture backend/src/test/java/co/hielosgm/TransactionalConsistencyTests.java
git commit -m "test(NFR-DATA-002): prove atomic writes and locking against PostgreSQL"
```

```
git add backend/src/test/java/co/hielosgm/conventions/TransactionRules.java backend/src/test/java/co/hielosgm/conventions/TransactionRulesTests.java backend/src/test/java/transactionrulesfixture
git commit -m "test(NFR-DATA-002): enforce transactional use cases and no own subscriptions"
```

```
git add -p docs/requisitos/00-no-funcionales.md
git add docs/adr/ADR-001-arquitectura-base.md backend/README.md README.md docs/GLOSARIO-TECNICO.md docs/GUIA-SENIOR.md docs/planes/NFR-DATA-002-backend.md
git commit -m "docs(NFR-DATA-002): document transactions, local database and test setup"
```

El segundo commit va antes del tercero porque `TransactionRulesTests` también revisa los módulos de `transactionfixture`.
