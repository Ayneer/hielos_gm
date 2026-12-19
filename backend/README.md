# Backend — Hielos G&M

Aplicación reactiva Spring Boot (WebFlux) del sistema de Hielos G&M. La arquitectura está en [ADR-001](../docs/adr/ADR-001-arquitectura-base.md) y la estructura del backend, según el scaffold de Bancolombia, en [ADR-004](../docs/adr/ADR-004-estructura-scaffold-backend.md); las convenciones del repositorio en [PROJECT_RULES](../docs/PROJECT_RULES.md). El índice general del repositorio está en el [README de la raíz](../README.md).

## Requisitos

- **JDK 25** instalado. Gradle usa la *toolchain* de Java 25 declarada en `build.gradle.kts`.
- **Docker** (Docker Desktop en Windows y macOS) en ejecución: las pruebas levantan PostgreSQL con Testcontainers, y en local la base se levanta con Docker Compose ([ADR-001, sección 5](../docs/adr/ADR-001-arquitectura-base.md#5-base-de-datos-en-desarrollo-local)). Sin Docker, `test`, `check` y `build` fallan al iniciar el contenedor.
- **No hace falta instalar Gradle.** El wrapper versionado (`gradlew`, `gradlew.bat`) descarga Gradle 9.9.3 y verifica su suma SHA-256. La primera ejecución necesita conexión a internet.
- **En Windows**, la carpeta temporal (`TEMP` y `TMP`) no puede tener espacios ni un nombre corto con `~`. Si los tiene, lee primero el [problema conocido en Windows](#problema-conocido-en-windows).

## Antes de cualquier comando: entrar a `backend/`

**Todos los comandos de este README se ejecutan dentro de la carpeta `backend/`**, porque ahí están `gradlew` y `gradlew.bat`. Si se ejecutan desde la raíz del repositorio, PowerShell responde `El término '.\gradlew.bat' no se reconoce como nombre de un cmdlet` y bash responde `No such file or directory`.

Desde la raíz del repositorio (`hielos-gm/`):

```powershell
cd backend
```

O con la ruta completa, desde cualquier carpeta (ajusta la ruta a tu equipo):

```powershell
cd F:\Estudio\hielos-gm\backend
```

Para comprobar que estás en el lugar correcto, `gradlew.bat` debe aparecer al listar la carpeta (`dir` en Windows, `ls` en Linux y macOS).

En Linux y macOS se usa `./gradlew`; en Windows (PowerShell o `cmd`), `.\gradlew.bat`.

## Estructura

El backend es un proyecto Gradle multimódulo con las carpetas del [scaffold de Clean Architecture de Bancolombia](https://bancolombia.github.io/scaffold-clean-architecture/docs/intro) ([ADR-004](../docs/adr/ADR-004-estructura-scaffold-backend.md)). Los comandos de este README se ejecutan desde `backend/` y alcanzan a todos los subproyectos.

| Carpeta | Subproyecto | Paquetes | Contiene |
|---|---|---|---|
| `domain/model` | `:model` | `co.hielosgm.model.<module>.{entity,value,enums,exception}`, `.value.utils`, `.gateways.{repository,service}`, y lo mismo en `co.hielosgm.model.shared` ([ADR-007](../docs/adr/ADR-007-modelo-por-tipo-de-pieza.md)) | Entidades y objetos de valor (`record`), ayudantes `*Utils` de los valores, enums, excepciones y gateways (interfaces) |
| `domain/usecase` | `:usecase` | `co.hielosgm.usecase.<module>.<useCase>`, `co.hielosgm.usecase.shared` | Casos de uso con `execute`, uno por carpeta (`usecase.access.signin`), con sus `Command`, `Query` y `Result` |
| `infrastructure/driven-adapters/r2dbc-postgresql` | `:r2dbc-postgresql` | `co.hielosgm.drivenadapter.r2dbc.<module>` | Gateways de repositorio con R2DBC y sus filas `*Row` |
| `infrastructure/driven-adapters/request-fingerprint` | `:request-fingerprint` | `co.hielosgm.drivenadapter.fingerprint.<module>` | Huella de las solicitudes (`NFR-DATA-003`) |
| `infrastructure/driven-adapters/password-hasher` | `:password-hasher` | `co.hielosgm.drivenadapter.argon2.<module>` | Hash Argon2id de las contraseñas (`NFR-SEC-001`) |
| `infrastructure/driven-adapters/password-token` | `:password-token` | `co.hielosgm.drivenadapter.securerandom.<module>` | Tokens de los enlaces de contraseña con su hash SHA-256: los genera (`FR-ACC-009`) y lee los que vuelven en un enlace (`FR-ACC-002`); también los tokens de sesión (`SecureRandomSessionTokenAdapter`, `FR-ACC-001`) |
| `infrastructure/driven-adapters/mail-log` | `:mail-log` | `co.hielosgm.drivenadapter.log.<module>` | Correo escrito en el log, sin enviarlo, para `dev` y `qa` (`FR-ACC-009`) |
| `infrastructure/entry-points/reactive-web` | `:reactive-web` | `co.hielosgm.entrypoint.api.<module>`, `co.hielosgm.entrypoint.api.shared` | `<Module>RouterRest`, `<Module>Handler` y, si el módulo filtra las solicitudes, un `*WebFilter` (`SessionWebFilter`, `FR-ACC-003`) en la raíz de cada módulo, con sus DTO en `request` (`*Request`) y `response` (`*Response`), desde el primer requisito funcional; `ApiErrorHandler`, que traduce los errores (`NFR-UX-001`) |
| `applications/app-service` | `:app-service` | `co.hielosgm`, `co.hielosgm.config` | `MainApplication`, `UseCasesConfig`, `TimeConfiguration`, `MailConfiguration`, `InitialAdministratorRunner`, `application*.yml`, migraciones y las pruebas de integración y de convenciones |

Cada capa puede tener su paquete `shared` (`model.shared`, `usecase.shared`, `drivenadapter.<technology>.shared`, `entrypoint.<technology>.shared`) para reutilizar piezas dentro de ella, sin usar ningún módulo de negocio ([ADR-005](../docs/adr/ADR-005-errores-api-y-shared-por-capa.md#4-un-shared-por-capa)).

`domain` no depende de `infrastructure`: Gradle no compila una dependencia que [ADR-004](../docs/adr/ADR-004-estructura-scaffold-backend.md#1-proyecto-gradle-multimódulo) no permite. Los casos de uso no llevan `@Component`; `UseCasesConfig` los registra como beans.

## Comandos

### Resumen

Desde `backend/`:

| Acción | Linux y macOS | Windows |
|---|---|---|
| Levantar PostgreSQL local (desde la raíz del repositorio) | `docker compose up -d` | `docker compose up -d` |
| Ejecutar en local (perfil `dev`) | `./gradlew bootRun --args='--spring.profiles.active=dev'` | `.\gradlew.bat bootRun --args='--spring.profiles.active=dev'` |
| Probar | `./gradlew test` | `.\gradlew.bat test` |
| Probar otra vez aunque nada haya cambiado | `./gradlew test --rerun` | `.\gradlew.bat test --rerun` |
| Probar con cobertura y umbral de 80 % | `./gradlew check` | `.\gradlew.bat check` |
| Revisar solo el estilo | `./gradlew checkstyleMain checkstyleTest` | `.\gradlew.bat checkstyleMain checkstyleTest` |
| Construir con todas las verificaciones | `./gradlew build` | `.\gradlew.bat build` |
| Construir sin pruebas | `./gradlew assemble` | `.\gradlew.bat assemble` |
| Borrar lo generado | `./gradlew clean` | `.\gradlew.bat clean` |

### Ejecutar

Primero hay que levantar PostgreSQL (ver [Base de datos](#base-de-datos-postgresql)). Después, desde `backend/`, con el perfil `dev`:

```bash
./gradlew bootRun --args='--spring.profiles.active=dev'
```

```powershell
.\gradlew.bat bootRun --args='--spring.profiles.active=dev'
```

La aplicación queda en http://localhost:8080 (puerto por defecto de Spring Boot; `application.yml` no lo cambia). Se detiene con `Ctrl+C`.

Sin el perfil `dev`, la aplicación exige las variables `DB_URL`, `DB_USER` y `DB_PASSWORD` y no arranca si falta alguna. La primera vez, sobre una base vacía, crea el administrador inicial y escribe en el log el enlace para crear su contraseña (ver [Ambientes y administrador inicial](#ambientes-y-administrador-inicial)).

### Probar

Ejecuta todas las pruebas (unitarias e integración juntas):

```bash
./gradlew test
```

```powershell
.\gradlew.bat test
```

La consola lista cada prueba con su resultado, usando el nombre de `@DisplayName`, y al final de cada subproyecto muestra sus totales:

```text
LayerNamingRulesTests > NFR-MNT-001: a module that follows every layer naming rule passes PASSED
...
Tests :app-service: SUCCESS - <total> run, <total> passed, 0 failed, 0 skipped
```

Si una prueba falla, aparece como `FAILED` con la traza completa del error. Esto se configura en `build.gradle.kts` (`testLogging` y el resumen de la tarea de pruebas), así que también ocurre con `check` y `build`.

Gradle no vuelve a ejecutar las pruebas si nada cambió desde la última vez; en ese caso la tarea sale como `UP-TO-DATE` y no lista nada. Para forzar la ejecución y ver la lista otra vez:

```bash
./gradlew test --rerun
```

```powershell
.\gradlew.bat test --rerun
```

- Reporte de pruebas: `<subproyecto>/build/reports/tests/test/index.html`, por ejemplo `applications/app-service/build/reports/tests/test/index.html`.
- Al terminar, `test` genera también el reporte de cobertura (ver abajo), pero **no** aplica el umbral de 80 % ni Checkstyle. Para eso se usa `check` o `build`.

Ejecutar una sola clase de prueba o un solo método:

```bash
./gradlew :app-service:test --tests "co.hielosgm.conventions.LayerNamingRulesTests"
./gradlew :app-service:test --tests "co.hielosgm.conventions.LayerNamingRulesTests.validModulePasses"
```

```powershell
.\gradlew.bat :app-service:test --tests "co.hielosgm.conventions.LayerNamingRulesTests"
```

### Ejecutar pruebas desde VS Code

Para correr una prueba o una clase de prueba desde el archivo, con un botón junto al código.

**1. Instalar las extensiones.** Al abrir el repositorio, VS Code las sugiere porque están en `.vscode/extensions.json`. También se pueden instalar a mano desde la vista de extensiones (`Ctrl+Shift+X`):

| Extensión | ID | Para qué |
|---|---|---|
| Extension Pack for Java | `vscjava.vscode-java-pack` | Soporte de Java. Incluye **Test Runner for Java**, que agrega los botones para ejecutar pruebas. |
| Gradle for Java | `vscjava.vscode-gradle` | Importa el proyecto desde `build.gradle.kts` y muestra las tareas de Gradle. |

**2. Abrir la carpeta.** Abre la raíz del repositorio (`hielos-gm/`) con *File > Open Folder*. La extensión de Java detecta el proyecto Gradle de `backend/` y lo importa; la primera vez tarda unos minutos mientras descarga Gradle y las dependencias.

**3. Usar el JDK 25.** Si VS Code no encuentra el JDK 25, indícale dónde está en tu configuración de usuario (`Ctrl+Shift+P` > *Preferences: Open User Settings (JSON)*). Ajusta la ruta a tu instalación:

```json
"java.jdt.ls.java.home": "C:\\Program Files\\Java\\jdk-25",
"java.configuration.runtimes": [
  { "name": "JavaSE-25", "path": "C:\\Program Files\\Java\\jdk-25", "default": true }
]
```

**4. Ejecutar.**

- **Desde el archivo:** abre una clase de prueba, por ejemplo `applications/app-service/src/test/java/co/hielosgm/conventions/LayerNamingRulesTests.java`. Junto a la clase y a cada método con `@Test` aparece un ▶ verde en el margen. El de la clase ejecuta todas sus pruebas; el de un método, solo esa. Clic derecho sobre el ▶ permite depurar.
- **Desde la vista Testing** (ícono de matraz en la barra lateral): muestra todas las pruebas en árbol, con sus resultados, y permite ejecutarlas o depurarlas por clase o por método.
- **Comando:** `Ctrl+Shift+P` > *Java: Run Tests in Current File*.

**Opciones de la JVM.** Test Runner for Java ejecuta las pruebas por su cuenta, no con Gradle, así que no lee las opciones de BlockHound de `build.gradle.kts`. Por eso el repositorio trae `.vscode/settings.json` con las mismas opciones en `java.test.config` (`vmArgs`). Si cambian en `build.gradle.kts`, hay que cambiarlas también ahí.

**Diferencias con la terminal.** Desde VS Code no corre JaCoCo ni Checkstyle, y no se muestra el resumen de totales. Antes de entregar un cambio hay que ejecutar `.\gradlew.bat build` (o `./gradlew build`) en la terminal. También se puede ejecutar la tarea `test` de Gradle desde la vista **Gradle** de la barra lateral (*hielos-gm-backend > Tasks > verification > test*); esa sí usa `build.gradle.kts` completo.

### Probar con cobertura

Ejecuta las pruebas, genera el reporte de JaCoCo y **falla si las líneas o las ramas quedan por debajo de 80 %**. También pasa Checkstyle:

```bash
./gradlew check
```

```powershell
.\gradlew.bat check
```

Al final se imprime un resumen como `Coverage: lines 100.0 %, branches none (minimum 80 %, target 100 %)`; `none` indica que no hay ramas que medir. Si la cobertura queda por debajo de 100 % (la meta), se muestra una advertencia con el enlace al reporte.

Dónde queda el reporte:

| Formato | Ruta (desde `backend/`) |
|---|---|
| HTML | `applications/app-service/build/reports/jacoco/testCodeCoverageReport/html/index.html` |
| XML | `applications/app-service/build/reports/jacoco/testCodeCoverageReport/testCodeCoverageReport.xml` |

El reporte es uno solo para todo el backend: `app-service` agrega el código de producción y las pruebas de todos los subproyectos.

Abrir el reporte HTML:

```bash
xdg-open applications/app-service/build/reports/jacoco/testCodeCoverageReport/html/index.html   # Linux
open applications/app-service/build/reports/jacoco/testCodeCoverageReport/html/index.html       # macOS
```

```powershell
start applications\app-service\build\reports\jacoco\testCodeCoverageReport\html\index.html
```

### Construir

Compila, revisa el estilo, ejecuta todas las pruebas, aplica el umbral de cobertura y empaqueta. Es el comando que debe pasar antes de entregar un cambio:

```bash
./gradlew build
```

```powershell
.\gradlew.bat build
```

Resultado en `applications/app-service/build/libs/`:

- `hielos-gm-backend-0.0.1-SNAPSHOT.jar`: el JAR ejecutable de Spring Boot.
- `hielos-gm-backend-0.0.1-SNAPSHOT-plain.jar`: solo las clases del proyecto, sin dependencias; no se ejecuta.

Ejecutar el JAR construido:

```bash
DB_URL=//localhost:5432/hielos_gm DB_USER=hielos_gm DB_PASSWORD=hielos_gm_local \
    java -jar applications/app-service/build/libs/hielos-gm-backend-0.0.1-SNAPSHOT.jar
```

```powershell
$env:DB_URL = "//localhost:5432/hielos_gm"; $env:DB_USER = "hielos_gm"; $env:DB_PASSWORD = "hielos_gm_local"
java -jar applications\app-service\build\libs\hielos-gm-backend-0.0.1-SNAPSHOT.jar
```

`./gradlew assemble` genera los mismos JAR sin pruebas ni revisiones; sirve para probar rápido, no para entregar.

## Versiones

| Componente | Versión |
|---|---|
| Java (toolchain) | 25 |
| Spring Boot | 4.2.0 |
| Gradle (wrapper) | 9.9.3 |
| BlockHound (solo pruebas) | 1.0.19.RELEASE |
| Checkstyle | 14.5.0 |
| ArchUnit (solo pruebas) | 1.5.1 |
| JaCoCo (cobertura) | 0.8.16 |
| PostgreSQL (imagen de Docker) | 18 (`postgres:18-alpine`) |
| Controlador R2DBC (`r2dbc-postgresql`) | 1.1.3.RELEASE |
| Flyway | 12.11.0 |
| Controlador JDBC de PostgreSQL (solo Flyway) | 42.7.14 |
| Testcontainers (solo pruebas) | 2.0.5 |
| Spring Security Crypto | 7.2.0 |
| BouncyCastle (`bcprov-jdk18on`) | 1.87 |

R2DBC, Flyway, los controladores, Testcontainers y Spring Security Crypto no tienen versión en `build.gradle.kts`: la fija Spring Boot 4.2.0. BouncyCastle sí la tiene, porque Spring Boot no la administra.

## Pruebas y cobertura

Las pruebas usan JUnit; `StepVerifier` para los flujos reactivos y `WebTestClient` para la API. Unitarias e integración corren juntas en `./gradlew build` (`NFR-TST-001`).

- **Cobertura** ([regla](gradle/coverage.gradle.kts)): JaCoCo mide todo el código de producción de todos los subproyectos con un reporte agregado en `app-service`, sin exclusiones. El build falla si las líneas o las ramas quedan por debajo de 80 %, y advierte si quedan por debajo de 100 %, que es la meta.
- **La regla tiene su propia prueba:** `CoverageGateTests` construye un proyecto de ejemplo con el wrapper de Gradle y la misma regla, y comprueba que falla por debajo de 80 % y pasa desde 80 %. Por eso el build tarda alrededor de un minuto más y la primera vez necesita conexión para descargar JUnit.
- **Trazabilidad** (`TestTraceabilityRulesTests`): el nombre visible de cada prueba (`@DisplayName`, o `name` en una prueba parametrizada) empieza con el ID de un requisito que exista en `docs/requisitos/`, por ejemplo `@DisplayName("NFR-TST-001: ...")`. Una prueba sin ID, o con un ID que no existe, hace fallar el build.
- **Pruebas con base de datos** (`NFR-DATA-002`): todas las pruebas de Spring (`@SpringBootTest`) usan un PostgreSQL real en un contenedor de Testcontainers, el mismo para toda la ejecución. Se conectan con `@Import(PostgresTestConfiguration.class)`, que da la dirección a R2DBC y a Flyway con `@ServiceConnection`. Docker debe estar en ejecución. `src/test/resources/config/application.yml` da a `DB_URL`, `DB_USER` y `DB_PASSWORD` una dirección que no existe, solo para que la configuración cargue: si una prueba la usara, fallaría.

### BlockHound y opciones de la JVM

Las pruebas instalan BlockHound en todas las ejecuciones: cualquier llamada bloqueante dentro de un flujo reactivo hace fallar la prueba (`NFR-BE-001`).

**Única excepción** (`NFR-DATA-002`): [`ScramBlockHoundIntegration`](applications/app-service/src/test/java/co/hielosgm/ScramBlockHoundIntegration.java), registrada en `applications/app-service/src/test/resources/META-INF/services/reactor.blockhound.integration.BlockHoundIntegration`, permite bloquear solo dentro de `com.ongres.scram.common.ScramFunctions.nonce`. Cuando `r2dbc-postgresql` abre una conexión nueva, inicia sesión con SCRAM-SHA-256 en un hilo de Netty y genera el nonce con `SecureRandom`. En Linux, eso lee unos bytes de `/dev/urandom` con `FileInputStream.readBytes`, que BlockHound marca aunque nunca espera. En Windows no se lee ningún archivo, así que el fallo solo aparecía en GitHub Actions. `BlockHoundAllowancesTests` comprueba que la excepción está registrada y que la misma llamada fuera del nonce se sigue rechazando. No se permite `SecureRandom` ni `FileInputStream` en general, y no se desactiva BlockHound.

Para reproducir en Windows la verificación de Linux, con Docker Desktop en marcha, se pueden correr las pruebas dentro de un contenedor `eclipse-temurin:25` que use el Docker del equipo: montar `//var/run/docker.sock` y pasar `TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal`.

BlockHound 1.0.19, la última versión publicada, usa en Java 25 mecanismos que la JVM avisa como obsoletos: carga dinámica de agentes, acceso nativo, `sun.misc.Unsafe` y la opción `AllowRedefinitionToAddDeleteMethods`. Esos avisos no son errores. La tarea de pruebas de `build.gradle.kts` pasa estas opciones a la JVM:

| Opción | Motivo |
|---|---|
| `-XX:+AllowRedefinitionToAddDeleteMethods` | BlockHound la necesita para instrumentar clases del JDK. Su aviso no se puede ocultar. |
| `-XX:+EnableDynamicAgentLoading` | BlockHound y Mockito cargan el agente de Byte Buddy en tiempo de ejecución. |
| `-Xshare:off` | BlockHound modifica el *bootstrap class path*, que de todos modos desactiva el *class data sharing*. |
| `--enable-native-access=ALL-UNNAMED` | Acceso nativo que hace BlockHound 1.0.19 en Java 25. |
| `--sun-misc-unsafe-memory-access=allow` | Llamadas a `sun.misc.Unsafe` que hace BlockHound 1.0.19 en Java 25. |

No hace falta pasarlas a mano: Gradle las aplica a toda tarea de pruebas. Si una versión futura de Java deja de aceptar esos mecanismos, habrá que actualizar BlockHound; conviene revisar sus versiones nuevas al subir de Java.

## Idioma, estilo y nombres por capa

`./gradlew build` y `./gradlew check` también revisan el código de `main` y `test`, y fallan ante cualquier violación (`NFR-MNT-001` y `NFR-MNT-002`):

- **Checkstyle** ([configuración](config/checkstyle/checkstyle.xml)): identificadores con las convenciones de Java y solo caracteres ASCII; comentarios sin tildes, `ñ`, `¿` ni `¡`; una lista de palabras comunes en español prohibida en identificadores y comentarios; sangría en múltiplos de 4 espacios sin tabuladores, sin `import *` ni imports sin usar, llaves obligatorias y líneas de hasta 120 caracteres. Los textos entre comillas no se revisan: ahí van los mensajes en español para el usuario. La lista de palabras es una heurística y no reemplaza la revisión de código. Reportes en `<subproyecto>/build/reports/checkstyle/main.html` y `test.html`.
- **ArchUnit** (`LayerNamingRulesTests`): paquetes y sufijos de clase de [ADR-004](../docs/adr/ADR-004-estructura-scaffold-backend.md#4-nombres): en el modelo, `record` en `entity` y en `value` (con sufijo `Value`), `enum` en `enums` y excepciones en `exception`, e interfaces `Repository` en `gateways.repository` y `Service` en `gateways.service` ([ADR-007](../docs/adr/ADR-007-modelo-por-tipo-de-pieza.md)); clases `UseCase` con un único método público `execute`, y sus `Command`, `Query` o `Result`, en `usecase`; `Adapter` en `drivenadapter` (y solo `Adapter` o `Row` en `drivenadapter.r2dbc`); `RouterRest`, `Handler` y `WebFilter` (`FR-ACC-003`) en la raíz de cada módulo de `entrypoint`, `Request` en su carpeta `request` y `Response` en `response` (regla `entryPointFolders`). Las clases de un `shared` no necesitan el sufijo de su capa, pero nunca llevan el de otra. No se usan `@RestController`, `Controller` ni `Gateway`, y `Service` solo en `gateways.service`. Un campo que guarda un `Repository`, `Service`, `UseCase`, `Adapter`, `Handler` o `RouterRest` termina con ese sufijo (`UserRepository usersRepository`; regla `referenceNaming`).
- **Límites entre módulos** (`ModuleBoundaryRulesTests`): solo se permiten las dependencias entre capas y módulos de [ADR-004, secciones 2 y 3](../docs/adr/ADR-004-estructura-scaffold-backend.md#2-paquetes-y-módulos-de-negocio). De otro módulo solo se usan sus casos de uso y las entidades que devuelven, y solo desde `usecase` o `entrypoint`. Un `shared` sigue la dirección de las capas y nunca usa un módulo de negocio. Gradle ya impide, al compilar, que `domain` dependa de `infrastructure`.

Para revisar solo el estilo, sin ejecutar las pruebas: `./gradlew checkstyleMain checkstyleTest` (en Windows, `.\gradlew.bat checkstyleMain checkstyleTest`).

## Dinero: `MoneyValue`

Todo importe en pesos colombianos se maneja con [`co.hielosgm.model.shared.value.MoneyValue`](domain/model/src/main/java/co/hielosgm/model/shared/value/MoneyValue.java) (`NFR-DATA-001`), nunca con `double` ni `float`. Es un objeto de valor inmutable sobre `BigDecimal` con escala fija 2 (centavos), y sigue la política del esquema `Money` del contrato [OpenAPI](../docs/openapi/hielos-gm.yaml):

```java
MoneyValue price = MoneyValue.parse("37000.00");           // formato de la API: exactamente 2 decimales
MoneyValue third = price.dividedBy(new BigDecimal("3")); // 12333.33: al centavo con HALF_UP
MoneyValue charged = MoneyValue.parse("12333.50").roundToPeso(); // 12334.00: mitades hacia arriba
String json = charged.toApiString();             // "12334.00"; el cero siempre es "0.00"
```

- `plus` y `minus` son exactos; `times` y `dividedBy` redondean al centavo con `HALF_UP`.
- `roundToPeso()` redondea al peso con `HALF_UP` (la mitad se aleja de cero). Cuándo se aplica al cobrar lo decide `FR-COST-006`.
- `MoneyValue.parse` y `MoneyValue.of(BigDecimal)` rechazan más de 2 decimales en lugar de redondearlos. Las entradas inválidas, los nulos y la división por cero lanzan `IllegalArgumentException`.
- Pruebas: `MoneyValueTests`, que también lee el contrato OpenAPI y comprueba que su patrón acepta las salidas de `MoneyValue`.

## Fechas: `BusinessTimeValue`

Las fechas de negocio se calculan en `America/Bogota` (`NFR-DATA-005`), nunca con la zona del servidor ni con `LocalDateTime.now()`. [`co.hielosgm.model.shared.value.BusinessTimeValue`](domain/model/src/main/java/co/hielosgm/model/shared/value/BusinessTimeValue.java) recibe el `java.time.Clock` que registra [`TimeConfiguration`](src/main/java/co/hielosgm/TimeConfiguration.java) (el reloj del sistema en UTC); en las pruebas se usa `Clock.fixed`:

```java
BusinessTimeValue time = new BusinessTimeValue(Clock.fixed(Instant.parse("2026-12-08T04:59:59Z"), ZoneOffset.UTC));
time.today();                                          // 2026-12-07: aún es 7 de diciembre en Bogotá
BusinessTimeValue.toApiString(time.now());                  // "2026-12-07T23:59:59-05:00"
BusinessTimeValue.endOfDay(LocalDate.parse("2026-12-07")); // 2026-12-08T05:00:00Z, exclusivo
EventTimeValue event = time.captureEventTime(effectiveAt);  // fecha efectiva y fecha de captura
```

- Los formatos siguen los esquemas `BusinessDate` e `Instant` del contrato [OpenAPI](../docs/openapi/hielos-gm.yaml): `parseInstant` exige desfase y `parseDate` exige `AAAA-MM-DD` con un día que exista. Las entradas inválidas y los nulos lanzan `IllegalArgumentException`.
- [`EventTimeValue`](domain/model/src/main/java/co/hielosgm/model/shared/value/EventTimeValue.java) guarda `effectiveAt` y `recordedAt` tal como llegan; las reglas sobre fechas futuras o retroactivas son de cada requisito.
- Pruebas: `BusinessTimeTests` (medianoche, fin de mes y de año, JVM en otra zona y contrato OpenAPI), `EventTimeTests` y `TimeConfigurationTests`.

## Base de datos: PostgreSQL

El backend usa PostgreSQL con Spring Data R2DBC (acceso reactivo) y Flyway (migraciones) ([ADR-001, secciones 4 y 5](../docs/adr/ADR-001-arquitectura-base.md#4-datos-postgresql-con-r2dbc), `NFR-DATA-002`). Flyway usa el controlador JDBC solo para aplicar las migraciones al arrancar; la aplicación nunca lo usa para leer ni escribir.

**Variables de conexión.** [`application.yml`](applications/app-service/src/main/resources/application.yml) lee tres variables y no tiene valores por defecto:

| Variable | Qué es | Ejemplo |
|---|---|---|
| `DB_URL` | Dirección de la base **sin el esquema** | `//localhost:5432/hielos_gm` |
| `DB_USER` | Usuario | `hielos_gm` |
| `DB_PASSWORD` | Contraseña | — |

`DB_URL` va sin esquema porque R2DBC lo usa como `r2dbc:postgresql:${DB_URL}` y Flyway como `jdbc:postgresql:${DB_URL}`. Ninguna contraseña real se guarda en el repositorio.

**PostgreSQL local con Docker Compose.** [`compose.yaml`](../compose.yaml), en la raíz del repositorio, levanta PostgreSQL 18 en el puerto 5432 con la base `hielos_gm`, el usuario `hielos_gm` y la contraseña `hielos_gm_local`, que solo sirve en el equipo local. Los datos quedan en el volumen `postgres-data` y sobreviven al reinicio del contenedor. Desde la raíz del repositorio (`hielos-gm/`):

```powershell
docker compose up -d      # levanta PostgreSQL en segundo plano
docker compose ps         # el servicio postgres debe aparecer como running
docker compose stop       # lo detiene y conserva los datos
docker compose down -v    # lo borra junto con sus datos (volumen incluido)
```

**Perfil `dev`.** [`application-dev.yml`](applications/app-service/src/main/resources/application-dev.yml) da a las tres variables los valores de `compose.yaml`; si una variable existe en el entorno, gana la variable. Reemplaza al perfil `local` desde `FR-ACC-009`. Así, con Docker Compose arriba, basta con:

```powershell
cd backend
.\gradlew.bat bootRun --args='--spring.profiles.active=dev'
```

Quien prefiera un PostgreSQL instalado en Windows puede usarlo cambiando solo las variables. `DatabaseConfigurationTests` comprueba que el perfil `dev` coincide con `compose.yaml` y que las variables tienen prioridad.

**Migraciones.** Las migraciones de la aplicación están en `applications/app-service/src/main/resources/db/migration` (`V1__descripcion.sql`, ...), y Flyway las aplica al arrancar. Cada tabla llega con el requisito que la necesita. La primera es `V1__create_idempotency_records.sql` (`NFR-DATA-003`), con el esquema `idempotency`; la segunda, `V2__create_audit_log.sql` (`NFR-SEC-004`), con el esquema `audit`; la tercera, `V3__create_organization.sql`, con el esquema `organization`, la cuarta, `V4__create_access.sql`, con el esquema `access` (las dos de `FR-ACC-009`), y la quinta, `V5__create_session.sql`, con la tabla `access.session` (`FR-ACC-001`).

## Transacciones

Caja, inventario, saldos, estado y auditoría se confirman juntos o no se registra nada (`NFR-DATA-002`). Las reglas, de [ADR-001, secciones 2 y 4](../docs/adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture):

- **El caso de uso define la transacción.** Cada clase `*UseCase` lleva `@Transactional` (de `org.springframework.transaction.annotation`) en la clase. `drivenadapter` y `entrypoint` nunca lo usan. Spring Boot configura solo el `R2dbcTransactionManager` y el `TransactionalOperator`.
- **Entre módulos, una sola transacción.** Cuando un caso de uso llama al caso de uso de otro módulo, la transacción abierta viaja en el contexto de Reactor y el otro módulo se une a ella. Si algo falla en cualquiera de los dos, se deshace todo.
- **Nadie se suscribe por su cuenta.** En el código de producción no se llama a `subscribe`, `block`, `blockOptional`, `blockFirst`, `blockLast`, `toFuture`, `toStream` ni `toIterable` de `Mono` o `Flux`: un flujo suscrito aparte corre fuera de la transacción. Los casos de uso devuelven el `Mono` o el `Flux` y WebFlux se suscribe. La única excepción es un `ApplicationRunner` de `co.hielosgm.config`, que espera su flujo una vez al arrancar, como `InitialAdministratorRunner` ([ADR-006](../docs/adr/ADR-006-administrador-inicial-y-enlaces.md#2-única-excepción-a-no-suscribirse)).
- **Ediciones simultáneas:** bloqueo optimista con una columna `version` (`@Version` en la fila). Si otro usuario cambió el registro, el guardado falla con `OptimisticLockingFailureException` y se deshace toda la transacción. La API lo responde con 409 y el código `CONCURRENT_MODIFICATION` (ver [Errores de la API](#errores-de-la-api)).
- **Descuentos de inventario o caja:** se lee la fila con `SELECT ... FOR UPDATE`, que la bloquea hasta el fin de la transacción, y una restricción `CHECK` en la tabla impide el saldo negativo como última defensa.

**Cómo se verifica:**

- `TransactionRulesTests` (ArchUnit, regla [`TransactionRules`](applications/app-service/src/test/java/co/hielosgm/conventions/TransactionRules.java)) hace cumplir las tres primeras reglas sobre `co.hielosgm`, con ejemplos válidos e inválidos en `src/test/java/transactionrulesfixture/`.
- `TransactionalConsistencyTests` prueba el criterio contra PostgreSQL real con dos módulos de ejemplo, `sales` y `finance`, en `applications/app-service/src/test/java/transactionfixture/`. Sus tablas solo existen en la migración de prueba `src/test/resources/db/transactionfixture/` y en sus propios esquemas (`sales_fixture`, `finance_fixture`). Comprueba éxito, fallo después de escribir caja e inventario, fallo en la auditoría, cancelación a mitad del flujo, fallo dentro del `port.in` del otro módulo, versión vieja y dos retiros simultáneos.

**Convención para cada requisito que escriba datos:** su plan incluye una prueba de éxito y una de **fallo intermedio** con sus tablas reales: el flujo falla después de escribir parte de los datos y la prueba comprueba que no quedó nada. La revisión del plan lo verifica.

## Idempotencia: `Idempotency-Key`

Una solicitud repetida con la misma clave de idempotencia produce un solo efecto y devuelve el resultado original (`NFR-DATA-003`, [ADR-001, secciones 1, 3 y 4](../docs/adr/ADR-001-arquitectura-base.md#3-comunicación-frontendbackend)).

- **Módulo `idempotency`.** Es dueño de la tabla `idempotency.idempotency_record`, con clave primaria `(organization_id, idempotency_key)`. Su API pública es `ApplyIdempotencyUseCase` (`domain/usecase`); el modelo y los gateways están en `co.hielosgm.model.idempotency` (`entity`, `value`, `exception`, `gateways`) y los adaptadores en `drivenadapter.r2dbc.idempotency` y `drivenadapter.fingerprint.idempotency`.
- **Cómo se usa.** El caso de uso que crea efectos (por ejemplo, registrar una venta) envuelve su operación, dentro de su propia transacción:

  ```java
  return applyIdempotency.execute(
          new ApplyIdempotencyCommand(command.organizationId(), command.key(), "sales.register-sale", requestData),
          SaleResult.class,
          () -> registerSale(command));
  ```

  `requestData` son los datos de la solicitud sin la clave; su huella SHA-256 distingue un reintento de otra solicitud. El nombre de la operación es `<módulo>.<acción>`.
- **Qué pasa por dentro.** `ApplyIdempotencyUseCase` se une a la transacción del caso de uso y reclama la clave con `INSERT ... ON CONFLICT DO NOTHING`. Si la obtiene, ejecuta la operación y guarda el resultado como `jsonb`, en la misma transacción. Si la clave ya estaba confirmada con la misma huella, devuelve el resultado guardado sin ejecutar nada. Si estaba con otra huella u otra operación, lanza `IdempotencyKeyReusedException`, que la API responde con 409 y el código `IDEMPOTENCY_KEY_REUSED`. Si otra transacción tiene la misma clave abierta, PostgreSQL hace esperar a la segunda hasta que la primera termine.
- **Si la operación falla,** se deshace todo, también la clave, y el reintento se ejecuta de nuevo.
- **En el `Handler`,** el encabezado es obligatorio y es un UUID: se lee con `request.headers().firstHeader(IdempotencyKeyValue.HEADER)` y, si falta o no es un UUID, se lanza `ServerWebInputException`, que la API responde con 400 y el código `INVALID_REQUEST` (ver `SalesHandler` del ejemplo `idempotencyfixture`). El contrato está en el parámetro `IdempotencyKey` de [OpenAPI](../docs/openapi/hielos-gm.yaml).
- **Las claves no vencen** en el MVP. `created_at` permite limpiarlas después si hace falta.

**Cómo se verifica:** `ApplyIdempotencyUseCaseTests` (con dobles, sin base), `IdempotencyRecordTests`, `JsonRequestFingerprintAdapterTests`, `IdempotencyContractTests` (OpenAPI) e `IdempotencyTests`. Esta última corre contra PostgreSQL real con un módulo de ejemplo, `sales`, en `src/test/java/idempotencyfixture/`, y su tabla de la migración de prueba `src/test/resources/db/idempotencyfixture/`, en el esquema `sales_idempotency_fixture` con su propio historial de Flyway. Comprueba dos envíos simultáneos de la misma venta, el reintento, la misma clave con otra venta, el fallo a mitad de la venta, claves distintas, otra organización y el encabezado ausente o inválido.

## Auditoría

Las acciones financieras, de inventario, de roles y las correcciones guardan actor, fecha y cambios en un registro que no se edita ni se borra (`NFR-SEC-004`, [ADR-001, sección 4](../docs/adr/ADR-001-arquitectura-base.md#4-datos-postgresql-con-r2dbc), [guía senior](../docs/GUIA-SENIOR.md#38-auditoría-inmutable)). No son los logs técnicos de Logback.

- **Módulo `audit`.** Es dueño de la tabla `audit.audit_log` (`AuditLog` de [MODELO-LOGICO](../docs/MODELO-LOGICO.md)). Su API pública es `RecordAuditUseCase` (`domain/usecase`); el evento `AuditEntry` y el gateway `AuditLogRepository` están en `co.hielosgm.model.audit`, y el adaptador en `drivenadapter.r2dbc.audit`.
- **Cómo se usa.** El caso de uso de la acción, después de sus cambios y dentro de su transacción, registra solo los campos que cambiaron:

  ```java
  return payments.updateAmount(paymentId, newAmount)
          .then(recordAudit.execute(new RecordAuditCommand("payment", String.valueOf(paymentId),
                  "finance.correct-payment", Map.of("amount", oldAmount), Map.of("amount", newAmount),
                  command.actorId(), command.reason())));
  ```

  La acción se nombra `<módulo>.<acción>`. `previousValue` queda vacío al crear un registro y `newValue` al quitarlo. El motivo es opcional; cada requisito decide cuándo es obligatorio. Desde `FR-ORG-003`, el actor de una acción de un usuario sale del solicitante de la sesión (`RequesterValue.userId()`).
- **Qué rechaza `AuditEntry`.** Un evento sin cambios, un campo que conservó su valor y cualquier campo cuyo nombre contenga `password`, `token` o `secret`, también dentro de un valor anidado. El error llega como `IllegalArgumentException`, deshace la acción y la API lo responde como `INTERNAL_ERROR`, porque lo arma el código y no el usuario.
- **Qué pasa por dentro.** `RecordAuditUseCase` se une a la transacción abierta, pone la fecha con el `Clock` inyectable y el adaptador inserta los cambios como `jsonb`. El `id` lo genera PostgreSQL con `gen_random_uuid()`, porque `UUID.randomUUID()` lee `/dev/urandom` y BlockHound lo rechaza en el hilo reactivo.
- **Inmutable.** `AuditLogRepository` solo tiene `append`, no hay endpoint y un trigger rechaza `UPDATE`, `DELETE` y `TRUNCATE` en `audit.audit_log`. Por eso las pruebas no vacían esa tabla: cada una usa sus propios registros.

**Cómo se verifica:** `AuditEntryTests`, `AuditLogRepositoryTests`, `RecordAuditUseCaseTests` (con dobles, sin base) y `AuditLogTests`. Esta última corre contra PostgreSQL real con un módulo de ejemplo, `finance`, en `src/test/java/auditfixture/`, y su tabla de la migración de prueba `src/test/resources/db/auditfixture/`, en el esquema `finance_audit_fixture` con su propio historial de Flyway. Comprueba el evento de una corrección con actor, fecha, cambios y motivo, que solo guarda los campos cambiados, un evento por acción, que una acción que falla no deja evento ni cambio, y que `UPDATE`, `DELETE` y `TRUNCATE` se rechazan.

## Ambientes y administrador inicial

Hay tres perfiles de Spring ([ADR-006](../docs/adr/ADR-006-administrador-inicial-y-enlaces.md#4-ambientes-dev-qa-y-pdn)): `dev` para el equipo, `qa` para pruebas y `pdn` para producción. Se elige con `--spring.profiles.active=<perfil>` o con la variable `SPRING_PROFILES_ACTIVE`.

| Variable | Qué es | `dev` (valor por defecto) | `qa` y `pdn` |
|---|---|---|---|
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexión a PostgreSQL (ver [Base de datos](#base-de-datos-postgresql)) | Los de `compose.yaml` | Obligatorias |
| `INITIAL_ADMIN_NAME` | Nombre del administrador inicial | `Administrador local` | Obligatoria en una instalación nueva |
| `INITIAL_ADMIN_EMAIL` | Correo del administrador inicial, que recibe el enlace | `admin@hielosgm.local` | Obligatoria en una instalación nueva |
| `APP_PUBLIC_URL` | Dirección del frontend, base de los enlaces de crear y recuperar la contraseña | `http://localhost:4200` | Obligatoria en todo arranque |
| `MAIL_MODE` | Cómo sale el correo: `log` o `smtp` | Siempre `log` (no se lee) | `qa`: `log` por defecto; `pdn`: siempre `smtp` |

- **Administrador inicial (`FR-ACC-009`).** Al arrancar, `InitialAdministratorRunner` llama a `ProvisionInitialAdministratorUseCase`. Si ningún usuario tiene el rol `ADMINISTRATOR`, crea en una sola transacción la organización (sin nombre hasta el perfil del negocio), el usuario sin contraseña (`PENDING_PASSWORD`, no puede iniciar sesión), el rol `ADMINISTRATOR` de organización, su asignación, el enlace y el evento de auditoría, y al final envía el correo. Si ya hay un administrador, no hace nada y no necesita `INITIAL_ADMIN_NAME` ni `INITIAL_ADMIN_EMAIL`. Una instalación nueva sin datos válidos no arranca y el error nombra las variables.
- **Enlace.** `{APP_PUBLIC_URL}/auth/create-password?token=<token>`, con un token aleatorio de 256 bits. La base guarda solo su SHA-256 en `access.password_reset_token`, con vencimiento a los 30 minutos.
- **Crear o recuperar la contraseña (`FR-ACC-002`).** Dos rutas sin sesión ni `Idempotency-Key` ([OpenAPI](../docs/openapi/hielos-gm.yaml)):
  - `POST /api/v1/auth/password-reset` con `{ "token", "password" }` usa el enlace: guarda solo el hash Argon2id, deja al usuario `ACTIVE` y responde 204. Un enlace usado o inexistente responde `PASSWORD_LINK_INVALID`, uno vencido `PASSWORD_LINK_EXPIRED` y una contraseña fuera de la política (8 a 128 caracteres, con mayúscula, minúscula, número y carácter especial) `PASSWORD_TOO_WEAK`.
  - `POST /api/v1/auth/password-recovery` con `{ "email" }` responde siempre 202. Si el correo tiene cuenta, revoca sus enlaces sin usar y envía uno nuevo a `{APP_PUBLIC_URL}/auth/reset-password?token=<token>`. Así el administrador inicial pide otro enlace si el primero venció, sin intervenir la base.
  - En `dev`, el enlace se copia del log y la contraseña se crea, por ejemplo, con `curl -X POST http://localhost:8080/api/v1/auth/password-reset -H 'Content-Type: application/json' -d '{"token":"<token>","password":"Hielo#2026"}'`.
- **Iniciar sesión (`FR-ACC-001`).** `POST /api/v1/auth/login` con `{ "email", "password" }`, sin sesión ni `Idempotency-Key` ([ADR-009](../docs/adr/ADR-009-autenticacion-y-sesion.md)). Un usuario `ACTIVE` con la contraseña correcta recibe 200 con `{ data: { user, roles, expiresAt } }` (sobre de [ADR-010](../docs/adr/ADR-010-sobre-de-respuesta.md)) y la cookie `HGM_SESSION` (`HttpOnly`, `Secure`, `SameSite=Strict`, `Path=/api`, 24 horas). El token es aleatorio de 256 bits y la base guarda solo su SHA-256 en `access.session`. Un correo sin cuenta, una contraseña incorrecta o un usuario `PENDING_PASSWORD` responden igual: 401 `INVALID_CREDENTIALS`. En `dev`, después de crear la contraseña: `curl -i -X POST http://localhost:8080/api/v1/auth/login -H 'Content-Type: application/json' -d '{"email":"admin@hielosgm.local","password":"Hielo#2026"}'`. Restablecer la contraseña cierra todas las sesiones abiertas del usuario.
- **Sesión y cierre (`FR-ACC-003`).** `SessionWebFilter` exige una sesión vigente en toda ruta `/api/**` salvo `/auth/login`, `/auth/logout`, `/auth/password-recovery` y `/auth/password-reset`: sin cookie, con un token desconocido o con una sesión vencida o cerrada responde 401 `SESSION_INVALID` antes de llegar a la ruta. La sesión dura 24 horas fijas, sin renovarse. `GET /api/v1/auth/session` devuelve `{ data: { user, roles, expiresAt } }` y `POST /api/v1/auth/logout` cierra la sesión, borra la cookie y responde siempre 204 ([ADR-009, sección 6](../docs/adr/ADR-009-autenticacion-y-sesion.md#6-sesión-en-cada-solicitud-y-cierre-fr-acc-003)). En `dev`, con el token de la cookie del ingreso: `curl -i http://localhost:8080/api/v1/auth/session -b 'HGM_SESSION=<token>'` y `curl -i -X POST http://localhost:8080/api/v1/auth/logout -b 'HGM_SESSION=<token>'`.
- **Sedes (`FR-ORG-003`).** Solo el Administrador las gestiona: `GET /api/v1/sites` las lista por nombre, `POST /api/v1/sites` con `{ "name" }` y `Idempotency-Key` crea una (201) y `PUT /api/v1/sites/{siteId}` con `{ "name", "version" }` cambia su nombre (200); una versión vieja responde 409 `CONCURRENT_MODIFICATION`. Cualquier otro rol recibe 403 `ACCESS_DENIED`. `SessionWebFilter` deja en la solicitud el solicitante (`RequesterValue`), que los handlers leen con `Requesters` (`entrypoint.api.shared`) y pasan al caso de uso; cada caso de uso declara el rol que necesita (`REQUIRED_ROLE`, aquí `ADMINISTRATOR`) y llama a `requireOrganizationRole(...)`; así `organization` no depende de `access` ([ADR-009, sección 7](../docs/adr/ADR-009-autenticacion-y-sesion.md#7-quién-pide-en-cada-solicitud-fr-org-003)). El nombre es único en la organización sin distinguir mayúsculas (índice `site_name_uk` de `V6__create_site.sql`). En `dev`: `curl -i -X POST http://localhost:8080/api/v1/sites -b 'HGM_SESSION=<token>' -H 'Content-Type: application/json' -H "Idempotency-Key: $(uuidgen)" -d '{"name":"Sede principal"}'`. Lo prueban `SiteManagementTests` (PostgreSQL real), `OrganizationHandlerTests`, los `*SiteUseCaseTests` y `RequesterValueTests`.
- **Sede activa y almacenamientos por sede (`FR-ORG-002`).** Las rutas sobre datos de una sede exigen el encabezado `X-Site-Id` con la sede activa ([ADR-011](../docs/adr/ADR-011-sede-activa.md)): el handler lo lee con `ActiveSites` y el caso de uso lo comprueba con `FindSiteUseCase` (sin él, 400 `ACTIVE_SITE_REQUIRED`; con una sede ajena, inexistente o que el usuario no ve, 404). El ingreso y `GET /auth/session` traen `sites`, las sedes que ve el usuario (`ListVisibleSitesUseCase`). Los almacenamientos son el primer registro por sede (`V7__create_storage_location.sql`): `GET /api/v1/storage-locations`, `POST /api/v1/storage-locations` con `{ "name", "unitId", "capacity" }` e `Idempotency-Key`, `GET /api/v1/storage-locations/{storageLocationId}` y `PUT /api/v1/storage-locations/{storageLocationId}` con `{ "name", "unitId", "capacity", "version" }` (409 si la versión cambió); la respuesta trae `unit` con `id`, `name` y `symbol`, solo del Administrador; uno de otra sede responde 404. En `dev`: `curl -i http://localhost:8080/api/v1/storage-locations -b 'HGM_SESSION=<token>' -H 'X-Site-Id: <siteId>'`. Lo prueban `SiteIsolationTests` (PostgreSQL real), `OrganizationHandlerTests`, `AccessHandlerTests`, `FindSiteUseCaseTests`, `ListVisibleSitesUseCaseTests` y los `*StorageLocation*Tests`.
- **Unidades de medida (`FR-CAT-004`).** Cada organización configura las suyas (`V8__create_measurement_unit.sql`, esquema `catalog`): `GET /api/v1/measurement-units`, `POST /api/v1/measurement-units` con `{ "name", "symbol" }` e `Idempotency-Key`, `GET /api/v1/measurement-units/{measurementUnitId}`, `PUT` con `{ "name", "symbol", "status", "version" }` (inhabilitar es `status: "INACTIVE"`) y `DELETE` (204; 409 `MEASUREMENT_UNIT_IN_USE` si algún almacenamiento la usa), solo del Administrador. Nombre y símbolo son únicos en la organización sin distinguir mayúsculas (índices `measurement_unit_name_uk` y `measurement_unit_symbol_uk`). Un almacenamiento solo toma una unidad activa (400 `STORAGE_UNIT_INVALID`); al editarlo puede conservar la suya aunque esté inhabilitada. La migración convierte los almacenamientos con el antiguo `KG` a una unidad "Kilogramo (kg)" de su organización. Como `organization` ya usa a `catalog`, `catalog` pregunta si una unidad está en uso con su puerto `MeasurementUnitUsageService`, que implementa `ModuleBridgesConfig` ([ADR-004, sección 3](../docs/adr/ADR-004-estructura-scaffold-backend.md#3-capas)). En `dev`: `curl -i http://localhost:8080/api/v1/measurement-units -b 'HGM_SESSION=<token>'`. Lo prueban `MeasurementUnitManagementTests` (PostgreSQL real), `CatalogHandlerTests` y los `*MeasurementUnit*Tests`.
- **Correo en `dev` y `qa`.** Con `MAIL_MODE=log`, `LogMailSenderAdapter` no envía nada: escribe en el log una entrada `Email not sent (app.mail.mode=log)` con el destinatario, el asunto y el texto con el enlace. En `dev` se copia el enlace desde la consola de `bootRun`.
- **Correo en `pdn`.** `smtp` no está implementado hasta que el ADR de despliegue elija el proveedor, así que hoy `pdn` no arranca, a propósito. `MAIL_MODE` vacío o desconocido también impide arrancar.
- **Revisar el administrador en `dev`.** Desde la raíz, `docker compose exec postgres psql -U hielos_gm -d hielos_gm` abre una consola de PostgreSQL dentro del contenedor (se sale con `\q`). Esta consulta muestra el administrador, su estado y su rol, y la siguiente, su enlace; el estado es `PENDING_PASSWORD` hasta que cree la contraseña:

  ```sql
  SELECT u.name, u.email, u.status, r.name AS role
  FROM access.users u
  JOIN access.user_site_role a ON a.user_id = u.id
  JOIN access.role r ON r.id = a.role_id;

  SELECT t.expires_at, t.used_at
  FROM access.password_reset_token t
  JOIN access.users u ON u.id = t.user_id;
  ```

- **Volver a empezar en `dev`.** Para provisionar de nuevo, se borra la base con `docker compose down -v` (desde la raíz) y se arranca otra vez.

**Cómo se verifica:** `UserTests`, `PersonNameValueTests`, `EmailAddressValueTests`, `PublicUrlValueTests`, `RoleTests`, `PasswordLinkTokenValueTests`, `PasswordResetTokenTests`, `MailMessageValueTests`, `OrganizationTests` y `SystemActorTests` (modelo); `ProvisionInitialAdministratorUseCaseTests` y `CreateOrganizationUseCaseTests` (con dobles); `SecureRandomPasswordTokenAdapterTests` y `LogMailSenderAdapterTests`; `MailConfigurationTests` y `EnvironmentProfilesTests`; e `InitialAdministratorTests`, que arranca la aplicación completa sobre una base vacía propia en el PostgreSQL de Testcontainers (`FreshInstallation`) y revisa la instalación nueva, el acceso bloqueado sin contraseña, el enlace del log contra el hash guardado, la auditoría, un segundo arranque sin cambios, el arranque sin datos y que un correo fallido no deja nada.

Para `FR-ACC-002`: `NewPasswordValueTests`, los casos de `FR-ACC-002` de `UserTests`, `PasswordResetTokenTests`, `MailMessageValueTests` y `PasswordLinkTokenValueTests`, y las pruebas de sus tres excepciones (modelo); `ResetPasswordUseCaseTests`, `RequestPasswordRecoveryUseCaseTests` y `ResetPasswordCommandTests` (con dobles); `SecureRandomPasswordTokenAdapterTests` (lectura del token); `AccessHandlerTests` y `ApiErrorHandlerTests` (rutas y códigos); `PublicUrlConfigurationTests`; y `PasswordResetTests`, que sobre una instalación nueva llama a la API y prueba el enlace vigente, usado y vencido, dos usos a la vez, la contraseña débil, que la base solo guarda el hash, la recuperación del administrador con el enlace vencido, la revocación de los enlaces anteriores y el correo desconocido.

Para `FR-ACC-001`: `SessionTests`, `SessionTokenValueTests`, `RoleAssignmentValueTests` e `InvalidCredentialsExceptionTests` (modelo); `SignInUseCaseTests` (con dobles); `SecureRandomSessionTokenAdapterTests`; `AccessHandlerTests` y `ApiErrorHandlerTests` (ruta, cookie y código 401); y `SignInTests`, que sobre una instalación nueva crea la contraseña del administrador e inicia sesión por HTTP: credenciales válidas con la cookie y los roles, una sesión por ingreso, contraseña incorrecta, correo sin cuenta con la misma respuesta, usuario sin contraseña y solicitudes mal formadas, y que la base y el log no guardan el token ni la contraseña.

## Errores de la API

Toda respuesta de error tiene la misma forma: Problem Details (RFC 9457, `application/problem+json`) con un código estable y un texto en español (`NFR-UX-001`, [ADR-005](../docs/adr/ADR-005-errores-api-y-shared-por-capa.md)). La interfaz muestra `detail` tal cual y usa `code` solo para decidir qué hacer, así que el backend es el único dueño del texto.

```json
{
  "type": "about:blank",
  "title": "Solicitud repetida con otros datos",
  "status": 409,
  "detail": "Este intento de guardado ya se usó con otros datos. Revisa la información y guarda de nuevo.",
  "instance": "/api/v1/sales",
  "code": "IDEMPOTENCY_KEY_REUSED"
}
```

- **Códigos.** Son el enum `ErrorCode` (`co.hielosgm.model.shared`), igual al esquema `ErrorCode` de [OpenAPI](../docs/openapi/hielos-gm.yaml): `INVALID_REQUEST` (400, o el 4xx de WebFlux), `RESOURCE_NOT_FOUND` (404), `IDEMPOTENCY_KEY_REUSED` (409), `CONCURRENT_MODIFICATION` (409), `PASSWORD_LINK_INVALID`, `PASSWORD_LINK_EXPIRED` y `PASSWORD_TOO_WEAK` (400, `FR-ACC-002`), `INVALID_CREDENTIALS` (401, `FR-ACC-001`), `SESSION_INVALID` (401, `FR-ACC-003`), `ACCESS_DENIED` (403), `SITE_NAME_INVALID` (400) y `SITE_NAME_TAKEN` (409, `FR-ORG-003`), `ACTIVE_SITE_REQUIRED`, `STORAGE_LOCATION_NAME_INVALID` y `STORAGE_CAPACITY_INVALID` (400), `STORAGE_UNIT_INVALID` (400, `FR-ORG-002`) e `INTERNAL_ERROR` (500).
- **Reglas de negocio.** Cada regla que el usuario pueda romper es una subclase de `BusinessRuleException` con su código. Para agregar una: el valor en `ErrorCode`, el mismo valor en el esquema de OpenAPI, y su estado y textos en español en `ApiErrorHandler`. Las pruebas fallan si falta alguno.
- **Traductor.** `ApiErrorHandler` (`co.hielosgm.entrypoint.api.shared`) es un `WebExceptionHandler` que corre antes que el de Spring Boot. `title` y `detail` salen de su tabla de textos en español, y `detail` es lo que lee el usuario; el mensaje de la excepción nunca va en la respuesta. Los `INTERNAL_ERROR` se escriben en el log con su traza.
- **Errores de programación.** Una `IllegalArgumentException` (por ejemplo, un evento de auditoría inválido) responde `INTERNAL_ERROR`: el usuario no la puede corregir.

**Cómo se verifica:** `ErrorCodeTests` (códigos en inglés e iguales a OpenAPI), `BusinessRuleExceptionTests`, `IdempotencyKeyReusedExceptionTests`, `ApiErrorHandlerTests` (estado, código, textos en español y ningún mensaje interno para cada error) y `ApiErrorTests`, que levanta la aplicación con el ejemplo `idempotencyfixture` y comprueba 409, 400, 404 y 500 de punta a punta.

## Contraseñas y logs

Las contraseñas se guardan solo como hash Argon2id y nunca aparecen en los logs (`NFR-SEC-001`, [ADR-003](../docs/adr/ADR-003-almacenamiento-contrasenas.md)).

- **Hash.** Los casos de uso del módulo `access` usan `PasswordHasherService` (`model.access.gateways.service`): `hashPassword(RawPasswordValue)` devuelve algo como `$argon2id$v=19$m=19456,t=2,p=1$<sal>$<hash>`, y `passwordMatchesHash(RawPasswordValue, hash)` lo comprueba. `Argon2PasswordHasherAdapter` (subproyecto `:password-hasher`, paquete `drivenadapter.argon2.access`) lo calcula en `boundedElastic`, nunca en el event loop. Un hash ausente o dañado devuelve `false`.
- **`RawPasswordValue`.** Toda contraseña recibida se envuelve en `RawPasswordValue.of(texto)` apenas entra al modelo. Su `toString()` es `***`, así que un comando o un error que la contenga no la muestra. No se guarda nunca.
- **Filtro de logs.** `applications/app-service/src/main/resources/logback-spring.xml` repite la consola de Spring Boot, pero el mensaje pasa por `SensitiveDataMaskingConverter`, que reemplaza por `***` el valor de todo campo cuyo nombre contiene "password" (`password=…`, `newPassword: …`, `"password":"…"`). Es una red de seguridad: igual no se debe escribir una contraseña en el log. No cubre las trazas de excepciones.
- **Log a archivo.** Si algún entorno usa `logging.file.name`, hay que agregar su appender en `logback-spring.xml`.

**Cómo se verifica:** `RawPasswordValueTests`, `Argon2PasswordHasherAdapterTests` (formato y parámetros, sal, contraseñas incorrectas, hashes inválidos, sin bloqueos y tiempo), `SensitiveDataMaskingConverterTests` y `SensitiveDataLoggingTests`, que carga `logback-spring.xml` con el sistema de logs de Spring Boot y revisa la consola.

## Verificación automática

En cada pull request y en cada push a `main`, el job `backend` de GitHub Actions ([flujo de trabajo](../.github/workflows/verify.yml), [ADR-002](../docs/adr/ADR-002-verificacion-automatica.md)) ejecuta en Ubuntu, con Temurin 25:

```bash
./gradlew build
```

Es el mismo comando de [Construir](#construir): compila, revisa Checkstyle y las reglas de arquitectura, ejecuta todas las pruebas y falla por debajo de 80 % de cobertura. Para reproducir la verificación en local basta con ejecutarlo desde `backend/` (en Windows, `.\gradlew.bat build`, con `TEMP` sin espacios). Para repetirla desde cero, como en GitHub, `./gradlew clean build`.

- **La regla tiene su propia prueba** (`ContinuousVerificationRulesTests`): lee `.github/workflows/verify.yml` con SnakeYAML, que ya trae Spring Boot, y falla si el flujo deja de correr en pull requests o en `main`, filtra por rutas, deja de ejecutar `./gradlew build` en `backend/` con Java 25, cambia el nombre del check `backend` o ignora un fallo con `continue-on-error` o `|| true`. Los ejemplos incorrectos están en `src/test/resources/nfr-tst-003/`.
- **`gradlew` es ejecutable en git** (modo `100755`): en Linux, `./gradlew` lo necesita; sin el permiso, el job falla con `Permission denied` antes de compilar. En Windows, git usa `core.fileMode=false` y no conserva el permiso por sí solo, así que `ContinuousVerificationRulesTests` lo comprueba con `git ls-files -s` y falla si no es `100755`. Para corregirlo, desde la raíz del repositorio: `git update-index --chmod=+x backend/gradlew`.
- **Ningún archivo fuente está ignorado por git:** GitHub compila solo lo que está en git. La misma clase de pruebas ejecuta `git ls-files --others --ignored --exclude-standard -- <subproyecto>/src` para cada subproyecto y falla con la lista de archivos si encuentra alguno. Las carpetas de salida de los IDE se ignoran ancladas a esta carpeta (`/out/`, `/bin/`); un `out/` sin la barra inicial ignoraría también cualquier paquete llamado `out`.
- **Bloqueo de la integración:** lo aplica un ruleset de GitHub sobre `main` que exige el check `backend`; los pasos están en el [README de la raíz](../README.md#activar-el-bloqueo-en-github).

## Problema conocido en Windows

Si la ruta de la carpeta temporal (`TEMP`) contiene espacios o un nombre corto con `~` (por ejemplo, un usuario con espacios en el nombre), Gradle falla con `Unable to establish loopback connection`. El JDK no logra crear su socket local en esa carpeta. La solución es apuntar `TEMP` y `TMP` a una carpeta sin espacios antes de ejecutar cualquier comando de Gradle. El cambio dura solo mientras la terminal esté abierta.

En PowerShell:

```powershell
New-Item -ItemType Directory -Force C:\Temp | Out-Null
$env:TEMP = "C:\Temp"; $env:TMP = $env:TEMP; .\gradlew.bat build
```

En `cmd`:

```bat
mkdir C:\Temp 2>nul
set TEMP=C:\Temp
set TMP=C:\Temp
gradlew.bat build
```
