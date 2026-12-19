# Guía senior — Hielos G&M

Explicaciones concretas de cada parte importante del proyecto, para entenderla y poder explicarla con criterio de senior. Cada tema cubre solo lo que aplica: qué es, para qué se usa, cómo funciona aquí, por qué se eligió (o por qué no la alternativa) y una frase lista para decirla, con los conceptos clave que vale la pena dominar.

Las definiciones cortas de los términos están en el [glosario técnico](GLOSARIO-TECNICO.md); esta guía no las repite, las amplía con el contexto del proyecto. Las decisiones formales viven en [ADR-001](adr/ADR-001-arquitectura-base.md) y las convenciones en [PROJECT_RULES](PROJECT_RULES.md).

Algunas partes ya están implementadas y otras solo están decididas en ADR-001. Cada tema lo indica con su **estado**.

Las listas de **Conceptos clave** son temas para profundizar por tu cuenta; los términos que se usan en el texto de la guía están definidos en el glosario.

## Índice

1. [Arquitectura](#1-arquitectura)
   - [Monolito modular](#11-monolito-modular)
   - [Clean Architecture en el backend: scaffold de Bancolombia](#12-clean-architecture-en-el-backend-scaffold-de-bancolombia)
   - [Nombres por sufijo de capa](#13-nombres-por-sufijo-de-capa)
   - [ADR y flujo SDD](#14-adr-y-flujo-sdd)
2. [Backend](#2-backend)
   - [Spring Boot con WebFlux (programación reactiva)](#21-spring-boot-con-webflux-programación-reactiva)
   - [BlockHound](#22-blockhound)
   - [Gradle y el wrapper](#23-gradle-y-el-wrapper)
   - [Contraseñas: Argon2id y logs sin secretos](#24-contraseñas-argon2id-y-logs-sin-secretos)
   - [Errores de la API: Problem Details y códigos estables](#25-errores-de-la-api-problem-details-y-códigos-estables)
   - [Administrador inicial y enlaces de contraseña](#26-administrador-inicial-y-enlaces-de-contraseña)
   - [Inicio de sesión: token opaco en cookie `HttpOnly`](#27-inicio-de-sesión-token-opaco-en-cookie-httponly)
   - [Sobre de las respuestas: `data` y `meta`](#28-sobre-de-las-respuestas-data-y-meta)
   - [Quién pide y permisos sin ciclos entre módulos](#29-quién-pide-y-permisos-sin-ciclos-entre-módulos)
   - [Sede activa y datos que no se mezclan entre sedes](#210-sede-activa-y-datos-que-no-se-mezclan-entre-sedes)
   - [Unidades de medida: preguntar a otro módulo sin ciclos](#211-unidades-de-medida-preguntar-a-otro-módulo-sin-ciclos)
3. [Datos](#3-datos)
   - [PostgreSQL](#31-postgresql)
   - [R2DBC](#32-r2dbc)
   - [Flyway](#33-flyway)
   - [Dinero exacto: `Money`](#34-dinero-exacto-money)
   - [Transacciones y concurrencia](#35-transacciones-y-concurrencia)
   - [Idempotencia](#36-idempotencia)
   - [Fechas de negocio en `America/Bogota`](#37-fechas-de-negocio-en-americabogota)
   - [Auditoría inmutable](#38-auditoría-inmutable)
4. [Frontend](#4-frontend)
   - [Angular 22 y carga diferida](#41-angular-22-y-carga-diferida)
   - [Clean Architecture en el frontend](#42-clean-architecture-en-el-frontend)
   - [Jest en lugar de Vitest](#43-jest-en-lugar-de-vitest)
   - [Versiones exactas y Node fijado](#44-versiones-exactas-y-node-fijado)
   - [Español y región `es-CO`](#45-español-y-región-es-co)
   - [Contraseñas en el navegador](#46-contraseñas-en-el-navegador)
   - [Diseño para celular y estado de conexión](#47-diseño-para-celular-y-estado-de-conexión)
   - [Atomic design en los componentes](#48-atomic-design-en-los-componentes)
   - [Ambientes del frontend al compilar](#49-ambientes-del-frontend-al-compilar)
   - [Sesión en el navegador: memoria, guards e interceptor](#410-sesión-en-el-navegador-memoria-guards-e-interceptor)
   - [Opciones según el rol: ocultar en el frontend, decidir en el backend](#411-opciones-según-el-rol-ocultar-en-el-frontend-decidir-en-el-backend)
5. [Calidad y pruebas](#5-calidad-y-pruebas)
   - [Convenciones como código en el backend: Checkstyle y ArchUnit](#51-convenciones-como-código-en-el-backend-checkstyle-y-archunit)
   - [Convenciones como código en el frontend: ESLint, cspell y Prettier](#52-convenciones-como-código-en-el-frontend-eslint-cspell-y-prettier)
   - [Pruebas primero](#53-pruebas-primero)
   - [Cobertura: 80 % mínimo y 100 % como meta](#54-cobertura-80--mínimo-y-100--como-meta)
   - [Testcontainers en lugar de H2](#55-testcontainers-en-lugar-de-h2)
   - [Pruebas de principio a fin con Playwright](#56-pruebas-de-principio-a-fin-con-playwright)
   - [Verificación automática (CI)](#57-verificación-automática-ci)
6. [Entorno local](#6-entorno-local)
   - [PostgreSQL con Docker Compose](#61-postgresql-con-docker-compose)
   - [Perfiles `dev`, `qa` y `pdn` y variables de entorno](#62-perfiles-dev-qa-y-pdn-y-variables-de-entorno)
   - [Correo por ambiente: modo `log` y `smtp`](#63-correo-por-ambiente-modo-log-y-smtp)
   - [Problema de `TEMP` en Windows](#64-problema-de-temp-en-windows)
7. [Cómo mantener esta guía](#7-cómo-mantener-esta-guía)

---

## 1. Arquitectura

### 1.1 Monolito modular

**Estado:** decidido en [ADR-001, sección 1](adr/ADR-001-arquitectura-base.md#1-topología-monolito-modular); los paquetes de módulo se crean con el primer requisito funcional.

**Qué es.** Una sola aplicación que se despliega como una unidad, pero dividida por dentro en módulos de dominio con fronteras estrictas: `sales`, `inventory`, `finance`, `access`, etc. En el backend cada módulo es un subpaquete dentro de cada capa del scaffold (`model.sales`, `usecase.sales`, `drivenadapter.r2dbc.sales`, ver [1.2](#12-clean-architecture-en-el-backend-scaffold-de-bancolombia)); en el frontend, una carpeta bajo `src/app/features/`.

**Para qué se usa.** Para tener la simplicidad de un monolito (un despliegue, una base, una transacción) sin el desorden de un monolito sin límites, donde cualquier clase usa cualquier otra.

**Cómo funciona aquí.**
- Un módulo solo puede llamar a otro a través de sus casos de uso (`usecase.<module>`) y leer las entidades que esos casos de uso devuelven. Esa es su API pública; sus gateways y adaptadores son privados ([ADR-004](adr/ADR-004-estructura-scaffold-backend.md)).
- Cada módulo es dueño de sus tablas (en un esquema de PostgreSQL propio). Otro módulo no las escribe directamente.
- Una operación que cruza módulos, como una venta que mueve inventario, caja y auditoría, se hace en una sola transacción local, llamando a los casos de uso de cada módulo.
- Una prueba de arquitectura (`ModuleBoundaryRules`) verifica estas reglas (`NFR-MNT-002`).

**Por qué no microservicios.** Una venta toca inventario, caja, cartera y auditoría, y todo debe confirmarse junto o no registrarse (`NFR-DATA-002`). Con microservicios, esa operación se reparte entre servicios y bases distintos, y hay que coordinarla con sagas y aceptar consistencia eventual. Para 10 a 30 usuarios y un equipo pequeño, ese costo no se justifica. Y como los límites ya existen dentro del monolito, separar un módulo más adelante es posible.

**Por qué no un monolito sin límites.** Es más rápido al inicio, pero con el tiempo todo depende de todo, y separar o cambiar un dominio se vuelve imposible.

> **Dilo así:** "Elegimos un monolito modular porque el negocio necesita transacciones que cruzan dominios, como una venta que mueve inventario y caja a la vez, y con microservicios eso significaría sagas y consistencia eventual. Los módulos tienen API pública y tablas propias, y una prueba de arquitectura vigila los límites; así, si algún día la escala lo justifica, podemos extraer un módulo sin reescribir el sistema."

**Conceptos clave:** *modular monolith*, *bounded context* (contexto delimitado), API pública de un módulo, consistencia fuerte frente a consistencia eventual, *saga*, costo operativo de los microservicios.

### 1.2 Clean Architecture en el backend: scaffold de Bancolombia

**Estado:** implementado desde el 2026-12-14 ([ADR-004](adr/ADR-004-estructura-scaffold-backend.md), [plan](planes/REFACTOR-backend-scaffold.md)); reemplaza los puertos y adaptadores por módulo de ADR-001, sección 2. Las reglas se verifican con Gradle y ArchUnit ([5.1](#51-convenciones-como-código-en-el-backend-checkstyle-y-archunit)).

**Qué es.** Una forma de organizar el código en capas donde las reglas del negocio están en el centro y no dependen de nada técnico: ni de Spring, ni de la base de datos, ni del formato de la API. Las dependencias siempre apuntan hacia adentro, hacia el modelo. Usamos la variante del [scaffold de Clean Architecture de Bancolombia](https://bancolombia.github.io/scaffold-clean-architecture/docs/intro): tres carpetas de primer nivel, `domain`, `infrastructure` y `applications`, cada una dividida en subproyectos de Gradle.

**Para qué se usa.** Para poder probar el negocio rápido y a fondo sin levantar base de datos ni servidor, y para que cambiar una tecnología (R2DBC, el proveedor de correo, la forma de la API) afecte solo a un subproyecto del borde.

**Cómo funciona aquí.** Siguiendo una venta de punta a punta:

1. `entrypoint.api.sales.SalesRouterRest` declara la ruta `POST /api/sales` con `RouterFunction` y se la entrega a `SalesHandler`.
2. `SalesHandler` lee el `RegisterSaleRequest`, lo convierte en un `RegisterSaleCommand` y llama a `RegisterSaleUseCase.execute`.
3. `usecase.sales.RegisterSaleUseCase` es una clase con un solo método público, `execute`: "registrar una venta". Coordina el modelo, define la transacción y usa gateways para lo externo. Es la API pública del módulo: otro módulo que necesite registrar una venta la llama igual.
4. `model.sales.gateways.repository.SaleRepository` es una interfaz: "guardar una venta". El caso de uso la usa sin saber cómo se guarda.
5. `drivenadapter.r2dbc.sales.SaleR2dbcAdapter` implementa ese gateway con R2DBC. Convierte la entidad `Sale` del modelo en una fila `SaleRow` de la base.
6. `model.sales.Sale` tiene las reglas del negocio y no importa nada de Spring.
7. En `app-service`, `UseCasesConfig` registra cada `*UseCase` como bean; los adaptadores y handlers son `@Component` normales.

Cada carpeta es un subproyecto de Gradle con sus dependencias declaradas: `usecase` solo conoce `model`, los adaptadores solo `model`, los puntos de entrada `model` y `usecase`, y solo `app-service` conoce todo. Si alguien importa R2DBC en un caso de uso, **no compila**, antes de que corra cualquier prueba.

**Lo reutilizable, en el `shared` de cada capa.** Desde [ADR-005](adr/ADR-005-errores-api-y-shared-por-capa.md#4-un-shared-por-capa), cada capa puede tener su paquete `shared` (`model.shared`, `usecase.shared`, `drivenadapter.<technology>.shared`, `entrypoint.<technology>.shared`) para piezas que sirven a todos los módulos de esa capa, como `ApiErrorHandler` en `entrypoint.api.shared`. Un `shared` sigue la dirección de las capas y nunca usa un módulo de negocio; así cualquier módulo puede usarlo sin crear ciclos. ArchUnit lo verifica.

La clave sigue siendo la **inversión de dependencias**: el caso de uso no depende del adaptador, sino de una interfaz del modelo (el gateway). Spring inyecta el adaptador concreto al arrancar. En las pruebas, se inyecta un doble.

**Por qué el scaffold y no los puertos por módulo de ADR-001.** Es la estructura que se usa en el entorno profesional del responsable, separa físicamente dominio e infraestructura en subproyectos y elimina un archivo por caso de uso (la interfaz de entrada). A cambio, el `Handler` y los otros módulos dependen de la clase concreta del caso de uso.

**Por qué no capas simples (controlador → servicio → repositorio de Spring Data).** Es más rápido de escribir, pero el negocio queda atado a Spring y a R2DBC, y probarlo a fondo exige base de datos. Tampoco usamos capas técnicas globales sin módulos de negocio, porque mezclan dominios: por eso cada capa se divide por módulo.

**El costo, dicho con honestidad.** Hay más archivos de build y más conversiones (DTO ↔ modelo ↔ fila), y hasta un caso de uso trivial pasa por router, handler, caso de uso, gateway y adaptador. Se acepta porque el sistema maneja dinero e inventario, y ahí la facilidad de prueba pesa más.

> **Dilo así:** "Usamos el scaffold de Clean Architecture de Bancolombia: `domain` con el modelo, los gateways y los casos de uso; `infrastructure` con los adaptadores de salida y los puntos de entrada; y `applications` para arrancar. Cada carpeta es un subproyecto de Gradle, así que el dominio no puede depender de la infraestructura ni aunque alguien lo intente: no compila. Dentro de cada capa, el código se divide por módulo de negocio, y entre módulos solo se llaman los casos de uso."

**Conceptos clave:** regla de dependencias, inversión de dependencias (la D de SOLID), gateway, adaptador de salida (*driven adapter*), punto de entrada (*entry point*), proyecto multimódulo de Gradle, doble de prueba, separación entre entidad de dominio, fila de base y DTO.

### 1.3 Nombres por sufijo de capa

**Estado:** implementado y verificado en el build (backend con ArchUnit, frontend con ESLint). Los nombres del backend son los de [ADR-004](adr/ADR-004-estructura-scaffold-backend.md) desde el 2026-12-14.

**Qué es.** Cada clase lleva un sufijo que dice en qué capa está: `SaleRepository`, `RegisterSaleUseCase`, `SaleR2dbcAdapter`, `SalesRouterRest`, `SalesHandler`, `RegisterSaleRequest`, `SaleRow`. La tabla completa está en [ADR-004, Nombres](adr/ADR-004-estructura-scaffold-backend.md#4-nombres).

**Para qué se usa.** Para que al leer un nombre sepas su rol sin abrir el archivo, y para que una herramienta pueda comprobar automáticamente que cada cosa está donde debe.

**Por qué `Service` solo en `gateways.service`.** "Servicio" suelto no dice nada: en muchos proyectos una clase `SaleService` termina siendo caso de uso, repositorio y utilidades a la vez. Por eso está prohibido en todas las capas, salvo en una interfaz de `model.<module>.gateways.service` ([ADR-007](adr/ADR-007-modelo-por-tipo-de-pieza.md)): ahí el paquete ya dice que es un puerto hacia otro servicio y una interfaz no puede tener lógica. Una clase con lógica sigue teniendo que decidir si es un caso de uso (`UseCase`) o un adaptador (`Adapter`).

**Gateways: `Repository` o `Service`.** Un gateway es un puerto de salida: una interfaz del modelo que el caso de uso usa sin saber cómo se hace. Si guarda y consulta en la base va en `gateways/repository` y se llama `Repository` (`SaleRepository`); si habla con otro servicio (correo, generadores, algoritmos) va en `gateways/service` y se llama `Service` (`MailSenderService`). Puede tener varios métodos (`save`, `findById`). El sufijo `Gateway` ya no se usa.

**El modelo, una carpeta por tipo de pieza.** Cada módulo del modelo se divide en `entity`, `value`, `enums`, `exception`, `gateways/repository` y `gateways/service` ([ADR-007](adr/ADR-007-modelo-por-tipo-de-pieza.md)), y cada carpeta admite un solo tipo de Java. La regla corta es: **`record` guarda datos, `class` hace trabajo**.

| Carpeta | Qué es | Tipo | Ejemplo |
|---|---|---|---|
| `entity` | Tiene `id` propio y se guarda por un repositorio | `record`, sin sufijo | `User` |
| `value` | Se identifica por su contenido, valida al crearse | `record`, sufijo `Value` | `EmailAddressValue`, `MoneyValue` |
| `value/utils` | Comprobaciones puras que comparten varios valores o entidades | `final class` sin estado, sufijo `Utils` | `HashUtils` |
| `enums` | Lista cerrada de valores | `enum` | `UserStatus` |
| `exception` | Regla de negocio rota | `class` (Java exige heredar de `Throwable`) | `IdempotencyKeyReusedException` |
| `gateways/repository`, `gateways/service` | Puertos de salida | `interface` | `UserRepository`, `MailSenderService` |

Un `record` no dice que el dato se guarde: dice que no cambia. Java genera el constructor y los métodos de lectura, y no permite cambiar sus campos; para "cambiar" una entidad se crea otra con el dato nuevo. Una `class` puede ser mutable o no según cómo se escriba, y eso depende de la disciplina de cada uno. **El caso de uso solo orquesta.** Un `UseCase` llama al modelo y a los gateways en orden, y nada más: no declara tipos internos, no valida datos (eso lo hace un objeto de valor al crearse, como `PersonNameValue` o `PublicUrlValue`) y no arma textos (el correo lo arma `MailMessageValue.createPasswordInvitation`). Si al leer un caso de uso aparece un `if` que revisa un dato, esa regla pertenece al modelo.

Fuera del modelo, los casos de uso, adaptadores, handlers y la configuración son `class`, porque reciben dependencias y hacen el trabajo, y los datos que solo viajan (`Command`, `Result`, `Request`) son `record`.

**Casos de uso: una clase y un solo `execute`.** Un caso de uso es una sola acción del negocio y su nombre ya la dice, así que su único método público se llama `execute`: `registerSale.execute(command)` y no `registerSale.register(command)`, que repite el nombre. Hasta el 2026-12-14 cada caso de uso tenía además una interfaz `InPort`; el scaffold no la usa, y la frontera del módulo la vigila ahora la regla de API pública de `ModuleBoundaryRules`. Cada caso de uso vive en su propia carpeta, con su `Command`, `Query` y `Result` (`usecase/access/signin/`), así que una carpeta muestra un caso de uso completo; la regla `useCaseFolder` lo exige (precisión del 2026-12-17 de [ADR-004](adr/ADR-004-estructura-scaffold-backend.md)). Cuando ventas necesita reservar inventario, llama a `usecase.inventory.reservestock.ReserveStockUseCase`, nunca a `model.inventory.gateways.StockRepository` ni a su adaptador.

**`RouterRest` y `Handler` en lugar de `@RestController`.** Las rutas se declaran como datos (`route(POST("/api/sales"), handler::register)`) en una clase `@Configuration`, y el `Handler` solo atiende la solicitud. Cada módulo tiene los suyos, con el nombre del módulo delante (`SalesRouterRest`), porque dos clases llamadas `RouterRest` chocarían como beans de Spring. En la raíz de cada módulo solo quedan esas dos clases; los `Request` van en la carpeta `request` y los `Response` en `response` (`entrypoint/api/access/request/SignInRequest`), así que la raíz muestra las rutas y los DTO del contrato quedan aparte. La regla `entryPointFolders` lo exige (precisión del 2026-12-17 de [ADR-004](adr/ADR-004-estructura-scaffold-backend.md)).

**`Command`, `Query` y `Result`.** Son los datos del caso de uso, nombrados por su papel y no por cómo están hechos (todos son `record`), y viven junto al caso de uso. Un `Command` es una orden que cambia datos ("registra esta venta"); un `Query` es una pregunta que solo lee ("¿qué ventas hubo esta semana?"), y un `Result` es lo que se devuelve. La idea viene de CQRS. Con solo leer la firma se sabe si una operación escribe o solo consulta. No se llaman `Request` ni `Response`, porque esos nombres son de los DTO HTTP del `entrypoint`, que siguen el contrato OpenAPI.

> **Dilo así:** "Los sufijos son parte del contrato de la arquitectura, no una preferencia de estilo: dicen la capa de cada clase y una prueba los verifica. `Service` solo nombra un puerto hacia otro servicio, porque suelto es el nombre donde suele terminar todo lo que no se decidió dónde va. En el modelo, la carpeta dice el papel de cada pieza y el compilador garantiza que es inmutable."

**Conceptos clave:** *screaming architecture* (la estructura dice qué hace el sistema), lenguaje ubicuo, convenciones verificables.

### 1.4 ADR y flujo SDD

**Estado:** en uso; índice en [docs/adr](adr/README.md).

**Qué es.** Un ADR (*Architecture Decision Record*) es un documento corto que registra una decisión: contexto, decisión, alternativas descartadas y consecuencias. El flujo SDD (*Spec-Driven Development*) del proyecto ordena el trabajo: primero las reglas del negocio en [SPEC](SPEC.md), luego los modelos, los requisitos, los contratos OpenAPI y los ADR, y solo después el código.

**Para qué se usa.** Para que dentro de seis meses alguien pueda saber **por qué** se eligió PostgreSQL o el monolito, no solo **qué** se eligió. Sin ADR, cada persona nueva reabre las mismas discusiones.

**Cómo funciona aquí.** Un ADR aceptado no se edita para revertirlo: se escribe uno nuevo que lo reemplaza. Sí se amplía con decisiones complementarias, anotadas en su línea **Cambios** (así se agregó la sección 2 de ADR-001). Cada requisito implementado deja además un plan ejecutado en `docs/planes/`, con decisiones, pruebas y resultados reales.

> **Dilo así:** "Las decisiones de arquitectura quedan en ADR con sus alternativas y consecuencias, antes de implementar. Así el razonamiento queda versionado junto al código y no depende de la memoria de nadie."

**Conceptos clave:** ADR inmutable, trazabilidad requisito → decisión → prueba, *docs as code*.

---

## 2. Backend

### 2.1 Spring Boot con WebFlux (programación reactiva)

**Estado:** implementado (`NFR-BE-001`); probado en `BackendStartupTests`.

**Qué es.** Spring Boot es el framework que arma la aplicación Java: servidor, configuración e inyección de dependencias. WebFlux es su variante **reactiva**: en lugar de dedicar un hilo a cada solicitud mientras espera la base o la red, usa pocos hilos que nunca se bloquean. Mientras una consulta espera respuesta, el hilo atiende otra cosa. Los resultados se representan con `Mono` (cero o un valor futuro) y `Flux` (varios valores futuros), de la biblioteca Reactor.

**Para qué se usa.** Para atender muchas solicitudes concurrentes con pocos recursos, porque casi todo el tiempo de una solicitud se va esperando entrada y salida.

**Cómo funciona aquí.**
- `application.yml` fija `web-application-type: reactive`.
- `BackendStartupTests` comprueba que el contexto es reactivo, que el servidor responde (404 en una ruta inexistente), que el stack servlet (Tomcat, `DispatcherServlet`) **no** está en el classpath y que corre en Java 25.
- La consecuencia más importante: **nada en el camino de una solicitud puede bloquear**. Por eso la base usa R2DBC y no JDBC ([3.2](#32-r2dbc)), y por eso existe BlockHound ([2.2](#22-blockhound)).

**Por qué (y la objeción honesta).** El stack venía acordado en PROJECT_RULES. Con 10 a 30 usuarios, el rendimiento no exige WebFlux, y un senior debe reconocerlo. Lo que sí exige es disciplina: el modelo reactivo es más difícil de depurar y castiga cualquier llamada bloqueante. Lo compensamos con BlockHound y con `Mono` y `Flux` permitidos en puertos y casos de uso, pero no en `model`, para que el negocio siga siendo Java puro.

> **Dilo así:** "El backend es reactivo de punta a punta: WebFlux en HTTP, R2DBC en la base y Reactor entre capas. La regla es que ningún hilo de evento se bloquea, y no lo dejamos a la disciplina: BlockHound hace fallar cualquier prueba que bloquee. El modelo de dominio se mantiene sin Reactor para que el negocio sea Java puro y fácil de probar."

**Conceptos clave:** *event loop*, I/O no bloqueante, `Mono` y `Flux`, *backpressure*, `Schedulers.parallel()` frente a `Schedulers.boundedElastic()`, servlet frente a reactivo.

### 2.2 BlockHound

**Estado:** implementado (`NFR-BE-001`); probado en `BlockingCallDetectionTests`. Desde `NFR-DATA-002`, una excepción para el inicio de sesión de PostgreSQL, probada en `BlockHoundAllowancesTests`.

**Qué es.** Una herramienta que instrumenta la JVM durante las pruebas y lanza un error si un hilo no bloqueante ejecuta una llamada bloqueante (`Thread.sleep`, leer un archivo, JDBC, etc.).

**Para qué se usa.** Un bloqueo en WebFlux no da error: simplemente congela uno de los pocos hilos y la aplicación se vuelve lenta bajo carga, sin pista clara. BlockHound convierte ese problema silencioso en una prueba roja.

**Cómo funciona aquí.**
- Se instala automáticamente en **todas** las pruebas de `app-service` con `blockhound-junit-platform`, así que cualquier prueba futura de integración también lo vigila. Los subproyectos de `domain` no lo necesitan: no usan hilos de Netty.
- `applications/app-service/build.gradle.kts` agrega `-XX:+AllowRedefinitionToAddDeleteMethods`, que BlockHound necesita desde Java 13.
- `BlockingCallDetectionTests` prueba la propia herramienta, como se hace con las reglas de convenciones: un bloqueo en un hilo reactivo **debe** fallar, un flujo sin bloqueos **debe** pasar, y un bloqueo movido a `boundedElastic` (el pool pensado para eso) **debe** permitirse.
- **Una sola excepción, desde `NFR-DATA-002`:** [`ScramBlockHoundIntegration`](../backend/applications/app-service/src/test/java/co/hielosgm/ScramBlockHoundIntegration.java), registrada en `applications/app-service/src/test/resources/META-INF/services/`, permite bloquear solo dentro de `ScramFunctions.nonce`. Al abrir una conexión nueva, `r2dbc-postgresql` inicia sesión con **SCRAM-SHA-256** en un hilo de Netty, y el nonce sale de `SecureRandom`. En Linux, `SecureRandom` lee unos bytes de `/dev/urandom` con `FileInputStream.readBytes`, y BlockHound lo marca. Leer `/dev/urandom` nunca espera, así que no es un bloqueo real, y pasa una vez por conexión nueva. En Windows no se lee un archivo; por eso las pruebas pasaban en el equipo y fallaban en GitHub Actions. `BlockHoundAllowancesTests` prueba que la excepción está registrada, que dentro del nonce se permite y que la misma llamada fuera de él se sigue rechazando.

**Por qué una excepción tan estrecha.** Permitir `SecureRandom` o `FileInputStream` en general escondería bloqueos reales de nuestro código; permitir solo el método de la biblioteca que lo necesita mantiene la red de seguridad. Desactivar BlockHound no es una opción.

**Riesgo conocido.** La versión 1.0.19 funciona en Java 25 con avisos de opciones obsoletas y podría romperse en un JDK futuro. Si `r2dbc-postgresql` cambia de biblioteca SCRAM o de método, la excepción deja de aplicar y las pruebas en Linux vuelven a fallar con el nombre de la llamada nueva.

> **Dilo así:** "En un backend reactivo, un bloqueo no falla: degrada el rendimiento en silencio. Por eso BlockHound corre en todas las pruebas y convierte cualquier llamada bloqueante en un fallo, y tenemos pruebas que demuestran que lo detecta."

**Conceptos clave:** instrumentación de bytecode, hilo no bloqueante, `boundedElastic`, *fail fast*, lista de permitidos mínima, diferencias entre sistemas operativos (por eso la verificación automática corre en Linux).

### 2.3 Gradle y el wrapper

**Estado:** implementado.

**Qué es.** Gradle es la herramienta que compila, descarga dependencias, corre las pruebas y empaqueta el backend. El **wrapper** (`gradlew`, `gradlew.bat` y `gradle/wrapper/`) es un script versionado en el repo que descarga la versión exacta de Gradle (9.9.3) y verifica su suma SHA-256.

**Para qué se usa.** Para que cualquier persona compile y pruebe todo con un solo comando, `./gradlew build`, sin instalar Gradle y con la misma versión que el resto del equipo.

**Cómo funciona aquí.**
- Script en Kotlin DSL (`build.gradle.kts`), elegido por el tipado y el autocompletado en el IDE.
- **Multimódulo** desde el 2026-12-14 ([ADR-004](adr/ADR-004-estructura-scaffold-backend.md)): `settings.gradle.kts` incluye un subproyecto por carpeta del scaffold (`:model`, `:usecase`, `:r2dbc-postgresql`, `:request-fingerprint`, `:password-hasher`, `:reactive-web`, `:app-service`). El `build.gradle.kts` de la raíz aplica a todos Java 25, Checkstyle, JaCoCo y las versiones del BOM de Spring Boot; cada subproyecto declara solo sus dependencias. Las pruebas corren con `backend/` como carpeta de trabajo, así que las rutas relativas son las mismas en todos.
- La cobertura se mide con un **reporte agregado** (`jacoco-report-aggregation`) en `app-service`, que depende de todos los demás: el 80 % se calcula sobre el código de todo el backend junto.
- La *toolchain* fija Java 25.
- `build` no solo compila: corre Checkstyle (`maxWarnings = 0`), todas las pruebas, BlockHound y ArchUnit. Si algo falla, el build falla.
- Checkstyle trae su propio binding de SLF4J que choca con Logback de Spring Boot; por eso se excluye `slf4j-simple` en la dependencia de pruebas.

> **Dilo así:** "Un solo comando, `./gradlew build`, compila y ejecuta todas las verificaciones: estilo, arquitectura, bloqueos y pruebas. El wrapper con suma verificada garantiza que todos usamos exactamente la misma versión de Gradle, en local y en CI."

**Conceptos clave:** build reproducible, wrapper, *toolchain*, *quality gate*, conflicto de dependencias transitivas, proyecto multimódulo, BOM, reporte de cobertura agregado.

---

### 2.4 Contraseñas: Argon2id y logs sin secretos

**Estado:** implementado en el backend (`NFR-SEC-001`, [ADR-003](adr/ADR-003-almacenamiento-contrasenas.md)): [`RawPasswordValue`](../backend/domain/model/src/main/java/co/hielosgm/model/access/value/RawPasswordValue.java), [`PasswordHasherService`](../backend/domain/model/src/main/java/co/hielosgm/model/access/gateways/service/PasswordHasherService.java), [`Argon2PasswordHasherAdapter`](../backend/infrastructure/driven-adapters/password-hasher/src/main/java/co/hielosgm/drivenadapter/argon2/access/Argon2PasswordHasherAdapter.java) (subproyecto `:password-hasher`), [`SensitiveDataMaskingConverter`](../backend/applications/app-service/src/main/java/co/hielosgm/config/SensitiveDataMaskingConverter.java) y `logback-spring.xml`. Lo prueban `RawPasswordValueTests`, `Argon2PasswordHasherAdapterTests`, `SensitiveDataMaskingConverterTests` y `SensitiveDataLoggingTests` ([plan](planes/NFR-SEC-001-backend.md)). La tabla `access.users` llegó con `FR-ACC-009` ([2.6](#26-administrador-inicial-y-enlaces-de-contraseña)), con `password_hash` vacío hasta que el usuario cree su contraseña. La parte del navegador está en [4.6](#46-contraseñas-en-el-navegador).

**Qué es.** Un [hash de contraseña](GLOSARIO-TECNICO.md) es el resultado de una función de un solo sentido, lenta a propósito y con [sal](GLOSARIO-TECNICO.md). Se guarda el hash y nunca la contraseña: al iniciar sesión, se calcula de nuevo con la contraseña escrita y se compara. A diferencia de cifrar, no hay llave que permita volver atrás.

**Para qué se usa.** Si alguien roba la base de datos o una copia, no obtiene las contraseñas. Y como muchas personas repiten contraseña, eso protege también sus otras cuentas.

**Cómo funciona aquí.**
- **Argon2id** con los mínimos de OWASP: 19 MiB de memoria, 2 iteraciones, 1 hilo, sal de 16 bytes y hash de 32. El resultado se ve así: `$argon2id$v=19$m=19456,t=2,p=1$<sal>$<hash>`. Como guarda sus parámetros, se pueden subir mañana y los hashes viejos se siguen comprobando.
- Los casos de uso usan el gateway `PasswordHasherService` (`hash` y `matches`); solo el adaptador conoce Argon2 (`Argon2PasswordEncoder` de Spring Security Crypto con BouncyCastle).
- El cálculo corre en `Schedulers.boundedElastic()`. Se comprobó quitándolo: BlockHound falla con `FileInputStream#readBytes`, porque la sal sale de `SecureRandom`, que lee la fuente de aleatoriedad del sistema. Además, cada cálculo toma de 30 a 130 ms de CPU (medido en las pruebas, ya en caliente), que en el event loop frenarían a todos los usuarios.
- Un hash ausente, dañado o de otro algoritmo (por ejemplo, bcrypt) devuelve `false`, nunca un error.
- **Logs:** la contraseña viaja como `RawPasswordValue`, cuyo `toString()` es `***`, así que un `record` que la contenga se imprime enmascarado. Como red de seguridad, `logback-spring.xml` cambia el conversor de `%m` por `SensitiveDataMaskingConverter`, que oculta el valor de cualquier campo cuyo nombre contiene "password" (`password=…`, `newPassword: …`, `"password":"…"`).

**Por qué Argon2id y no bcrypt.** bcrypt sigue siendo aceptable, pero solo usa los primeros 72 bytes y no exige memoria; una tarjeta gráfica prueba muchos más intentos por segundo. Argon2id obliga a cada intento a reservar 19 MiB, lo que encarece el ataque en paralelo. SHA-256 no sirve aunque lleve sal: es rápido a propósito.

**Por qué no Spring Security completo.** Hoy solo hace falta el codificador. El inicio de sesión, la sesión y los filtros web se deciden en el ADR de autenticación y sesión; traer toda la configuración ahora activaría una seguridad por defecto que nadie decidió.

> **Dilo así:** "Guardamos solo hashes Argon2id con los parámetros de OWASP, y cada hash lleva su sal y sus parámetros, así que podemos endurecerlos sin pedir contraseñas nuevas. El cálculo va en `boundedElastic` para no bloquear el event loop. La contraseña viaja en un objeto que se imprime como `***`, y el log tiene un filtro de respaldo que oculta cualquier campo `password`."

**Conceptos clave:** hash frente a cifrado, sal, función de derivación con costo de memoria (*memory-hard*), ataque por diccionario y con GPU, formato PHC del hash, rehash al subir parámetros, enmascaramiento en logs, defensa en profundidad.

### 2.5 Errores de la API: Problem Details y códigos estables

**Estado:** implementado en el backend (`NFR-UX-001`, [ADR-005](adr/ADR-005-errores-api-y-shared-por-capa.md), [plan](planes/NFR-UX-001-backend.md)): [`ErrorCode`](../backend/domain/model/src/main/java/co/hielosgm/model/shared/enums/ErrorCode.java), [`BusinessRuleException`](../backend/domain/model/src/main/java/co/hielosgm/model/shared/exception/BusinessRuleException.java) y [`ApiErrorHandler`](../backend/infrastructure/entry-points/reactive-web/src/main/java/co/hielosgm/entrypoint/api/shared/ApiErrorHandler.java), con los esquemas `Problem` y `ErrorCode` del contrato [OpenAPI](openapi/hielos-gm.yaml). Lo prueban `ErrorCodeTests`, `BusinessRuleExceptionTests`, `IdempotencyKeyReusedExceptionTests`, `ApiErrorHandlerTests` y `ApiErrorTests`. Implementado en el frontend: [`ApiError`](../frontend/src/app/shared/model/api-error.model.ts), [`ApiErrorCode`](../frontend/src/app/shared/model/api-error-code.model.ts), [`ApiErrorDto`](../frontend/src/app/shared/interfaces/api-error.dto.ts) y [`apiErrorInterceptor`](../frontend/src/app/core/interceptors/api-error.interceptor.ts), probados en sus `*.spec.ts`, `app.config.spec.ts` y `src/checks/contracts/api-error-contract.spec.ts` ([plan](planes/NFR-UX-001-frontend.md)).

**Qué es.** Una forma única de responder los errores: [Problem Details](GLOSARIO-TECNICO.md) (RFC 9457) con `title` y `detail` en español y un [código de error estable](GLOSARIO-TECNICO.md) en `code`, por ejemplo `IDEMPOTENCY_KEY_REUSED`.

**Para qué se usa.** Para que la interfaz decida qué hacer según un código que no cambia, en lugar de leer textos o adivinar por el estado HTTP, y muestre el texto en español que escribió el backend. Dos errores 409 pueden pedir cosas distintas al usuario: "otra persona cambió el registro, vuelve a cargarlo" no es lo mismo que "este guardado ya se usó con otros datos".

**Cómo funciona aquí.**
- El dominio dice **qué regla se rompió**: cada regla que el usuario puede romper es una subclase de `BusinessRuleException` con su `ErrorCode`, solo Java, sin HTTP. `IdempotencyKeyReusedException` es la primera.
- El punto de entrada dice **cómo se responde**: `ApiErrorHandler`, un `WebExceptionHandler` con orden -2 (antes que el de Spring Boot), tiene la tabla código → estado HTTP → textos en español. Traduce también lo que no es del dominio: `ServerWebInputException` y otros 4xx de WebFlux a `INVALID_REQUEST`, una ruta inexistente a `RESOURCE_NOT_FOUND` y `OptimisticLockingFailureException` a `CONCURRENT_MODIFICATION`.
- Todo lo demás es `INTERNAL_ERROR` (500): el detalle va al log con su traza y la respuesta solo dice "Ocurrió un error inesperado". Un evento de auditoría inválido cae aquí a propósito: lo arma el código, así que el usuario no puede corregirlo.
- El mensaje de la excepción **nunca** viaja en la respuesta. Así no se filtran nombres de tablas, claves ni datos de la solicitud, y el mensaje técnico puede seguir en inglés.
- En el frontend, `apiErrorInterceptor` convierte cada respuesta de error en un `ApiError` con el `code` y el `detail` del backend como mensaje: el backend es el único dueño del texto (decisión del responsable, 2026-12-14). El código solo sirve para decidir qué hacer, por ejemplo ofrecer recargar ante `CONCURRENT_MODIFICATION`. El frontend escribe su propio texto solo sin una respuesta útil: sin conexión es `NETWORK_ERROR` ("no se pudo confirmar el guardado"), y una respuesta que no es Problem Details o un `detail` vacío usan el texto genérico. Las pantallas solo ven `ApiError.message`.
- `ErrorCodeTests` compara el enum con el esquema `ErrorCode` de OpenAPI (y `api-error-contract.spec.ts` hace lo mismo en el frontend), y `ApiErrorHandlerTests` exige un estado y textos en español para cada código: un código nuevo a medias no pasa el build.

**Por qué un `WebExceptionHandler` y no `@ControllerAdvice`.** `@ControllerAdvice` solo atiende a controladores anotados. Aquí las rutas son funcionales (`RouterRest`) y hay errores que ocurren antes de llegar a un `Handler`, como una ruta inexistente; el `WebExceptionHandler` los ve todos.

**Por qué el estado HTTP no está en `ErrorCode`.** El dominio no debe saber que existe HTTP. Si mañana el mismo caso de uso se llama desde una cola de mensajes, el código sigue sirviendo y el estado no aplica.

> **Dilo así:** "Todos los errores salen como Problem Details con un código estable en inglés para la lógica y un texto en español que el frontend muestra tal cual; un solo dueño del texto evita que diverjan. El dominio solo dice qué regla se rompió; el borde HTTP decide el estado y el texto. Nunca devolvemos el mensaje interno de una excepción, y una prueba compara los códigos del backend con los del contrato OpenAPI."

**Conceptos clave:** RFC 9457, códigos de error frente a mensajes, separación entre dominio y transporte, `WebExceptionHandler`, no filtrar información en errores (OWASP), contrato de errores en OpenAPI.

### 2.6 Administrador inicial y enlaces de contraseña

**Estado:** implementado en el backend (`FR-ACC-009`, [ADR-006](adr/ADR-006-administrador-inicial-y-enlaces.md), [plan](planes/FR-ACC-009-backend.md)): [`InitialAdministratorRunner`](../backend/applications/app-service/src/main/java/co/hielosgm/config/InitialAdministratorRunner.java), [`ProvisionInitialAdministratorUseCase`](../backend/domain/usecase/src/main/java/co/hielosgm/usecase/access/provisioninitialadministrator/ProvisionInitialAdministratorUseCase.java), [`User`](../backend/domain/model/src/main/java/co/hielosgm/model/access/entity/User.java), [`PasswordResetToken`](../backend/domain/model/src/main/java/co/hielosgm/model/access/entity/PasswordResetToken.java), [`SecureRandomPasswordTokenAdapter`](../backend/infrastructure/driven-adapters/password-token/src/main/java/co/hielosgm/drivenadapter/securerandom/access/SecureRandomPasswordTokenAdapter.java) y las migraciones `V3__create_organization.sql` y `V4__create_access.sql`. Lo prueban las pruebas del modelo, `ProvisionInitialAdministratorUseCaseTests` e `InitialAdministratorTests`. El consumo del enlace y la recuperación llegaron con `FR-ACC-002` ([plan](planes/FR-ACC-002-backend.md)): [`ResetPasswordUseCase`](../backend/domain/usecase/src/main/java/co/hielosgm/usecase/access/resetpassword/ResetPasswordUseCase.java), [`RequestPasswordRecoveryUseCase`](../backend/domain/usecase/src/main/java/co/hielosgm/usecase/access/requestpasswordrecovery/RequestPasswordRecoveryUseCase.java), [`NewPasswordValue`](../backend/domain/model/src/main/java/co/hielosgm/model/access/value/NewPasswordValue.java), [`AccessRouterRest`](../backend/infrastructure/entry-points/reactive-web/src/main/java/co/hielosgm/entrypoint/api/access/AccessRouterRest.java) y [`AccessHandler`](../backend/infrastructure/entry-points/reactive-web/src/main/java/co/hielosgm/entrypoint/api/access/AccessHandler.java), las primeras rutas HTTP reales del backend. Lo prueban `ResetPasswordUseCaseTests`, `RequestPasswordRecoveryUseCaseTests`, `AccessHandlerTests` y `PasswordResetTests`. Las pantallas llegaron con el frontend de `FR-ACC-002` y `FR-ACC-009` ([plan](planes/FR-ACC-002-frontend.md)): [`ResetPasswordPage`](../frontend/src/app/features/access/pages/reset-password/reset-password.page.ts) para `/auth/create-password` y `/auth/reset-password`, y [`ForgotPasswordPage`](../frontend/src/app/features/access/pages/forgot-password/forgot-password.page.ts) para `/auth/forgot-password`, dentro de `AuthLayout`. Lo prueban sus `*.spec.ts` y `e2e/password-reset.e2e.ts`.

**Qué es.** La [provisión del administrador inicial](GLOSARIO-TECNICO.md): cuando la aplicación arranca sobre una base sin administrador, crea la organización, el usuario Administrador **sin contraseña**, su rol y un enlace para que él mismo cree la contraseña, y se lo envía por correo.

**Cómo funciona aquí.**
- Un [`ApplicationRunner`](GLOSARIO-TECNICO.md) corre una vez al arrancar, antes de atender solicitudes, y espera el caso de uso. Si ya hay un administrador, no hace nada: arrancar mil veces da lo mismo que arrancar una (idempotente).
- Todo va en una transacción y el correo se envía al final. Si el correo falla, no queda ni el usuario ni el enlace: no hay administradores a medias.
- El usuario queda `PENDING_PASSWORD`, sin hash, y `User.canSignIn()` responde falso. Una restricción `CHECK` de la tabla impide un usuario `ACTIVE` sin hash, aunque alguien lo intente directo en la base.
- El enlace lleva un [token](GLOSARIO-TECNICO.md) de 256 bits de `SecureRandom` en [Base64 para URL](GLOSARIO-TECNICO.md). La base guarda solo su SHA-256, con vencimiento a los 30 minutos. `PasswordLinkTokenValue` se imprime como `***`.
- La auditoría registra la provisión con el [actor de sistema](GLOSARIO-TECNICO.md), porque nadie ha iniciado sesión todavía, y sin el correo ni el token.
- **Usar el enlace (`FR-ACC-002`).** `POST /auth/password-reset` calcula el SHA-256 del token recibido, busca el enlace y le pide a `PasswordResetToken.markUsedIfStillValid(now)` que diga si sirve: usado da `PASSWORD_LINK_INVALID` y vencido `PASSWORD_LINK_EXPIRED`. Luego `NewPasswordValue` aplica la [política de contraseñas](GLOSARIO-TECNICO.md) antes de escribir nada, así que una contraseña débil no gasta el enlace.
- **Un solo uso, también con dos clics a la vez.** El enlace se marca con una [actualización condicional](GLOSARIO-TECNICO.md) (`UPDATE ... WHERE used_at IS NULL`). Si dos solicitudes llegan juntas, PostgreSQL hace esperar a la segunda y, cuando la primera confirma, la condición ya no se cumple: la segunda no cambia nada y responde `PASSWORD_LINK_INVALID`.
- **Recuperación.** `POST /auth/password-recovery` responde 202 siempre, para evitar la [enumeración de usuarios](GLOSARIO-TECNICO.md). Si el correo tiene cuenta, [revoca](GLOSARIO-TECNICO.md) sus enlaces sin usar y envía uno nuevo a `/auth/reset-password`. El administrador con el primer enlace vencido usa este mismo camino.
- **En la pantalla.** [`NewPassword`](../frontend/src/app/features/access/shared/model/new-password.model.ts) repite las reglas de `NewPasswordValue` (contando [puntos de código](GLOSARIO-TECNICO.md), como Java) y la lista se marca mientras se escribe. Guardar espera todas las reglas, la confirmación igual y conexión. Un enlace usado o vencido muestra el mensaje del backend y ofrece pedir uno nuevo; una falla de red conserva lo escrito.
- La auditoría registra `access.reset-password` solo cuando el usuario pasa de `PENDING_PASSWORD` a `ACTIVE`: la contraseña nunca se audita y en un cambio de contraseña no cambia ningún otro campo.

**Por qué al arrancar y no con un endpoint o una migración.** Un endpoint de instalación es una puerta sin autenticación que hay que cerrar después. Una migración SQL no puede enviar correos ni leer el correo del administrador sin dejarlo en el repositorio. Al arrancar no se expone nada y el flujo es el mismo en `dev`, `qa` y `pdn`.

**Por qué SHA-256 y no Argon2id para el token.** Argon2id es lento a propósito porque las personas eligen contraseñas adivinables. Un token de 256 bits aleatorios no se puede adivinar ni probando todas las combinaciones, así que un hash rápido basta: quien robe la base no puede usar los enlaces, y comprobarlo no gasta CPU.

**Por qué 202 aunque el correo no exista.** Si la respuesta dijera "ese correo no tiene cuenta", cualquiera podría probar correos y saber quién trabaja en el negocio. La persona legítima no pierde nada: si escribió bien su correo, el enlace le llega.

**Por qué una actualización condicional y no leer y luego escribir.** Leer "no está usado" y después escribir deja una ventana en la que dos solicitudes leen lo mismo. La condición en el `UPDATE` hace la comprobación y el cambio en un solo paso dentro de la base, sin bloquear toda la tabla.

**Por qué es la única excepción a "no bloquear".** Esperar un flujo (`block`) en el hilo del servidor detiene a todos los usuarios. El `ApplicationRunner` corre en el hilo principal, una sola vez y antes de que haya usuarios; `TransactionRules` solo lo permite ahí.

> **Dilo así:** "La instalación crea el administrador sin contraseña y le envía un enlace de un solo uso: así nadie más conoce su contraseña, ni siquiera quien instala. Todo es una transacción idempotente al arrancar, el enlace se guarda como SHA-256 porque es un secreto aleatorio, y la base impide un usuario activo sin contraseña. El enlace se consume con un `UPDATE` condicional, así que sirve una vez aunque lleguen dos clics juntos, y 'Olvidé mi contraseña' responde igual exista o no el correo."

**Conceptos clave:** provisión idempotente, *fail fast* al arrancar, secretos de un solo uso, hash rápido frente a hash lento, mínimo privilegio en el arranque (sin endpoint de instalación), actor de sistema en la auditoría, actualización condicional, enumeración de usuarios (OWASP), revocación de enlaces, política de contraseñas.

### 2.7 Inicio de sesión: token opaco en cookie `HttpOnly`

**Estado:** implementado en el backend (`FR-ACC-001`, [ADR-009](adr/ADR-009-autenticacion-y-sesion.md), [plan](planes/FR-ACC-001-backend.md)): [`SignInUseCase`](../backend/domain/usecase/src/main/java/co/hielosgm/usecase/access/signin/SignInUseCase.java), [`Session`](../backend/domain/model/src/main/java/co/hielosgm/model/access/entity/Session.java), [`SessionTokenValue`](../backend/domain/model/src/main/java/co/hielosgm/model/access/value/SessionTokenValue.java), [`SecureRandomSessionTokenAdapter`](../backend/infrastructure/driven-adapters/password-token/src/main/java/co/hielosgm/drivenadapter/securerandom/access/SecureRandomSessionTokenAdapter.java), [`SessionR2dbcAdapter`](../backend/infrastructure/driven-adapters/r2dbc-postgresql/src/main/java/co/hielosgm/drivenadapter/r2dbc/access/SessionR2dbcAdapter.java), la ruta `POST /api/v1/auth/login` de [`AccessHandler`](../backend/infrastructure/entry-points/reactive-web/src/main/java/co/hielosgm/entrypoint/api/access/AccessHandler.java) y la migración `V5__create_session.sql`. Lo prueban `SessionTests`, `SignInUseCaseTests`, `SecureRandomSessionTokenAdapterTests`, `AccessHandlerTests` y `SignInTests`. En el frontend, la pantalla `/auth/login` ([`SignInPage`](../frontend/src/app/features/access/pages/sign-in/sign-in.page.ts), con [`SessionsHttpService`](../frontend/src/app/features/access/pages/sign-in/services/sessions-http.service.ts), `SignInUseCase` y `SignInPresenter`; [plan](planes/FR-ACC-001-frontend.md)), probada por sus `*.spec.ts` y `e2e/sign-in.e2e.ts`. La sesión en cada solicitud y el cierre están implementados en el backend (`FR-ACC-003`, [plan](planes/FR-ACC-003-backend.md)): [`SessionWebFilter`](../backend/infrastructure/entry-points/reactive-web/src/main/java/co/hielosgm/entrypoint/api/access/SessionWebFilter.java), [`FindCurrentSessionUseCase`](../backend/domain/usecase/src/main/java/co/hielosgm/usecase/access/findcurrentsession/FindCurrentSessionUseCase.java), [`SignOutUseCase`](../backend/domain/usecase/src/main/java/co/hielosgm/usecase/access/signout/SignOutUseCase.java), `Session.isActiveAt`, las rutas `GET /api/v1/auth/session` y `POST /api/v1/auth/logout` y el cierre de sesiones en `ResetPasswordUseCase`; los prueban `SessionWebFilterTests`, `FindCurrentSessionUseCaseTests`, `SignOutUseCaseTests`, `AccessHandlerTests` y `SessionLifecycleTests`. En el frontend, la sesión se mantiene al recargar y se cierra desde el encabezado (`FR-ACC-003`, [tema 4.10](#410-sesión-en-el-navegador-memoria-guards-e-interceptor)).

**Qué es.** Una [sesión](GLOSARIO-TECNICO.md) identificada por un [token opaco](GLOSARIO-TECNICO.md): 256 bits aleatorios sin datos adentro, que el navegador guarda en una cookie y el servidor busca en la base.

**Cómo funciona aquí.**
- `POST /auth/login` busca al usuario por correo y compara la contraseña con su hash Argon2id. Si coincide y `User.canSignIn()` es verdadero, genera el token, guarda en `access.session` solo su SHA-256 con `expires_at` a las 24 horas, y responde 200 con el usuario, sus roles activos y el vencimiento.
- El token va solo en la cookie `HGM_SESSION`, con los [atributos](GLOSARIO-TECNICO.md) `HttpOnly`, `Secure`, `SameSite=Strict` y `Path=/api`. El cuerpo nunca lo trae, así que el JavaScript del frontend no puede leerlo ni guardarlo.
- Correo sin cuenta, contraseña incorrecta o usuario que no puede entrar: el mismo 401 `INVALID_CREDENTIALS`. Sin cuenta, igual se calcula un Argon2id contra un hash fijo, para que el [ataque de tiempo](GLOSARIO-TECNICO.md) tampoco revele el correo ([enumeración de usuarios](GLOSARIO-TECNICO.md)).
- Una contraseña de más de 128 caracteres se rechaza sin calcular el hash: ninguna guardada es tan larga, y así nadie gasta CPU del servidor con textos enormes.
- Cada ingreso abre su propia sesión: el usuario puede entrar desde el celular y el computador a la vez.
- En cada solicitud a la API, el [filtro web](GLOSARIO-TECNICO.md) `SessionWebFilter` lee la cookie, busca la sesión por el SHA-256 del token y la acepta solo si está abierta, no cumplió 24 horas y su usuario puede iniciar sesión. Si no, responde 401 `SESSION_INVALID` antes de llegar a la ruta; si sí, la deja en los atributos de la solicitud. Las rutas de ingreso, cierre y contraseña son las únicas públicas: el resto se [deniega por defecto](GLOSARIO-TECNICO.md).
- `GET /auth/session` devuelve lo mismo que el ingreso, para que el frontend sepa quién entró después de recargar sin leer la cookie. `POST /auth/logout` [revoca la sesión](GLOSARIO-TECNICO.md) y borra la cookie, y responde 204 siempre, haya o no sesión. Restablecer la contraseña revoca todas las sesiones abiertas del usuario.
- En el frontend, la pantalla de ingreso solo revisa la forma del correo y que la contraseña no esté vacía; no aplica las reglas de una contraseña nueva, porque el backend responde igual a cualquier causa. Un rechazo conserva el correo y borra la contraseña. Al entrar abre `/`, y el navegador envía la cookie solo, porque la API y la aplicación comparten origen: el JavaScript no la toca.

**Por qué token opaco y no [JWT](GLOSARIO-TECNICO.md).** `FR-ACC-003` pide que al cerrar sesión el token deje de servir, y `FR-ACC-004` que un usuario inhabilitado no use sesiones abiertas. Un JWT sigue siendo válido hasta que vence; para revocarlo habría que consultar una lista en la base, que es justo lo que JWT promete evitar, o sumar un [token de refresco](GLOSARIO-TECNICO.md). Con el token opaco, revocar es llenar `revoked_at` y actúa en la siguiente solicitud. JWT brilla cuando muchos servicios validan sin un servidor central; este es un monolito con una sola base.

**Por qué un filtro que niega por defecto y no revisar la sesión en cada ruta.** Si cada ruta tuviera que pedir la sesión, bastaría olvidarla en una para dejarla abierta. El filtro actúa antes de todas y solo deja pasar una lista corta y visible de rutas públicas; los permisos por ruta llegan después, con `FR-ACC-007`, sobre una sesión que ya está garantizada.

**Por qué no se renueva la sesión.** SPEC pide al menos 24 horas, y 24 horas fijas lo cumplen. Renovar al usar obligaría a escribir en la base en cada solicitud y dejaría sesiones vivas sin límite mientras alguien las use; si el negocio lo pide, es un cambio pequeño en el caso de uso.

**Por qué cerrar sesión siempre responde 204.** Cerrar sesión es idempotente: si la cookie ya no sirve, el resultado que el usuario quiere ya se cumple. Fallar no le daría nada útil y diría si el token existía.

**Por qué cookie `HttpOnly` y no `localStorage`.** Lo que está en `localStorage` lo lee cualquier script de la página, incluido uno inyectado. La cookie `HttpOnly` la envía el navegador solo y ningún script la ve. Con `SameSite=Strict` y un solo origen, otra página no puede usarla ([CSRF](GLOSARIO-TECNICO.md)).

**Por qué SHA-256 para el token.** Es el mismo razonamiento de los enlaces de contraseña: un secreto aleatorio de 256 bits no se adivina probando, así que basta un hash rápido. Quien copie la base solo tiene hashes que no sirven como cookie.

> **Dilo así:** "Al iniciar sesión generamos un token aleatorio de 256 bits, lo mandamos en una cookie HttpOnly, Secure y SameSite=Strict, y guardamos solo su SHA-256 con 24 horas de vigencia. No usamos JWT porque necesitamos revocar al instante al cerrar sesión o inhabilitar a alguien, y en un monolito buscar la sesión por índice cuesta casi nada. Un filtro de WebFlux exige la sesión en toda la API salvo ingreso, cierre y contraseña, así que negamos por defecto. Un rechazo es siempre el mismo 401, con el mismo tiempo, para no revelar qué correos tienen cuenta."

**Conceptos clave:** token opaco frente a JWT, revocación inmediata, cookie `HttpOnly`/`Secure`/`SameSite`, CSRF, enumeración de usuarios, ataque de tiempo, hash rápido para secretos aleatorios, sesión con vencimiento, filtro web, denegar por defecto, cierre idempotente.

---

### 2.8 Sobre de las respuestas: `data` y `meta`

**Estado:** decidido en [ADR-010](adr/ADR-010-sobre-de-respuesta.md) e implementado ([plan](planes/FR-ACC-001-backend.md)): [`ApiResponse`](../backend/infrastructure/entry-points/reactive-web/src/main/java/co/hielosgm/entrypoint/api/shared/ApiResponse.java) en el backend, con `POST /auth/login` como primera ruta, y [`ApiResponse<T>` y `unwrapData()`](../frontend/src/app/core/http/api-response.ts) en el frontend. Lo prueban `ApiResponseTests`, `AccessHandlerTests`, `SignInTests` y `api-response.spec.ts`.

**Qué es.** Toda respuesta exitosa con cuerpo llega dentro de un objeto con la llave `data`. Es el [sobre de respuesta](GLOSARIO-TECNICO.md): `{ "data": { … } }` para un recurso y `{ "data": [ … ] }` para una colección. Una colección paginada agrega `meta` con la página y el total.

**Cómo funciona aquí.**
- En el backend, cada `Handler` responde `ApiResponse.of(<Response>)`. Los `*Response` de cada módulo no saben del sobre.
- En el frontend, cada `*-http.service.ts` aplica `unwrapData()` antes de su mapper, así que los mappers, los casos de uso y las pantallas trabajan con el recurso, no con el sobre.
- Los errores siguen siendo Problem Details sin sobre ([2.5](#25-errores-de-la-api-problem-details-y-códigos-estables)), y un 202 o un 204 siguen sin cuerpo.

**Por qué un sobre.** Deja un lugar fijo para lo que no es el recurso, como la paginación, sin cambiar el contrato de quien ya lee `data`. Decidirlo con el primer endpoint con cuerpo evita tener que cambiar todos después.

**Por qué `data` tiene la forma del recurso.** Si `data` fuera siempre un arreglo, cada recurso se leería con `data[0]`, y el tipo dejaría de decir si la ruta devuelve uno o varios. El servicio ya sabe qué espera: `ApiResponse<SignInDto>` o `ApiResponse<SaleDto[]>`.

**Por qué sin `success`, `status` ni `api`.** Repiten el código HTTP y la ruta `/api/v1`. Dos datos que dicen lo mismo terminan contradiciéndose, y el cliente no sabría a cuál creer.

> **Dilo así:** "Las respuestas exitosas vienen en un sobre con `data`, que es un objeto o un arreglo según la ruta, y `meta` cuando hay paginación. Los errores siguen el estándar Problem Details sin sobre, y no repetimos en el cuerpo lo que ya dice HTTP."

**Conceptos clave:** sobre de respuesta, `data` y `meta`, paginación, Problem Details, no duplicar el código de estado.

### 2.9 Quién pide y permisos sin ciclos entre módulos

**Estado:** implementado en el backend (`FR-ORG-003`, [ADR-009, sección 7](adr/ADR-009-autenticacion-y-sesion.md#7-quién-pide-en-cada-solicitud-fr-org-003), [plan](planes/FR-ORG-003-backend.md)): [`RequesterValue`](../backend/domain/model/src/main/java/co/hielosgm/model/shared/value/RequesterValue.java), [`AccessDeniedException`](../backend/domain/model/src/main/java/co/hielosgm/model/shared/exception/AccessDeniedException.java), [`Requesters`](../backend/infrastructure/entry-points/reactive-web/src/main/java/co/hielosgm/entrypoint/api/shared/Requesters.java), el cambio de [`SessionWebFilter`](../backend/infrastructure/entry-points/reactive-web/src/main/java/co/hielosgm/entrypoint/api/access/SessionWebFilter.java) y su primer uso, las sedes de [`OrganizationHandler`](../backend/infrastructure/entry-points/reactive-web/src/main/java/co/hielosgm/entrypoint/api/organization/OrganizationHandler.java). Lo prueban `RequesterValueTests`, `RequestersTests`, `SessionWebFilterTests`, `OrganizationHandlerTests`, los `*SiteUseCaseTests` y `SiteManagementTests`.

**Qué es.** El [solicitante](GLOSARIO-TECNICO.md) es quién hace una solicitud: su usuario, su organización y sus roles. Es un dato neutro que cualquier módulo puede leer para decidir qué se permite, sin conocer cómo funciona la sesión.

**Cómo funciona aquí.**
- `SessionWebFilter` ya buscaba la sesión en cada solicitud. Ahora, además, crea un `RequesterValue` con los roles de la sesión, sin interpretarlos, y lo guarda en los [atributos de la solicitud](GLOSARIO-TECNICO.md), que viven solo mientras dura esa solicitud.
- El handler de cualquier módulo lo lee con `Requesters.require(request.exchange())` y lo pone en el comando del caso de uso.
- El caso de uso decide qué rol necesita: declara `REQUIRED_ROLE` (en las sedes, `ADMINISTRATOR`) y `requester.requireOrganizationRole(REQUIRED_ROLE)` lanza `AccessDeniedException` y la API responde [403](GLOSARIO-TECNICO.md) `ACCESS_DENIED`. El permiso se revisa antes que los datos, así que quien no tiene permiso no aprende nada de la sede ni del nombre.
- La organización de la idempotencia y el actor de la auditoría también salen del solicitante: el cliente nunca los envía.

**Por qué no leer la sesión de `access` desde otro módulo.** Era lo más directo: `SessionWebFilter.currentSession(...)` ya trae el usuario y sus roles. Pero `access` usa a `organization` para crear la organización al instalar, así que si `organization` leyera la sesión de `access` habría un [ciclo entre módulos](GLOSARIO-TECNICO.md), y además usaría un entry point ajeno. Las reglas `moduleCycles` y `modulePublicApi` de ArchUnit lo rechazan en el build. Con un tipo en `shared`, la dependencia apunta a algo que no es de nadie.

**Por qué el filtro no decide quién es Administrador.** Si el filtro guardara un "es administrador: sí o no", la sesión decidiría por todos los módulos qué rol importa, y cada rol nuevo obligaría a cambiar el filtro y el solicitante. El filtro solo transporta los roles; la regla de quién puede hacer qué es de cada módulo. Por eso `RoleAssignmentValue` y `RoleScope` viven en `shared`.

**Por qué el caso de uso y no el handler.** La regla "solo el Administrador" es del negocio; en el caso de uso se prueba sin HTTP y nadie puede saltársela llamando al caso de uso desde otro lado. El handler solo transporta.

**Por qué 403 y no 404.** Quien no tiene permiso sí tiene sesión: 401 lo mandaría a iniciar sesión otra vez. 404 se reserva para la sede que no existe o es de otra organización, que es lo que no se debe revelar.

> **Dilo así:** "El filtro de sesión deja en cada solicitud un objeto inmutable con quién pide: usuario, organización y sus roles, sin interpretarlos. Vive en `shared`, así que cualquier módulo lo usa sin depender del módulo de acceso, y evitamos un ciclo que ArchUnit no deja pasar. Cada caso de uso dice qué rol necesita y responde 403 si falta; la organización y el autor de la auditoría salen de ahí, nunca del cliente."

**Conceptos clave:** solicitante, atributos de la solicitud, ciclo entre módulos, inversión de dependencias, tipo neutro en `shared`, 401 frente a 403, comprobar el permiso antes que los datos.

### 2.10 Sede activa y datos que no se mezclan entre sedes

**Estado:** implementado en el backend (`FR-ORG-002`, [ADR-011](adr/ADR-011-sede-activa.md), [plan](planes/FR-ORG-002-backend.md)): [`ActiveSites`](../backend/infrastructure/entry-points/reactive-web/src/main/java/co/hielosgm/entrypoint/api/shared/ActiveSites.java), [`FindSiteUseCase`](../backend/domain/usecase/src/main/java/co/hielosgm/usecase/organization/findsite/FindSiteUseCase.java), [`ListVisibleSitesUseCase`](../backend/domain/usecase/src/main/java/co/hielosgm/usecase/organization/listvisiblesites/ListVisibleSitesUseCase.java) y los almacenamientos por sede, que se crean, leen y editan solo desde su sede ([`StorageLocationR2dbcAdapter`](../backend/infrastructure/driven-adapters/r2dbc-postgresql/src/main/java/co/hielosgm/drivenadapter/r2dbc/organization/StorageLocationR2dbcAdapter.java)). Lo prueban `SiteIsolationTests` (PostgreSQL real), `FindSiteUseCaseTests`, los `*StorageLocation*Tests` y `OrganizationHandlerTests`. El selector del frontend está pendiente.

**Qué es.** Cada sede del negocio tiene sus propios datos: inventario, caja, ventas. El usuario trabaja en una a la vez, la [sede activa](GLOSARIO-TECNICO.md). Separar por sede significa que una consulta hecha desde la sede norte nunca devuelve algo de la sede sur, aunque las dos estén en las mismas tablas.

**Cómo funciona aquí.**
- Al iniciar sesión, la respuesta trae `sites`: las sedes que el usuario puede elegir. El Administrador ve todas; un rol de sede, solo la suya (`RequesterValue.canSee`).
- El frontend envía la sede elegida en el encabezado `X-Site-Id`. El handler la lee con `ActiveSites.siteId(...)` y la pasa en el comando.
- El caso de uso revisa primero el permiso, luego llama a `FindSiteUseCase`: la sede debe existir, ser de la organización y ser visible para el usuario. Si falta, 400 `ACTIVE_SITE_REQUIRED`; si no cumple, 404.
- Cada tabla por sede tiene `organization_id` y `site_id`, y el gateway siempre recibe las dos (`findBySite`, `findInSite`). Nunca se busca un registro solo por su id: así, pedir desde la sede sur el congelador de la sede norte responde 404, como si no existiera.

**Por qué un encabezado y no la sesión.** Si la sesión guardara la sede activa, dos pestañas abiertas la compartirían: cambiar a la sede sur en una pestaña haría que la otra registrara ventas en la sede sur sin que el usuario lo note. Con el encabezado, cada pestaña dice en qué sede trabaja en cada solicitud.

**Por qué en el caso de uso y no en un filtro.** Un filtro tendría que consultar la sede en todas las solicitudes, incluso en las que no son de una sede, y correr después del filtro de sesión. En el caso de uso la regla se prueba sin HTTP y otros módulos la reutilizan llamando a `FindSiteUseCase`, que es la API pública de `organization`.

**Cómo lo hace el frontend.**
- El encabezado muestra siempre el selector "Sede activa" con las `sites` de la sesión. `ActiveSiteService` (`core/session`) tiene la sede elegida como signal y la guarda en el `sessionStorage` de la pestaña: una recarga la conserva y otra pestaña tiene la suya, igual que en el backend.
- El servicio HTTP marca cada solicitud de una sede con `withActiveSite()` y `activeSiteInterceptor` le pone `X-Site-Id`. Las demás solicitudes, como la sesión, salen sin él.
- La página de una sede sigue los cambios: al cambiar de sede vuelve a leer la lista, descarta la respuesta de la sede anterior que aún no llegaba y cierra los formularios. Mientras viaja un cambio sobre una sede, el selector espera, para que la respuesta sea de la sede que se ve.

**Por qué `sessionStorage` y no `localStorage`.** `localStorage` es común a todas las pestañas: elegir la sede sur en una cambiaría la que abre la siguiente. `sessionStorage` es de una pestaña, así que repite en el navegador la misma idea del encabezado. Guarda solo el id de la sede, que no es sensible.

**Por qué 404 y no 403 para una sede ajena.** Un 403 confirmaría que la sede existe. Con 404, quien prueba ids de otras sedes u organizaciones no aprende nada.

> **Dilo así:** "La sede activa viaja en un encabezado en cada solicitud, no en la sesión, para que dos pestañas puedan trabajar en sedes distintas. Cada caso de uso la valida con un caso de uso compartido del módulo de organización y luego todas las consultas filtran por organización y sede; un registro de otra sede responde 404, igual que uno inexistente. Lo demostramos con una prueba contra PostgreSQL real: lo creado en una sede no aparece en la otra."

**Conceptos clave:** sede activa, aislamiento de datos (multi-tenancy por fila), encabezado de contexto, 404 para no revelar, filtrar siempre por la llave del dueño, prueba de aislamiento entre dos sedes, `sessionStorage` por pestaña, interceptor por marca de solicitud, descartar respuestas viejas al cambiar de contexto.

### 2.11 Unidades de medida: preguntar a otro módulo sin ciclos

**Estado:** implementado en el backend (`FR-CAT-004`, [ADR-004, sección 3](adr/ADR-004-estructura-scaffold-backend.md#3-capas), [plan](planes/FR-CAT-004-backend.md)): el catálogo de unidades ([`MeasurementUnit`](../backend/domain/model/src/main/java/co/hielosgm/model/catalog/entity/MeasurementUnit.java), los casos de uso de `usecase.catalog` y [`MeasurementUnitR2dbcAdapter`](../backend/infrastructure/driven-adapters/r2dbc-postgresql/src/main/java/co/hielosgm/drivenadapter/r2dbc/catalog/MeasurementUnitR2dbcAdapter.java)), el puerto [`MeasurementUnitUsageService`](../backend/domain/model/src/main/java/co/hielosgm/model/catalog/gateways/service/MeasurementUnitUsageService.java) y su implementación en [`ModuleBridgesConfig`](../backend/applications/app-service/src/main/java/co/hielosgm/config/ModuleBridgesConfig.java). Lo prueban `MeasurementUnitManagementTests` (PostgreSQL real), `CatalogHandlerTests`, los `*MeasurementUnit*Tests` y los `*StorageLocation*Tests`. La pantalla del frontend está pendiente.

**Qué es.** La organización configura sus unidades de medida (nombre y símbolo, por ejemplo "Kilogramo" y "kg") y los almacenamientos usan una de ellas. El código no trae ninguna unidad, para no atar la aplicación a un negocio.

**Cómo funciona aquí.**
- `organization` usa a `catalog`: al crear o editar un almacenamiento llama a `ReserveMeasurementUnitUseCase`, que lee la unidad con `SELECT ... FOR SHARE` y exige que esté activa (salvo que el almacenamiento ya la tuviera). Al listar y leer almacenamientos usa `ListMeasurementUnitsUseCase` y `FindMeasurementUnitUseCase` para responder la unidad con su nombre y símbolo.
- `catalog` necesita saber si una unidad está en uso antes de eliminarla, pero no puede llamar a `organization`: habría un [ciclo entre módulos](GLOSARIO-TECNICO.md). Por eso declara su propio puerto, `MeasurementUnitUsageService`, y `ModuleBridgesConfig`, en `config`, lo implementa con `CountStorageLocationsByUnitUseCase` de `organization`.
- Eliminar toma la unidad con `SELECT ... FOR UPDATE`; si otra solicitud la está asignando con `FOR SHARE`, la eliminación espera y luego ve el almacenamiento nuevo, así que responde 409 `MEASUREMENT_UNIT_IN_USE` en lugar de dejar un almacenamiento con una unidad borrada.
- La migración `V8` crea una unidad "Kilogramo (kg)" para cada organización que ya tenía almacenamientos con el código fijo `KG` y los apunta a ella.

**Por qué un puerto y no un evento.** Un evento sirve para avisar que algo pasó; aquí `catalog` necesita una respuesta dentro de la misma transacción antes de decidir. El puerto es una pregunta síncrona y la responde quien conoce los dos módulos, la aplicación.

**Por qué no mover la unidad a `shared`.** `shared` es para tipos sin dueño, como el solicitante. La unidad tiene dueño, reglas y tabla propias: es catálogo.

**Por qué `FOR SHARE` y no `FOR UPDATE` al asignar.** Varios almacenamientos pueden tomar la misma unidad a la vez sin esperarse entre ellos; solo quien la elimina o la edita espera.

> **Dilo así:** "Cuando un módulo necesita preguntarle algo a otro que ya depende de él, no lo llamamos directo porque haríamos un ciclo. El que pregunta define una interfaz con lo que necesita saber y la aplicación la implementa con un caso de uso del otro módulo. Para que eliminar y asignar una unidad a la vez no dejen datos rotos, uno toma un bloqueo compartido y el otro uno exclusivo sobre la misma fila."

**Conceptos clave:** catálogo configurable, ciclo entre módulos, inversión de dependencias, puerto de salida implementado por la aplicación, bloqueo compartido (`FOR SHARE`) frente a exclusivo (`FOR UPDATE`), migración de datos con Flyway.

---

## 3. Datos

### 3.1 PostgreSQL

**Estado:** implementado desde `NFR-DATA-002` ([ADR-001, sección 4](adr/ADR-001-arquitectura-base.md#4-datos-postgresql-con-r2dbc)): la aplicación se conecta a PostgreSQL con [`application.yml`](../backend/applications/app-service/src/main/resources/application.yml), en local con [`compose.yaml`](../compose.yaml) y en las pruebas con Testcontainers (`PostgresTestConfiguration`, imagen `postgres:18-alpine`). Aún no hay tablas reales: cada una llega con el requisito que la necesita.

**Qué es.** Una base de datos relacional de código abierto.

**Por qué esta y no otra.**
- **Frente a una base documental (MongoDB, DynamoDB):** FIFO de inventario, saldos, informes consolidados y transacciones que tocan varias entidades son problemas relacionales. Con una base documental perderíamos consultas ad hoc y transacciones amplias.
- **Frente a MySQL o MariaDB:** son válidas, pero PostgreSQL tiene mejor soporte de `NUMERIC`, `timestamptz`, esquemas y restricciones `CHECK`, y un controlador R2DBC más maduro.

**Cómo funciona aquí.** Una sola base para todo el sistema, con un **esquema por módulo** (`sales`, `inventory`...). Así se ve qué tablas son de quién y una separación futura es posible. Las pruebas de transacciones ya lo aplican: sus tablas de ejemplo viven en los esquemas `sales_fixture` y `finance_fixture`.

> **Dilo así:** "Nuestro dominio es relacional: saldos, FIFO, informes consolidados y transacciones entre varias entidades. PostgreSQL nos da eso más tipos exactos para dinero y fechas con zona, y usamos un esquema por módulo para que la propiedad de los datos sea explícita."

**Conceptos clave:** ACID, esquema por módulo, restricciones como última línea de defensa.

### 3.2 R2DBC

**Estado:** implementado desde `NFR-DATA-002`: `spring-boot-starter-data-r2dbc` y el controlador `r2dbc-postgresql` en [`build.gradle.kts`](../backend/applications/app-service/build.gradle.kts). Los adaptadores de ejemplo de `applications/app-service/src/test/java/transactionfixture/` muestran el uso de `R2dbcEntityTemplate` y `DatabaseClient`.

**Qué es.** La especificación de acceso **reactivo** a bases relacionales; es el equivalente no bloqueante de JDBC. Usamos Spring Data R2DBC con el controlador `r2dbc-postgresql`.

**Cómo funciona aquí.**
- Las filas son clases `*Row` de `drivenadapter.r2dbc.<module>` (subproyecto `r2dbc-postgresql`), separadas del `model`; el adaptador convierte entre ambas.
- `R2dbcEntityTemplate` inserta y actualiza filas; con `@Version` aplica el bloqueo optimista. `DatabaseClient` ejecuta SQL escrito a mano, como un `SELECT ... FOR UPDATE`.
- Los dos usan la transacción abierta del flujo, que llega por el contexto de Reactor (ver [3.5](#35-transacciones-y-concurrencia)).

**Por qué no JDBC o JPA.** JDBC bloquea el hilo mientras espera la base. En WebFlux eso obligaría a envolver cada consulta en `boundedElastic`, perdiendo la ventaja del modelo reactivo, y BlockHound lo marcaría. Las pruebas con PostgreSQL real corren con BlockHound activo y no detectan llamadas bloqueantes.

**El costo.** R2DBC no tiene relaciones automáticas como JPA (no hay `@OneToMany` con carga perezosa): las consultas con varias tablas se escriben a mano. Eso, en un sistema con informes y FIFO, también es una ventaja, porque las consultas quedan explícitas.

> **Dilo así:** "Usamos R2DBC porque el backend es reactivo de punta a punta y JDBC bloquearía. Perdemos el mapeo automático de relaciones de JPA, pero ganamos consultas explícitas y un stack sin bloqueos."

**Conceptos clave:** controlador reactivo, ORM frente a mapeo explícito, problema N+1, *connection pool*.

### 3.3 Flyway

**Estado:** implementado desde `NFR-DATA-002`: `spring-boot-starter-flyway`, `flyway-database-postgresql` y el controlador JDBC de PostgreSQL (solo en ejecución) en [`build.gradle.kts`](../backend/applications/app-service/build.gradle.kts), con su conexión en [`application.yml`](../backend/applications/app-service/src/main/resources/application.yml). Las migraciones de la aplicación irán en `applications/app-service/src/main/resources/db/migration` y aún no hay ninguna. La única migración existente es de prueba: `src/test/resources/db/transactionfixture/V1__create_transaction_fixture_tables.sql`.

**Qué es.** Una herramienta de **migraciones versionadas**: cada cambio del esquema es un archivo SQL numerado (`V1__create_sales.sql`, `V2__...`) que se aplica una sola vez y en orden. Flyway registra en una tabla qué migraciones ya aplicó.

**Para qué se usa.** Para que el esquema de la base viaje con el código. Al arrancar la aplicación, Flyway aplica las migraciones pendientes, así cualquier base (local, pruebas, producción) queda con el esquema que el código espera.

**Detalle importante.** Flyway usa JDBC. El controlador JDBC se incluye **solo** para ejecutar las migraciones al arrancar, no para el acceso a datos de la aplicación, que sigue siendo R2DBC. Por eso la configuración tiene dos direcciones con la misma variable: `r2dbc:postgresql:${DB_URL}` y `jdbc:postgresql:${DB_URL}`.

**Por qué no Liquibase.** Son equivalentes; Flyway es más simple con SQL plano.

> **Dilo así:** "El esquema es código: migraciones SQL versionadas con Flyway que se aplican al arrancar. Nadie cambia la base a mano, y todos los entornos convergen al mismo esquema."

**Conceptos clave:** migración versionada, *schema drift*, migraciones inmutables (no se edita una ya aplicada; se agrega otra).

### 3.4 Dinero exacto: `Money`

**Estado:** implementado en backend y frontend (`NFR-DATA-001`), con el esquema `Money` del contrato [OpenAPI](openapi/hielos-gm.yaml). Backend: [`co.hielosgm.model.shared.value.MoneyValue`](../backend/domain/model/src/main/java/co/hielosgm/model/shared/value/MoneyValue.java), probado en `MoneyValueTests`. Frontend: [`Money`](../frontend/src/app/shared/model/money.model.ts) (sus auxiliares son miembros `private static`), [`InvalidMoneyError`](../frontend/src/app/shared/model/invalid-money-error.model.ts), [`formatCop`](../frontend/src/app/shared/helpers/format-cop.helper.ts) y [`parseCop`](../frontend/src/app/shared/helpers/parse-cop.helper.ts), probados en sus `*.spec.ts` y en `src/checks/contracts/money-contract.spec.ts`. La columna `NUMERIC` llega con la primera migración con importes (`FR-COST-001`).

**Qué es.** El dinero nunca se guarda como `double`, `float` ni `number` de JavaScript. Cada importe es un **objeto de valor** `Money`: en Java envuelve un `BigDecimal` con **escala** fija 2; en el frontend guarda los centavos en un `bigint`. En PostgreSQL se usará `NUMERIC` con escala fija, y en JSON viaja como cadena decimal (`"12500.00"`).

**Por qué.** El punto flotante es binario y no representa exactamente muchos decimales: `0.1 + 0.2` da `0.30000000000000004`. En un sistema de caja, esos **errores de redondeo binario** se acumulan y los saldos dejan de cuadrar. En JSON va como cadena porque JavaScript también usa punto flotante para los números.

**Cómo funciona aquí.**
- Sumas y restas son exactas. Productos y divisiones se redondean al centavo con **`HALF_UP`**: `37000.00 / 3 = 12333.33`.
- `roundToPeso()` redondea al peso con las mitades hacia arriba, como pide [SPEC](SPEC.md): `12333.50 → 12334.00`, `12333.49 → 12333.00`; en negativos la mitad se aleja de cero. El tipo solo ofrece la operación; el flujo de cobro decide cuándo aplicarla (`FR-COST-006`).
- Leer un importe con más de 2 decimales se rechaza, no se redondea: un redondeo silencioso escondería el error de quien lo envió.
- El cero siempre se escribe `"0.00"`, nunca `"-0.00"`.
- Lo privado y cohesivo se queda dentro de la clase (`private static`); lo público y reutilizable va en su propio archivo, como `InvalidMoneyError`, que los formularios pueden atrapar sin importar `Money`.
- En el frontend, `formatCop` muestra `$12.333,33` (o `$12.500` sin `,00`) y `parseCop` lee lo que digita el usuario (`12.333,5`, `$ 12.500`), sin pasar nunca por `number`.
- Las mismas reglas están en las dos partes y en el contrato: una prueba de cada lado lee `docs/openapi/hielos-gm.yaml` y falla si el patrón o la política dejan de coincidir con el código.

**Por qué no un `double` con redondeo al final, ni centavos en `long` en el backend.** Redondear al final no corrige errores ya acumulados en sumas largas. Los centavos en `long` serían exactos, pero `BigDecimal` es el estándar de Java para dinero, se mapea directo a `NUMERIC` en R2DBC y no se desborda. En el frontend sí se usan centavos enteros, porque JavaScript no tiene un decimal exacto y `bigint` no pierde precisión.

> **Dilo así:** "El dinero es un objeto de valor `Money`, exacto en todas las capas: `BigDecimal` en Java, centavos en `bigint` en el frontend, `NUMERIC` en la base y cadena en JSON. La política de redondeo, al centavo y al peso con `HALF_UP`, está en el contrato OpenAPI, y una prueba de cada lado verifica que el código la cumple."

**Conceptos clave:** punto flotante IEEE 754, escala y precisión, objeto de valor, modos de redondeo (`HALF_UP` frente a `HALF_EVEN`), contrato como fuente de verdad.

### 3.5 Transacciones y concurrencia

**Estado:** implementado (`NFR-DATA-002`, [plan](planes/NFR-DATA-002-backend.md)). La regla [`TransactionRules`](../backend/applications/app-service/src/test/java/co/hielosgm/conventions/TransactionRules.java) se prueba en `TransactionRulesTests`, y el criterio en [`TransactionalConsistencyTests`](../backend/applications/app-service/src/test/java/co/hielosgm/TransactionalConsistencyTests.java), contra PostgreSQL real con los módulos de ejemplo `sales` y `finance` de `src/test/java/transactionfixture/`. La carga con 30 usuarios es de `NFR-OPS-003`.

**Qué es.** Una transacción agrupa varios cambios para que se confirmen todos (commit) o ninguno (rollback): es la **atomicidad**. La concurrencia trata qué pasa cuando dos usuarios cambian lo mismo a la vez.

**Cómo funciona aquí.**
- **El caso de uso define la transacción:** cada clase `*UseCase` lleva `@Transactional` en la clase; `drivenadapter` y `entrypoint` nunca. Una venta, su movimiento de inventario, su caja y su auditoría se confirman juntos. Spring Boot configura el `R2dbcTransactionManager` y el `TransactionalOperator`.
- **Entre módulos, una sola transacción:** la transacción reactiva no vive en el hilo, sino en el **contexto de Reactor** del flujo. Cuando `RegisterSaleUseCase` llama al caso de uso de `finance`, ese caso de uso se une a la transacción abierta; si `finance` falla, también se deshace lo de `sales`.
- **Nadie se suscribe por su cuenta:** un `Mono` es un publicador frío, no hace nada hasta la suscripción. Si un código hiciera `subscribe()` o `block()` en medio del flujo, esa parte correría con otro contexto, **fuera de la transacción**, y no se desharía con un fallo. Por eso `src/main` no llama a `subscribe`, `block`, `blockOptional`, `blockFirst`, `blockLast`, `toFuture`, `toStream` ni `toIterable`; quien se suscribe es WebFlux. `TransactionRules` lo revisa también dentro de lambdas y referencias a métodos.
- **Cancelación:** si el cliente se va a mitad del flujo, Spring deshace la transacción. La prueba lo comprueba esperando a que ninguna conexión quede `idle in transaction` en `pg_stat_activity`.
- **Bloqueo optimista** (columna `version`, `@Version`): si otro usuario cambió el registro mientras tanto, el guardado falla con `OptimisticLockingFailureException` y se deshace todo. La API lo responde con 409 y el código `CONCURRENT_MODIFICATION` ([2.5](#25-errores-de-la-api-problem-details-y-códigos-estables)).
- **Bloqueo de fila** (`SELECT ... FOR UPDATE`) donde se descuenta inventario o caja: en la prueba, dos retiros de 70 sobre un saldo de 100 corren a la vez. El segundo espera el bloqueo, lee 30 y se rechaza.
- **Restricciones `CHECK`** en la base para impedir saldos negativos, como última línea de defensa: un `UPDATE` directo que dejaría el saldo en -0.01 se rechaza aunque la aplicación no revise nada.
- **Auditoría** en tablas de solo inserción, escrita en la misma transacción que la acción (`NFR-SEC-004`). La prueba hace fallar la auditoría, que es el último paso, y comprueba que no queda nada. El registro real está en [Auditoría inmutable](#38-auditoría-inmutable).

**Por qué `@Transactional` en el caso de uso y no `TransactionalOperator` en el código.** Las dos funcionan con R2DBC. La anotación deja el caso de uso libre de código de infraestructura y es fácil de verificar con ArchUnit. `TransactionalOperator` queda disponible para un caso especial que su plan justifique.

**Convención para los requisitos que siguen.** Cada requisito que escriba datos trae su propia prueba de éxito y de **fallo intermedio** con sus tablas reales: el flujo falla después de escribir parte de los datos y la prueba comprueba que no quedó nada. La revisión del plan lo verifica.

> **Dilo así:** "La consistencia la garantiza la base, no la aplicación: una transacción por operación de negocio, definida en el caso de uso, que viaja en el contexto de Reactor y abarca a los otros módulos. Usamos bloqueo optimista para ediciones, bloqueo de fila donde se descuenta stock o caja y restricciones `CHECK` como red de seguridad. Nadie se suscribe por su cuenta, porque una suscripción aparte se sale de la transacción. Lo probamos contra PostgreSQL real, con fallos y cancelaciones a mitad del flujo."

**Conceptos clave:** ACID, atomicidad, propagación de transacciones, contexto de Reactor frente a `ThreadLocal`, publicador frío y caliente, bloqueo optimista frente a pesimista, condición de carrera, *lost update*, niveles de aislamiento (`READ COMMITTED`), defensa en profundidad.

### 3.6 Idempotencia

**Estado:** implementado en el backend (`NFR-DATA-003`): módulo `idempotency` (`co.hielosgm.model.idempotency`, `usecase.idempotency` y sus adaptadores), con `ApplyIdempotencyUseCase`, `IdempotencyRecordR2dbcAdapter`, `JsonRequestFingerprintAdapter` y la migración `V1__create_idempotency_records.sql`. Lo prueban `IdempotencyTests`, `ApplyIdempotencyUseCaseTests`, `IdempotencyRecordTests`, `JsonRequestFingerprintAdapterTests` e `IdempotencyContractTests` ([plan](planes/NFR-DATA-003-backend.md)). Implementado en el frontend: [`IdempotencyKey`](../frontend/src/app/shared/model/idempotency-key.model.ts), [`SaveAttempt`](../frontend/src/app/shared/model/save-attempt.model.ts), [`SameData`](../frontend/src/app/shared/model/same-data.model.ts) e [`idempotencyInterceptor`](../frontend/src/app/core/interceptors/idempotency.interceptor.ts), registrado en `app.config.ts`. Lo prueban `idempotency-key.model.spec.ts`, `save-attempt.model.spec.ts`, `same-data.model.spec.ts`, `idempotency.interceptor.spec.ts` (con un caso de uso de ejemplo: doble toque y reintento por red), `app.config.spec.ts` e `idempotency-contract.spec.ts` ([plan](planes/NFR-DATA-003-frontend.md)).

**Qué es.** Una operación es idempotente si repetirla da el mismo resultado que hacerla una vez. El frontend envía un encabezado `Idempotency-Key` único con cada intento de guardado; si la misma solicitud llega dos veces, el backend la aplica una sola vez y devuelve el resultado original.

**Para qué se usa.** El usuario pulsa "Guardar" con mala señal, la respuesta no llega y vuelve a pulsar. Sin idempotencia, se registrarían dos ventas y dos movimientos de caja.

**Cómo funciona aquí.** El caso de uso del frontend genera la clave. En el backend, el caso de uso que crea efectos envuelve su operación con `ApplyIdempotencyUseCase`, que se une a su transacción:

1. Calcula la **huella** de los datos de la solicitud: el SHA-256 de su JSON con los campos ordenados.
2. **Reclama la clave** con `INSERT ... ON CONFLICT DO NOTHING` sobre la clave primaria `(organization_id, idempotency_key)`.
3. Si la obtuvo, **ejecuta la operación** y guarda su resultado en `jsonb`, en la misma transacción. Si algo falla, se deshace todo, también la clave, y el reintento vuelve a ejecutarse.
4. Si no la obtuvo, la clave ya estaba confirmada. Con la misma operación y la misma huella, **devuelve el resultado guardado** sin ejecutar nada. Con otra, lanza `IdempotencyKeyReusedException`.

Con dos envíos simultáneos, PostgreSQL pone a **esperar** el `INSERT` del segundo mientras la transacción del primero sigue abierta. Cuando el primero confirma, el `INSERT` del segundo no inserta nada, y este lee la fila ya confirmada: una sola venta y dos respuestas iguales. Si el primero se deshace, el segundo sí inserta y registra la venta.

**Cómo funciona en el frontend.** Ejemplo: un vendedor guarda una venta de 10 bolsas con mala señal.

1. Toca "Guardar". El caso de uso llama a `SaveAttempt.start(venta)`, que crea la clave `K1` (un UUID v4) y marca el guardado como en curso.
2. El dedo rebota y toca otra vez. `start` devuelve `null` porque hay un guardado en curso, y el caso de uso no envía nada: eso bloquea el **doble toque**. La pantalla usa `saving` para deshabilitar el botón.
3. La red falla. El caso de uso llama a `failed()`: se quita la marca, pero `K1` y la venta se conservan. La pantalla muestra el error; **no hay reintento automático**, para que el usuario sepa lo que pasa.
4. Vuelve a tocar "Guardar" con los mismos datos. `SameData.compare` los compara en profundidad (con `Money` y sin depender del orden de los campos) y devuelve `K1` otra vez. Si la primera solicitud sí había llegado, el backend devuelve la venta original.
5. Si antes cambió 10 por 12 bolsas, los datos difieren y se crea `K2`: con `K1` el backend la rechazaría por clave reutilizada.
6. Tras el éxito, `succeeded()` olvida `K1`; la siguiente venta lleva otra clave. Si el usuario sale de la pantalla y la solicitud se cancela, cuenta como `failed()`.

El servicio HTTP pasa la clave en el `HttpContext` con `withIdempotencyKey(key)`, y `idempotencyInterceptor` pone el encabezado `Idempotency-Key`. `SaveAttempt` vive en `shared/model`, en TypeScript puro, porque es lo único compartido que un caso de uso puede importar (ADR-001). La clave se arma con `crypto.getRandomValues` y no con `crypto.randomUUID`, que solo existe en HTTPS o `localhost`.

**Por qué en el caso de uso y no en un filtro HTTP.** Un `WebFilter` guardaría la respuesta después de que el caso de uso confirmara su transacción. Si el servidor cae entre los dos pasos, la venta queda sin clave y el reintento la duplica. Dentro de la transacción, la venta y la clave son una sola cosa.

**Por qué un módulo propio.** La necesitan ventas, pagos, entregas y compras. Con un módulo `idempotency`, la lógica se escribe una vez y hay una sola tabla, y cada módulo entra por su caso de uso, como pide ADR-004.

> **Dilo así:** "Toda operación que crea efectos acepta `Idempotency-Key`. Un reintento por red lenta no duplica la venta: la base rechaza la segunda clave por restricción única y devolvemos el resultado original. En el frontend, cada intento de guardado tiene su clave: se repite al reintentar los mismos datos, cambia si cambian los datos, y un doble toque no envía nada mientras la primera solicitud sigue en curso."

**Conceptos clave:** idempotencia, *at-least-once delivery*, intento de guardado, doble toque, UUID v4, `HttpContext` e interceptores, restricción única como mecanismo de deduplicación, `INSERT ... ON CONFLICT`, huella de la solicitud, espera por bloqueo de fila en `READ COMMITTED`.

### 3.7 Fechas de negocio en `America/Bogota`

**Estado:** implementado en backend y frontend (`NFR-DATA-005`), con los esquemas `BusinessDate` e `Instant` del contrato [OpenAPI](openapi/hielos-gm.yaml). Backend: [`BusinessTimeValue`](../backend/domain/model/src/main/java/co/hielosgm/model/shared/value/BusinessTimeValue.java), [`EventTimeValue`](../backend/domain/model/src/main/java/co/hielosgm/model/shared/value/EventTimeValue.java) y [`TimeConfiguration`](../backend/applications/app-service/src/main/java/co/hielosgm/config/TimeConfiguration.java). Frontend: [`business-date.helper.ts`](../frontend/src/app/shared/helpers/business-date.helper.ts) y `src/checks/contracts/business-date-contract.spec.ts`. Las columnas `timestamptz` y `date` llegan con la primera migración.

**Qué es.** Un **instante** es un momento único en el tiempo, igual en todo el mundo; una **fecha de negocio** es el día del calendario en que ese instante cae en Bogotá. Cada dato guarda dos instantes: la **fecha efectiva** (`effectiveAt`, cuándo ocurrió) y la **fecha de captura** (`recordedAt`, cuándo se registró).

**Por qué.** Una venta a las 11:30 p. m. en Bogotá ya es el día siguiente en UTC. Si el servidor o el teléfono usan otra zona, la venta caería en otro día, y los informes diarios, los cierres y el vencimiento de cotizaciones (`FR-COM-003`) saldrían mal. Y sin la fecha efectiva separada de la de captura, la migración no podría cargar movimientos de meses atrás sin falsear las métricas.

**Cómo funciona aquí.**
- La zona es fija, `America/Bogota`, en una sola constante de cada lado.
- Backend: `BusinessTimeValue` recibe un `java.time.Clock` inyectado; en producción es el reloj del sistema en UTC y en las pruebas `Clock.fixed`, así se prueba un segundo antes y después de medianoche. Ignora la zona del reloj y la zona por defecto de la JVM.
- El día empieza a las 00:00 de Bogotá y su fin es exclusivo: `endOfDay` es el inicio del día siguiente, así ningún instante queda fuera de un rango.
- La API usa ISO 8601 con desfase obligatorio (`2026-12-07T23:59:59-05:00`) y fechas `AAAA-MM-DD`; un instante sin desfase se rechaza porque no se sabe a qué momento se refiere.
- Frontend: los helpers usan `Intl.DateTimeFormat` con `timeZone: 'America/Bogota'`, nunca los métodos locales de `Date`. La prueba de "dispositivo en otra zona" ejecuta el helper en otro proceso de Node con `TZ` en Tokio, Los Ángeles y UTC, comprueba que la zona sí cambió y que el resultado es el mismo. Se hace en otro proceso porque Jest da a cada archivo una copia de `process.env`, y cambiar `TZ` ahí no cambia la zona.
- Ninguna regla sobre fechas futuras o retroactivas vive aquí: `EventTimeValue` guarda las dos y cada requisito decide sus límites.

**Por qué no la zona del servidor ni `LocalDateTime`.** La zona del servidor cambia según dónde se despliegue (en la nube suele ser UTC), y un `LocalDateTime` no dice a qué momento real se refiere. Guardar instantes y calcular la fecha en una zona explícita da el mismo resultado en cualquier máquina.

> **Dilo así:** "Guardamos instantes y calculamos la fecha de negocio en `America/Bogota` con un reloj inyectable. Así las pruebas fijan la hora a las 23:59:59 y la fecha no depende ni del servidor ni del teléfono. Cada dato conserva cuándo ocurrió y cuándo se registró."

**Conceptos clave:** instante frente a fecha local, UTC y desfase, reloj inyectable, rango semiabierto `[inicio, fin)`, ISO 8601.

### 3.8 Auditoría inmutable

**Estado:** implementado en el backend (`NFR-SEC-004`, [plan](planes/NFR-SEC-004-backend.md)): módulo `audit` con [`AuditEntry`](../backend/domain/model/src/main/java/co/hielosgm/model/audit/entity/AuditEntry.java), el gateway `AuditLogRepository`, [`RecordAuditUseCase`](../backend/domain/usecase/src/main/java/co/hielosgm/usecase/audit/recordaudit/RecordAuditUseCase.java), `AuditLogR2dbcAdapter` y la migración `V2__create_audit_log.sql`. Lo prueban `AuditEntryTests`, `AuditLogRepositoryTests`, `RecordAuditUseCaseTests` y [`AuditLogTests`](../backend/applications/app-service/src/test/java/co/hielosgm/AuditLogTests.java), con el módulo de ejemplo `finance` de `src/test/java/auditfixture/`. Los eventos de cada acción sensible llegan con su requisito y con `FR-ACC-008`.

**Qué es.** Un registro de **solo inserción** (*append-only*) de quién hizo qué acción sobre qué registro, cuándo, qué cambió y por qué. Es la tabla `AuditLog` del [modelo lógico](MODELO-LOGICO.md). No son los logs técnicos de Logback: esos ayudan a depurar y se pueden rotar o borrar; la auditoría es un dato del negocio y se conserva.

**Para qué se usa.** Cuando un pago, un precio, un ajuste de inventario o un permiso cambia, el responsable puede ver quién lo cambió, cuándo y desde qué valor. Sin un registro que nadie pueda alterar, una corrección indebida no deja rastro.

**Cómo funciona aquí.**
- El caso de uso de la acción hace sus cambios y llama a `RecordAuditUseCase` con un `RecordAuditCommand`. Como también lleva `@Transactional`, se une a la transacción abierta: la acción y su evento se confirman juntos, y si la acción falla después, el evento también se deshace.
- **Solo los campos que cambiaron:** `previousValue` y `newValue` guardan los campos que cambiaron, no el registro completo. `AuditEntry` rechaza un campo que conservó su valor, un evento sin cambios y cualquier campo cuyo nombre contenga `password`, `token` o `secret`, también dentro de un valor anidado. Se guardan como `jsonb`.
- El actor (`createdBy`) llega en el comando porque aún no hay sesión; la fecha (`createdAt`) sale del `Clock` inyectable; el motivo es opcional y cada requisito decide cuándo es obligatorio.
- El `id` lo genera PostgreSQL con `gen_random_uuid()`. `UUID.randomUUID()` lee `/dev/urandom`, y [BlockHound](#22-blockhound) lo detecta como una llamada bloqueante en el hilo reactivo.
- **Inmutable en tres capas:** el gateway `AuditLogRepository` solo tiene `append`; no hay endpoint que lo exponga; y un **trigger** de PostgreSQL rechaza `UPDATE`, `DELETE` y `TRUNCATE` sobre `audit.audit_log`, también para una consulta escrita a mano.
- Como la tabla no se puede vaciar, cada prueba de `AuditLogTests` usa su propio pago y lee solo sus eventos.

**Por qué un trigger y no solo permisos de la base.** Quitar los permisos de `UPDATE` y `DELETE` exige que la aplicación use un usuario distinto del dueño de las tablas, que es quien aplica las migraciones; eso se decide con el despliegue. El trigger funciona con cualquier usuario y se prueba hoy. Cuando haya usuarios separados, los permisos se suman como otra capa.

**Por qué no la entidad completa.** Repetiría datos en cada evento y podría copiar campos sensibles sin que nadie lo note. Con solo los cambios, el evento se lee de un vistazo.

> **Dilo así:** "La auditoría es una tabla de solo inserción que se escribe en la misma transacción que la acción, así que no existe una acción sin su evento ni un evento sin su acción. Cada evento guarda quién, cuándo, qué campos cambiaron y por qué, nunca la entidad completa ni contraseñas. La inmutabilidad no depende de la disciplina: el gateway no tiene métodos para editar ni borrar, y un trigger de PostgreSQL rechaza `UPDATE`, `DELETE` y `TRUNCATE`."

**Conceptos clave:** registro de solo inserción, trigger, atomicidad, defensa en profundidad, minimización de datos, `jsonb`.

---

## 4. Frontend

### 4.1 Angular 22 y carga diferida

**Estado:** proyecto creado (`NFR-FE-001`) y límites entre módulos verificados con ESLint (`NFR-MNT-002`); los módulos de dominio llegan con los requisitos funcionales.

**Qué es.** Angular es el framework de Google para aplicaciones web en TypeScript. El proyecto usa TypeScript estricto, enrutamiento, SCSS con Bootstrap 5.3 y sin render en servidor (SSR), porque el MVP funciona con conexión y no lo necesita.

**Cómo funciona aquí.** Cada módulo de dominio es una funcionalidad con **carga diferida** (`loadChildren`/`loadComponent`) en `src/app/features/<module>/`: el navegador descarga el código de ventas solo cuando el usuario entra a ventas. Un módulo no importa archivos de otro.

**Cómo se garantiza.** `eslint-plugin-boundaries` clasifica cada archivo por carpeta y módulo, y rechaza cualquier import que la tabla de ADR-001 no permita. La carga diferida se verifica con la misma regla: los archivos raíz solo pueden llegar a un módulo con un `import()` **dinámico** de su `<module>.routes.ts`. Un `import` estático metería el módulo en el *bundle* inicial, así que es un error de lint aunque compile.

**Por qué Bootstrap 5.3 y no 6.** Da la rejilla adaptable para celular, tablet y escritorio, y la versión 6 está en alfa.

> **Dilo así:** "El frontend replica los módulos del backend como funcionalidades con carga diferida: la primera carga es liviana y cada dominio está aislado, con la misma regla de no importar otro módulo."

**Conceptos clave:** *lazy loading*, *bundle* inicial, `import()` dinámico frente a estático, TypeScript estricto, SSR y por qué no aplica aquí.

### 4.2 Clean Architecture en el frontend

**Estado:** decidido en ADR-001, sección 2; la estructura de carpetas y nombres ya se verifica con ESLint. Desde el 2026-12-17 cada módulo se organiza por páginas, con un `shared` para lo común ([plan](planes/REFACTOR-frontend-page-folders.md)); el módulo `access` ya la usa.

**Qué es.** La misma idea del backend, adaptada a Angular: la lógica no vive en los componentes.

**Cómo funciona aquí.** Cada página de un módulo es la carpeta raíz de su caso de uso y tiene dentro todas sus capas. Siguiendo una lista de ventas, todo bajo `features/sales/pages/sale-list/`:

1. `sale-list.page.ts`: componente de ruta con su plantilla en `sale-list.page.html`. Guarda el estado de la pantalla con `signal`, **valida mientras el usuario escribe** con el `model` del módulo e implementa la vista de su presentador.
2. `interfaces/sale-list.view.ts`: la interfaz `SaleListView`, con lo que el presentador puede pedirle a la página (`showSaving`, `showSaved`, `showError`). Es un contrato entre la página y su presentador, así que vive en `interfaces`, junto a los contratos de servicio; aun así, el presentador puede usar la vista pero no los contratos de servicio.
3. `presenters/sale-list/sale-list.presenter.ts`: **sin plantilla**. La página lo crea pasándose a sí misma (`new SaleListPresenter(this)`); recibe solo los datos que se envían, llama al caso de uso, decide por el código de error y llama a los métodos de la vista.
4. `use-cases/register-sale/register-sale.use-case.ts`: una acción del usuario, en su propia carpeta con su prueba; genera la clave de idempotencia.
5. `interfaces/sales.service.interface.ts`: el contrato `SalesService` como **clase abstracta**. Es el equivalente del puerto de salida. Lo que va a la API está en `interfaces/requests/` (`RegisterSaleRequestDto`) y lo que vuelve en `interfaces/responses/` (`SaleResponseDto`).
6. `services/sales-http.service.ts`: la implementación real con `HttpClient`.
7. `features/sales/config/sales.config.ts`, en la raíz del módulo: `provideSalesFeature()` es el **único** lugar que dice "`SalesService` se implementa con `SalesHttpService`".
8. `components/organisms/sale-card/sale-card.component.ts` recibe un solo objeto inmutable `SaleCardArgs` y emite eventos; no llama casos de uso ni servicios. Se arma con átomos y moléculas de `shared` ([4.8](#48-atomic-design-en-los-componentes)).

Si otra página del módulo necesita el mismo contrato o el mismo modelo, se mueve a `features/sales/shared/` (por ejemplo `shared/services/sales-http.service.ts`): toda página del módulo puede usarlo, pero una página nunca importa otra. En `access`, `PasswordsService` y `PasswordsHttpService` están en `shared` porque los usan restablecer y recuperar la contraseña, que son páginas distintas.

**Por qué una carpeta por página (revisión del responsable, 2026-12-17).** Con carpetas por capa en la raíz del módulo, una pantalla queda repartida en diez carpetas y cada carpeta mezcla piezas de pantallas distintas. Con una carpeta por página, abrir `pages/sign-in/` muestra el caso de uso completo, y borrar o mover una pantalla es mover una carpeta. Es la misma idea de los casos de uso del backend, cada uno en su carpeta ([1.3](#13-nombres-por-sufijo-de-capa)). El costo es decidir qué sube a `shared` cuando dos páginas lo necesitan; ESLint lo obliga, porque una página no puede importar otra.

**Por qué un evento solo llama a un método (revisión del responsable, 2026-12-17).** `(submit)="$event.preventDefault(); save.emit()"` es lógica escondida en el HTML: una prueba solo la alcanza renderizando y disparando eventos. Con `(submit)="submitForm($event)"`, el método está en el `.ts` y se lee y se prueba como cualquier otro. `template-events.spec.ts` revisa todos los `.html`.

**Por qué clase abstracta y no `interface` de TypeScript.** Las interfaces de TypeScript desaparecen al compilar, así que Angular no puede usarlas como token de inyección. Una clase abstracta sí existe en tiempo de ejecución.

**Por qué no el estilo por defecto (componentes que llaman servicios).** La lógica termina dentro de los componentes y solo se puede probar renderizando. Separar presentador y página permite probar la comunicación con el backend y el manejo de errores con Jest, sin DOM, con un doble de la vista.

**Por qué la vista pasiva (revisión del responsable, 2026-12-16).** El presentador no conoce la plantilla: solo llama a métodos de una interfaz. La validación mientras se escribe es de la pantalla, así que vive en la página; al presentador solo llega lo que se envía. Es el patrón que el responsable ya usa en otros proyectos ([ADR-001](adr/ADR-001-arquitectura-base.md#frontend), precisión del 2026-12-16). El presentador no es `@Injectable`: obtiene su caso de uso con `inject()`, que funciona porque la página lo crea dentro de su contexto de inyección.

**Una carpeta por pieza.** Cada página, presentador, componente y layout vive en una carpeta con su nombre, con su `.html`, su `.scss` y su prueba; nunca con la plantilla dentro del `.ts`. ESLint lo verifica.

> **Dilo así:** "En el frontend usamos MVP con vista pasiva: la página guarda el estado, valida lo que el usuario escribe e implementa una interfaz de vista; el presentador llama a los casos de uso, decide por el código de error y le dice a la página qué mostrar. Los casos de uso dependen de contratos abstractos y un único archivo de configuración enlaza el contrato con la implementación HTTP."

**Conceptos clave:** patrón presentador (MVP), vista pasiva, *smart* frente a *dumb components*, `InjectionToken`, inyección de dependencias de Angular, signals, inmutabilidad de entradas.

### 4.3 Jest en lugar de Vitest

**Estado:** implementado (`NFR-FE-001`).

**Qué es.** Jest es el ejecutor de pruebas unitarias. Angular 22 trae Vitest por defecto y ya no ofrece Jest de forma oficial; lo integramos con `@angular-builders/jest` y `jest-preset-angular`.

**Por qué.** Fue elección del negocio. El costo, dicho con honestidad: dependemos de paquetes de la comunidad que deben publicar versión compatible con cada Angular nuevo, y `@angular-builders/jest` arrastra `@angular-devkit/build-angular` (webpack), que trae avisos de `npm audit` en dependencias de desarrollo. No afectan lo que llega al navegador.

**Detalle importante: Jest no verifica tipos.** Con `isolatedModules`, Jest compila cada archivo por separado y sin revisar tipos, porque así es mucho más rápido; y `ng build` deja fuera las pruebas. Playwright tampoco revisa tipos al ejecutar `e2e/` ni `playwright.config.ts`. Por eso `npm run lint` ejecuta `npm run typecheck`, que compila con TypeScript estricto y sin generar archivos las pruebas unitarias (`tsc -p tsconfig.spec.json --noEmit`) y las de principio a fin con su configuración (`tsc -p tsconfig.e2e.json --noEmit`), y `spec-typecheck.spec.ts` comprueba que el paso siga ahí y que ninguna prueba quede fuera (`NFR-TST-002`). Se reparte el trabajo: Jest y Playwright ejecutan rápido y `tsc` revisa los tipos.

> **Dilo así:** "Usamos Jest por decisión del equipo, sabiendo que Angular 22 empuja Vitest. El riesgo es depender de builders de la comunidad en cada actualización, y está registrado en el plan de `NFR-FE-001`."

**Conceptos clave:** ejecutor de pruebas, jsdom, riesgo de dependencia de terceros, deuda técnica consciente.

### 4.4 Versiones exactas y Node fijado

**Estado:** implementado.

**Qué es.** Todas las dependencias tienen versión exacta, sin `^` ni `~` (`.npmrc` con `save-exact=true`). Node 26 queda fijado en `.nvmrc` y en `engines`, y `engine-strict=true` hace que npm rechace instalar con un Node menor. `npm ci` instala exactamente lo del `package-lock.json`.

**Por qué.** Un `^` permite que una actualización menor de una dependencia entre sin que nadie la pida, y el build que pasaba ayer falla hoy. Una prueba (`project-setup.spec.ts`) verifica que ninguna dependencia use rangos.

> **Dilo así:** "Los builds son reproducibles: versiones exactas, lockfile con `npm ci` y Node fijado con `engine-strict`. Las actualizaciones son decisiones explícitas, no accidentes."

**Conceptos clave:** versionado semántico, lockfile, `npm ci` frente a `npm install`, build reproducible.

### 4.5 Español y región `es-CO`

**Estado:** implementado. Desde `NFR-UX-001`, los errores llegan a las pantallas en español ([2.5](#25-errores-de-la-api-problem-details-y-códigos-estables)) y los conceptos de dinero tienen nombres fijos en el enum [`BusinessConceptLabel`](../frontend/src/app/shared/model/business-concept.model.ts).

**Qué es.** `index.html` declara `lang="es"` y `app.config.ts` registra los datos de `es-CO` y los fija como `LOCALE_ID`, para que números, monedas y fechas salgan con formato colombiano.

**La regla de idiomas.** El código y sus contratos van en inglés; lo que ve el usuario, en español ([PROJECT_RULES](PROJECT_RULES.md#idioma-y-nomenclatura)). Por eso los enums viajan en inglés (`PARTIALLY_DELIVERED`) y la interfaz muestra la etiqueta en español. `src/checks/ux/interface-text.spec.ts` rechaza un identificador en `UPPER_SNAKE_CASE` en el texto de una plantilla.

**Conceptos separados.** SPEC exige distinguir ventas, cobros, caja, lo que deben los clientes y cada utilidad. Las pantallas usan siempre los mismos nombres: Ventas, Cobros, Caja, Cuentas por cobrar, Saldo a favor, Utilidad de ventas entregadas y Utilidad cobrada. "Créditos" no se usa sola, porque en SPEC significa tanto la deuda del cliente como su saldo a favor.

> **Dilo así:** "Separamos el idioma técnico del idioma del usuario: identificadores, API y enums en inglés; textos visibles en español con locale `es-CO`. Así el contrato es estable y la traducción vive solo en la presentación."

**Conceptos clave:** i18n, locale, separación entre valor técnico y etiqueta visible.

### 4.6 Contraseñas en el navegador

**Estado:** implementado (`NFR-SEC-001`, [plan](planes/NFR-SEC-001-frontend.md)): [`RawPassword`](../frontend/src/app/features/access/shared/model/raw-password.model.ts), las reglas `no-console`, `no-restricted-globals` y `no-restricted-properties` de [`eslint.config.js`](../frontend/eslint.config.js) y el ayudante [`e2e/support/browser-storage.ts`](../frontend/e2e/support/browser-storage.ts). Lo prueban `raw-password.model.spec.ts`, `src/checks/security/password-handling.spec.ts` y `e2e/browser-storage.e2e.ts`. Las primeras pantallas con contraseña llegaron con `FR-ACC-002` ([plan](planes/FR-ACC-002-frontend.md)): `PasswordsHttpService` llama a `reveal()`, y `e2e/password-reset.e2e.ts` comprueba que la contraseña no queda en el navegador. El inicio de sesión de `FR-ACC-001` ([tema 2.7](#27-inicio-de-sesión-token-opaco-en-cookie-httponly), [plan](planes/FR-ACC-001-frontend.md)) suma `SessionsHttpService`, el otro servicio que llama a `reveal()`, y `e2e/sign-in.e2e.ts` hace la misma comprobación; el token viaja en una cookie `HttpOnly`, así que la pantalla no guarda nada de la sesión.

**Qué es.** El backend nunca guarda la contraseña ([2.4](#24-contraseñas-argon2id-y-logs-sin-secretos)), pero antes de llegar allá pasa por el navegador. Ahí hay dos fugas típicas: dejarla en el [almacenamiento del navegador](GLOSARIO-TECNICO.md) y escribirla en la consola.

**Por qué importa.** Lo que queda en `localStorage` lo puede leer cualquier script de la página, también uno inyectado, y sigue ahí en un celular compartido por varios vendedores. La consola termina en capturas de pantalla y reportes de errores.

**Cómo funciona aquí.**
- **`RawPassword`**, igual que en el backend: el formulario la envuelve apenas se escribe. `String`, `JSON.stringify` y la consola de Node muestran `***`; solo `reveal()` da el valor, y solo los servicios HTTP lo llaman al armar el cuerpo de la solicitud.
- El valor vive en un [`WeakMap`](GLOSARIO-TECNICO.md) del archivo y no en un campo privado (`#value`), porque las herramientas de desarrollo de Chrome sí muestran los campos privados de un objeto impreso en la consola.
- **Consola:** `no-console` en `src/app`. Las pruebas y `main.ts`, que informa un fallo al arrancar, quedan fuera.
- **Almacenamiento:** se puede usar para datos no sensibles (por ejemplo, la última sede elegida), pero solo desde `core/storage/`, con una lista cerrada de claves. ESLint rechaza `localStorage`, `sessionStorage`, `indexedDB`, `caches`, `cookieStore` y `document.cookie` en cualquier otro archivo, también como `window.localStorage` o `globalThis.localStorage`. El servicio aún no existe: lo crea la primera funcionalidad que lo necesite.
- **Prueba de principio a fin:** `readBrowserStorage(page)` devuelve todo lo que la página dejó en `localStorage`, `sessionStorage`, cookies, IndexedDB y Cache Storage. Una prueba siembra un valor en cada uno y comprueba que lo encuentra, para que el ayudante no dé un falso "vacío". Otra comprueba que la aplicación deja todo vacío. `FR-ACC-001` lo reutiliza: escribe una contraseña, inicia sesión y comprueba que no aparece.

**Por qué no buscar la palabra "password".** Un filtro por nombre se esquiva con un campo llamado `clave` o `pwd`. Es mejor cerrar la puerta (un solo lugar que guarda, con claves declaradas) que revisar lo que entra por todas.

> **Dilo así:** "En el navegador la contraseña viaja en un objeto que se imprime como `***` y solo se revela al armar la solicitud. La aplicación no escribe en la consola, y el almacenamiento del navegador solo se usa desde un servicio de `core` con claves declaradas, así que ninguna pantalla puede dejar una contraseña guardada. ESLint lo impide y una prueba en un navegador real revisa todo el almacenamiento."

**Conceptos clave:** XSS y almacenamiento accesible por scripts, `localStorage` frente a `sessionStorage` frente a cookies `HttpOnly`, lista blanca frente a lista negra, objeto que se protege a sí mismo al imprimirse, prueba de la prueba (valor sembrado).

### 4.7 Diseño para celular y estado de conexión

**Estado:** implementado (`NFR-UX-003`, [plan](planes/NFR-UX-003-frontend.md)): [`MainLayout`](../frontend/src/app/layouts/main/main.layout.ts), [`ConnectionStatusService`](../frontend/src/app/core/connection/connection-status.service.ts) y [`OfflineNoticeComponent`](../frontend/src/app/shared/components/molecules/offline-notice/offline-notice.component.ts). Lo prueban sus `*.spec.ts`, `app.spec.ts`, `src/checks/ux/online-only.spec.ts` y `e2e/mobile-online.e2e.ts`. Las pantallas de venta, pago y consulta traen su propia prueba en celular con sus requisitos funcionales.

**Qué es.** El negocio vende desde el celular y el MVP necesita conexión (SPEC). El [layout](GLOSARIO-TECNICO.md) es el marco de toda pantalla: encabezado, menú principal, franja sin conexión y el contenido de la ruta. Es un [diseño adaptable](GLOSARIO-TECNICO.md) que se piensa primero para el celular.

**Cómo funciona aquí.**
- **Menú.** Cada opción tiene un ícono SVG en línea y su nombre. Un botón de hamburguesa en el encabezado abre y cierra el menú en celular y en computador. Por debajo de 768 px, el [punto de quiebre](GLOSARIO-TECNICO.md) `md` de Bootstrap, el menú es una lista bajo el encabezado que empieza cerrada, aparece con una animación corta y se cierra al elegir una opción. Desde 768 px es una barra lateral que empieza abierta; contraída, queda angosta con solo los íconos, y el nombre de cada opción sigue en el árbol de accesibilidad y como texto emergente. El cambio de ancho dura 0,25 s, los nombres se desvanecen antes de que la barra se angoste y aparecen cuando ya hay espacio, y nada se anima si el sistema pide [menos movimiento](GLOSARIO-TECNICO.md). El botón y cada opción tienen un [área táctil](GLOSARIO-TECNICO.md) de al menos 48 px. Cada requisito agrega la opción de su pantalla con su ícono.
- **Estilo.** Las opciones van en texto oscuro y seminegrita (no como enlaces azules), con fondo al pasar el puntero y la opción activa resaltada con una franja de color. Encabezado, menú y contenido se separan del fondo gris con sombras suaves; el contenido va en una tarjeta blanca con bordes redondeados.
- **Estado de conexión.** `ConnectionStatusService` (`core/connection`) arranca con [`navigator.onLine`](GLOSARIO-TECNICO.md), escucha los eventos `online` y `offline` de la ventana y expone `online` como signal de solo lectura. Mientras es falso, el layout muestra arriba, fija al desplazarse, la franja "Sin conexión a internet. Nada se guardará hasta que vuelva la conexión.", dentro de una región `role="status"` que los lectores de pantalla anuncian.
- **Botón Guardar.** Una página puede usar `core/connection`, y solo eso de `core`, para desactivar Guardar con `!online() || saving`. ESLint lo verifica.
- **Nunca se da por guardado.** El navegador puede decir que hay conexión sin llegar al servidor. Por eso la defensa real es otra: una solicitud sin respuesta llega como `NETWORK_ERROR` ([2.5](#25-errores-de-la-api-problem-details-y-códigos-estables)), el formulario conserva lo escrito y el usuario decide reintentar con la misma clave de idempotencia ([3.6](#36-idempotencia)).
- **Sin modo sin conexión.** No hay [service worker](GLOSARIO-TECNICO.md) ni manifiesto, y nada se guarda en el navegador para enviarlo después. `online-only.spec.ts` y la prueba de principio a fin lo comprueban.

**Por qué no un modo sin conexión.** Guardar ventas en el teléfono y sincronizarlas después obliga a resolver conflictos de inventario, de caja y de numeración entre dispositivos. SPEC lo deja fuera del MVP; avisar y no dar nada por guardado es más simple y no engaña al usuario.

**Por qué un menú con hamburguesa y no una barra inferior.** Una barra inferior cabe con 4 o 5 opciones, y el MVP tendrá unos 8 módulos. La lista desplegable crece sin achicar los botones. En computador, la barra angosta con íconos deja más espacio a tablas y formularios sin esconder la navegación.

**Por qué íconos SVG en línea y no una biblioteca de íconos.** Hoy hay pocos íconos; dibujarlos como trazos de 24 × 24 evita una dependencia nueva y un archivo de fuente. Si llegan a ser muchos, se evalúa Bootstrap Icons.

> **Dilo así:** "La interfaz se diseña primero para el celular: botón de hamburguesa que abre y cierra el menú, lista desplegable en celular y barra lateral desde 768 px, con áreas táctiles de 48 px. Un servicio expone el estado de conexión como signal, el layout avisa mientras no hay red y nada se da por guardado sin la respuesta del servidor. No hay modo sin conexión: es una decisión de alcance, no un olvido."

**Conceptos clave:** diseño primero para celular, puntos de quiebre, área táctil mínima, barra lateral contraída a íconos, `prefers-reduced-motion`, `navigator.onLine` y sus límites, región viva (`aria-live`), por qué un modo sin conexión es un problema de sincronización.

### 4.8 Atomic design en los componentes

**Estado:** implementado ([ADR-008](adr/ADR-008-atomic-design-frontend.md), con el frontend de `FR-ACC-002`, [plan](planes/FR-ACC-002-frontend.md)): los átomos [`AlertComponent`](../frontend/src/app/shared/components/atoms/alert/alert.component.ts), [`ButtonComponent`](../frontend/src/app/shared/components/atoms/button/button.component.ts), [`IconButtonComponent`](../frontend/src/app/shared/components/atoms/icon-button/icon-button.component.ts) (desde `FR-ACC-001`), [`LoadingOverlayComponent`](../frontend/src/app/shared/components/atoms/loading-overlay/loading-overlay.component.ts) (desde `FR-ACC-003`) y [`TextInputComponent`](../frontend/src/app/shared/components/atoms/text-input/text-input.component.ts); las moléculas [`FormFieldComponent`](../frontend/src/app/shared/components/molecules/form-field/form-field.component.ts), [`PasswordFieldComponent`](../frontend/src/app/shared/components/molecules/password-field/password-field.component.ts) y `OfflineNoticeComponent`; los organismos de `access` (`PasswordRulesComponent`, `ResetPasswordFormComponent`, `ForgotPasswordFormComponent` y `SignInFormComponent`), y las reglas de `eslint.config.js`. Lo prueban sus `*.spec.ts`, `layer-naming.spec.ts` y `module-boundaries.spec.ts`.

**Qué es.** [Atomic design](GLOSARIO-TECNICO.md) arma la interfaz en cinco niveles, cada uno con los de abajo: [átomos](GLOSARIO-TECNICO.md) (un botón), [moléculas](GLOSARIO-TECNICO.md) (un campo con su etiqueta y su error), [organismos](GLOSARIO-TECNICO.md) (un formulario completo), [plantillas](GLOSARIO-TECNICO.md) (los layouts) y páginas.

**Cómo funciona aquí.**
- Átomos y moléculas viven solo en `shared/components`, porque no conocen ningún módulo. Un organismo que usa el modelo de un módulo vive en la carpeta de su página (`features/<module>/pages/<page>/components/organisms`) o, si lo usan varias páginas, en el `shared` del módulo; uno genérico, en `shared/components/organisms`. El criterio es **de quién sabe** la pieza: `shared` no puede importar `features`.
- Cada componente recibe un solo objeto `Args` y emite eventos ([4.2](#42-clean-architecture-en-el-frontend)). El estado sigue en la página: un campo muestra el valor que recibe y avisa cada cambio.
- Lo transversal se resuelve una vez: el botón mide 48 px ([4.7](#47-diseño-para-celular-y-estado-de-conexión)) y muestra "Guardando…" con un indicador de carga mientras su acción está en curso; una acción que cierra la pantalla, como cerrar sesión, la cubre con `LoadingOverlayComponent`; un aviso de error tiene `role="alert"`; un campo con error enlaza su mensaje con `aria-describedby`; el campo de contraseña tiene un ícono de ojo al final, dentro del campo, para mostrar lo escrito y volver a ocultarlo (`IconButtonComponent`, con `aria-label` y `aria-pressed` porque no tiene texto visible).
- ESLint verifica las carpetas y que ningún nivel use uno superior. Dentro de un mismo nivel no lo distingue; eso queda para la revisión de código.

**Por qué no los cinco niveles dentro de cada módulo.** Un átomo o una molécula casi nunca necesita el modelo de un módulo; esas carpetas quedarían vacías o repetirían piezas de `shared`.

**Por qué los layouts no se renombran a `templates`.** Ya son la plantilla de atomic design, y en Angular "template" es también el HTML de un componente; renombrar solo confundiría.

> **Dilo así:** "Los componentes siguen atomic design: átomos y moléculas genéricos en `shared`, organismos en el módulo que conocen y los layouts como plantillas. Cada nivel solo usa los de abajo, y ESLint lo verifica. Así un botón o un campo accesible y de tamaño táctil se hace una vez y todas las pantallas lo reutilizan."

**Conceptos clave:** atomic design (Brad Frost), composición de componentes, componentes de presentación, sistema de diseño, accesibilidad (`aria-describedby`, `role="alert"`, `aria-pressed`), dependencias dirigidas entre niveles.

### 4.9 Ambientes del frontend al compilar

**Estado:** implementado con el frontend de `FR-ACC-002` (revisión del responsable, 2026-12-16, [plan](planes/FR-ACC-002-frontend.md)): [`APP_ENVIRONMENT`](../frontend/src/app/core/config/app-environment.ts), los [archivos de entorno](../frontend/src/app/core/config/environments/environment.ts) y [`BusinessTitleStrategy`](../frontend/src/app/core/config/business-title.strategy.ts). Lo prueban sus `*.spec.ts`, los de las páginas y layouts y `module-boundaries.spec.ts`.

**Qué es.** Un [archivo de entorno](GLOSARIO-TECNICO.md) por [ambiente](GLOSARIO-TECNICO.md) (`dev`, `qa`, `pdn`) con los valores que cambian entre ellos, como el nombre del negocio. Angular elige cuál incluir al compilar.

**Cómo funciona aquí.**
- `core/config/environments/environment.ts` es el de `dev` (`ng serve` y las pruebas); `angular.json` lo reemplaza con `environment.qa.ts` en `ng build --configuration qa` y con `environment.pdn.ts` en `ng build --configuration production`.
- El código nunca importa el archivo: inyecta `APP_ENVIRONMENT`, que por defecto lo entrega. Así una prueba puede dar otro nombre del negocio y comprobar que la pantalla no lo tiene escrito a mano.
- Layouts y páginas muestran `businessName`; `BusinessTitleStrategy` lo agrega al título de cada ruta en la pestaña (`Recupera tu contraseña · Hielos G&M`).
- Solo `pages`, `layouts` y `core` pueden usar `core/config`; ESLint lo verifica.

**Por qué al compilar y no un archivo que se lee al arrancar.** Es lo que trae Angular, no agrega una solicitud antes de mostrar la pantalla y no hay secretos que proteger: todo lo del frontend llega al navegador. La contra es que cambiar un valor exige compilar de nuevo; si un día se necesita cambiarlo sin compilar, se evalúa un `config.json` en el despliegue.

**Limitación.** El `<title>` estático de `index.html` sigue diciendo "Hielos G&M" hasta que termina la primera navegación; `index.html` no pasa por los archivos de entorno.

> **Dilo así:** "Los valores por ambiente del frontend están en archivos de entorno que Angular cambia al compilar con `fileReplacements`. El código los lee por un `InjectionToken`, así las pruebas pueden cambiarlos, y ninguna plantilla tiene el nombre del negocio escrito a mano."

**Conceptos clave:** `fileReplacements`, configuraciones de build de Angular, `InjectionToken` con `factory`, `TitleStrategy`, configuración en tiempo de compilación frente a tiempo de ejecución.

---

### 4.10 Sesión en el navegador: memoria, guards e interceptor

**Estado:** implementado con el frontend de `FR-ACC-003` ([ADR-009](adr/ADR-009-autenticacion-y-sesion.md#6-sesión-en-cada-solicitud-y-cierre-fr-acc-003), [plan](planes/FR-ACC-003-frontend.md)): [`CurrentSessionService`](../frontend/src/app/core/session/current-session.service.ts), [`sessionRequiredGuard`](../frontend/src/app/core/guards/session-required.guard.ts), [`noSessionGuard`](../frontend/src/app/core/guards/no-session.guard.ts), [`sessionExpiredInterceptor`](../frontend/src/app/core/interceptors/session-expired.interceptor.ts), [`SessionEndedNotice`](../frontend/src/app/shared/model/session-ended-notice.model.ts) y el botón "Cerrar sesión" de [`MainLayout`](../frontend/src/app/layouts/main/main.layout.ts). Lo prueban sus `*.spec.ts`, `main.layout.spec.ts`, `sign-in.page.spec.ts`, `access.routes.spec.ts` y [`e2e/session.e2e.ts`](../frontend/e2e/session.e2e.ts).

**Qué es.** La forma en que la aplicación sabe si hay una [sesión](GLOSARIO-TECNICO.md) sin leer la cookie: la pide al backend, la guarda en memoria mientras dura y protege las rutas con [guards](GLOSARIO-TECNICO.md).

**Cómo funciona aquí.**
- `CurrentSessionService` guarda la sesión (`UserSession`: usuario, roles y vencimiento) en un [signal](GLOSARIO-TECNICO.md). No usa el almacenamiento del navegador: al recargar, la memoria se vacía y la sesión se lee de nuevo con `GET /auth/session`.
- `sessionRequiredGuard` protege todo lo que abre `MainLayout`. Con una sesión vigente en memoria entra de inmediato; si no, pregunta al backend y, sin sesión, abre `/auth/login`. `noSessionGuard` hace lo contrario en `/auth/login` y `/auth/forgot-password`: con sesión, lleva a `/`. Los enlaces del correo abren siempre.
- La sesión dura 24 horas fijas, así que el servicio programa un temporizador hasta `expiresAt`. Al cumplirse, pregunta al backend; si responde `SESSION_INVALID`, vuelve al ingreso y no deja la pantalla abierta con datos.
- `sessionExpiredInterceptor` atiende el 401 `SESSION_INVALID` de cualquier otra ruta de la API: la sesión se cerró en otro equipo, se restableció la contraseña o venció entre dos solicitudes. Las lecturas de la propia sesión van marcadas (`SESSION_CHECK`), y las atiende quien preguntó.
- Cuando la sesión termina sola, el ingreso muestra el `detail` del backend, que llega en el [estado de la navegación](GLOSARIO-TECNICO.md). Cerrar sesión desde el encabezado llama a `POST /auth/logout` y abre el ingreso sin aviso.
- Con red lenta, la pantalla nunca queda a medias: "Ingresando…" sigue hasta que la pantalla principal termina de leer la sesión, y tras cerrar sesión el ingreso abre sin volver a preguntar al backend (`knowsThereIsNoSession()`). Mientras se ingresa o se cierra la sesión, una capa de carga cubre la pantalla y el resto del layout queda `inert`, así que ni el ratón ni el teclado pueden usar otro control ni enviar nada al backend.

**Por qué en memoria y no en `localStorage`.** Lo que se guarda en el navegador sobrevive al cierre y lo lee cualquier script de la página. Lo único que prueba la sesión es la cookie `HttpOnly`, y el backend la revisa en cada solicitud; guardar una copia del usuario solo ahorraría una solicitud al recargar, a cambio de mostrar datos de una sesión que quizá ya no sirve.

**Por qué un temporizador además del interceptor.** El interceptor solo actúa cuando la pantalla llama a la API. En un equipo compartido, una pantalla quieta seguiría mostrando datos después de vencer la sesión. El temporizador pregunta al backend en vez de cerrar por su cuenta, así que un reloj desajustado en el equipo no cierra antes de tiempo.

**Por qué los guards viven en `core`.** Los usan `app.routes.ts` y las rutas de un módulo, y un módulo no puede importar otro. Por eso la sesión es transversal, como la conexión o los errores, y ESLint solo deja que las rutas usen `core/guards`, no el resto de `core`.

> **Dilo así:** "El frontend nunca lee el token: la cookie es HttpOnly. Al cargar, un guard le pregunta al backend quién es el usuario y lo guarda en memoria; sin sesión, va al ingreso, y con sesión el ingreso te devuelve al inicio. Al llegar el vencimiento preguntamos de nuevo, y un interceptor atiende el 401 de cualquier solicitud, así la pantalla no queda abierta con una sesión que ya no sirve."

**Conceptos clave:** guards funcionales (`CanActivateFn`, `RedirectCommand`), interceptores funcionales, `HttpContextToken`, estado en memoria con signals, estado de la navegación, la sesión como dato transversal, defensa en profundidad (el backend decide y el frontend solo refleja).

---

### 4.11 Opciones según el rol: ocultar en el frontend, decidir en el backend

**Estado:** implementado con el frontend de `FR-ORG-003` ([ADR-001, precisión del 2026-12-18](adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture), [plan](planes/FR-ORG-003-frontend.md)): [`UserSession.hasOrganizationRole`](../frontend/src/app/shared/model/user-session.model.ts), [`RoleName`](../frontend/src/app/shared/model/role-name.model.ts), [`administratorRequiredGuard`](../frontend/src/app/core/guards/administrator-required.guard.ts), el menú de [`MainLayout`](../frontend/src/app/layouts/main/main.layout.ts) y la página de sedes ([`SitesPage`](../frontend/src/app/features/organization/pages/sites/sites.page.ts)). Lo prueban `user-session.model.spec.ts`, `administrator-required.guard.spec.ts`, `main.layout.spec.ts`, `organization.routes.spec.ts`, `app.spec.ts` y [`e2e/sites.e2e.ts`](../frontend/e2e/sites.e2e.ts).

**Qué es.** El frontend usa los roles de la sesión en memoria para no mostrar lo que el usuario no puede usar: una opción del menú pide un rol y solo aparece si la sesión lo tiene, y la ruta tiene un [guard](GLOSARIO-TECNICO.md) que la cierra a los demás.

**Cómo funciona aquí.**
- `UserSession.hasOrganizationRole(RoleName.ADMINISTRATOR)` es la única regla: el rol con ese nombre y alcance de organización. Un rol de sede con el mismo nombre no cuenta.
- El menú de `MainLayout` es un `computed` sobre la sesión: si la sesión cambia o se olvida, la opción "Sedes" aparece o desaparece sin recargar.
- `administratorRequiredGuard` corre después de `sessionRequiredGuard`. Sin el rol devuelve a `/` y la página no llega a pedir nada a la API.
- El backend sigue respondiendo 403 `ACCESS_DENIED`; la página lo muestra como cualquier otro error, con el `detail` en español.

**Por qué no basta con ocultar.** Cualquiera puede llamar a la API sin la pantalla. Ocultar la opción evita confusión y solicitudes inútiles, pero la seguridad vive en el caso de uso del backend ([defensa en profundidad](GLOSARIO-TECNICO.md)).

**Por qué un guard sin argumentos.** Un `organizationRoleGuard('ADMINISTRATOR')` serviría para cualquier rol, pero obligaría a `<module>.routes.ts` a escribir el nombre del rol como texto suelto o a importar `shared/model`, que la regla de límites no le permite. Cuando lleguen los permisos del catálogo (`FR-ACC-007`) se decidirá un guard general.

> **Dilo así:** "El frontend lee los roles que ya tiene en memoria y oculta lo que no puedes usar: el menú solo muestra Sedes al Administrador y un guard te devuelve al inicio si escribes la ruta a mano. Pero eso es comodidad, no seguridad: el backend revisa el rol en cada solicitud y responde 403."

**Conceptos clave:** guards funcionales, menú derivado de un signal (`computed`), defensa en profundidad, 403 frente a ocultar, alcance de organización frente a alcance de sede.

---

## 5. Calidad y pruebas

### 5.1 Convenciones como código en el backend: Checkstyle y ArchUnit

**Estado:** implementado (`NFR-MNT-001`, parte backend); 32 pruebas.

**El problema que resuelve.** Acordamos reglas: código en inglés, Clean Architecture y sufijos por capa. Si esas reglas solo viven en un documento, con el tiempo alguien las rompe sin darse cuenta. Por eso son **reglas automáticas**: cada `./gradlew build` falla si alguien las viola. Esto se conoce como *architecture as code* o *fitness functions*.

**Las dos herramientas.**
- **Checkstyle** ([configuración](../backend/config/checkstyle/checkstyle.xml)) lee el código fuente como texto y revisa estilo e idioma: sin tildes ni `ñ` en los nombres, sin palabras comunes en español como `venta` o `cliente`, sangría de 4 espacios, sin `import *` y líneas de hasta 120 caracteres. Los textos entre comillas no se revisan, porque ahí van los mensajes en español para el usuario.
- **ArchUnit** analiza las clases ya compiladas y revisa la arquitectura: en qué paquete está cada clase y cómo se llama. Por ejemplo, que todo caso de uso esté en `usecase`, termine en `UseCase` y tenga un solo método público `execute`, o que en `entrypoint` solo haya `RouterRest`, `Handler`, `Request` y `Response`, y nunca `@RestController`. Checkstyle no puede hacer esto porque no entiende paquetes ni anotaciones.

**¿Por qué hay tantos archivos en `test/`?** Porque **una regla también hay que probarla**. Si solo corres la regla sobre el código actual y no encuentra nada, no sabes si el código está bien o si la regla no funciona. Hoy casi no hay código, así que pasaría siempre. Por eso se usan **fixtures**, código de ejemplo creado solo para las pruebas:
- `conventionsfixture/` es un mini módulo de ventas inventado, con la estructura del scaffold y clases **correctas** (`SaleRepository`, `RegisterSaleUseCase`, `SaleR2dbcAdapter`, `SalesHandler`) y clases **incorrectas a propósito** (un `RegisterSaleService`, un paquete `service`).
- `resources/nfr-mnt-001/checkstyle/` tiene archivos con un error cada uno (un identificador en español, una `ñ`, un comentario con tilde).

Cada prueba hace esto: "le paso este ejemplo malo a la regla y espero que falle", y "le paso el bueno y espero que pase". Si alguien rompe la regla, por ejemplo al borrar una línea del XML de Checkstyle, la prueba se pone en rojo.

**Las pruebas.**
- `LanguageAndStyleRulesTests` (15 pruebas): ejecuta Checkstyle sobre cada archivo de ejemplo.
- `LayerNamingRulesTests` (36 pruebas desde el 2026-12-16): ejecuta ArchUnit sobre el módulo inventado.
- `ModuleBoundaryRulesTests` (24 pruebas, `NFR-MNT-002`): aplica `ModuleBoundaryRules` a `modulesfixture/`, con dos módulos (`sales` e `inventory`) que solo se hablan por sus casos de uso y ejemplos de cada dependencia prohibida.
- `ScaffoldLocation`: lee del paquete de cada clase su capa, su tecnología y su módulo; lo usan las tres reglas.
- `LayerNamingRules`: define las reglas de ArchUnit; se reutilizan en las pruebas y contra el código real.
- Desde `NFR-DATA-002`, `TransactionRulesTests` (18 pruebas) aplica `TransactionRules` con el mismo patrón y los ejemplos de `transactionrulesfixture/`: `@Transactional` en cada caso de uso, nunca en `drivenadapter` ni `entrypoint`, y sin suscripciones propias en el código de producción (ver [3.5](#35-transacciones-y-concurrencia)).

**Límite honesto.** La lista de palabras en español es una heurística: no reemplaza la revisión de código. Las reglas de **dependencias** entre capas (quién puede importar a quién) son de `NFR-MNT-002`, no de este requisito; desde el scaffold, Gradle las impone al compilar y `ModuleBoundaryRules` las repite para los ejemplos y para los límites entre módulos.

> **Dilo así:** "Las convenciones no dependen de la disciplina del equipo: están codificadas como pruebas. Checkstyle cubre estilo e idioma, y ArchUnit cubre capas y nombres de la arquitectura. Además, las reglas tienen sus propias pruebas con fixtures positivos y negativos, así que sabemos que detectan violaciones y no solo que el código actual pasa. Todo corre en el build, entonces una violación nunca llega a producción."

**Conceptos clave:** *fitness functions*, fixtures, pruebas positivas y negativas, *shift-left*, análisis estático del texto (Checkstyle) frente a análisis del bytecode (ArchUnit).

### 5.2 Convenciones como código en el frontend: ESLint, cspell y Prettier

**Estado:** implementado (`NFR-MNT-001` y `NFR-MNT-002`, parte frontend); 159 pruebas en total en el frontend.

**Qué es.** El mismo principio que en el backend, con las herramientas del ecosistema JavaScript. `npm run lint` corre las tres, y `npm run verify` empieza por él.

- **ESLint** ([configuración](../frontend/eslint.config.js)): nombres en `camelCase`, `PascalCase` o `UPPER_CASE` según el tipo, solo ASCII, selectores con prefijo `app`, y reglas recomendadas de TypeScript, plantillas y accesibilidad.
- **Regla propia de capas** ([`eslint-rules/layer-naming.js`](../frontend/eslint-rules/layer-naming.js)): verifica carpetas permitidas y nombres de archivo y clase (`*.use-case.ts` con clase `*UseCase`, `<module>.config.ts` con `provide<Module>Feature()`). La regla no tiene la lista de carpetas: lee una **tabla** declarada en `eslint.config.js`. Así, cambiar la arquitectura es editar datos, no lógica.
- **Un solo export por modelo** ([`eslint-rules/single-model-export.js`](../frontend/eslint-rules/single-model-export.js)): cada `*.model.ts` exporta una sola clase o un solo enum, sin tipos, constantes ni funciones sueltas; lo que la clase necesita va dentro como `private static`. Así cada archivo del modelo es un concepto y se encuentra por su nombre.
- **`eslint-plugin-boundaries`** (en `eslint.config.js`): verifica **qué puede importar cada capa** según la tabla de ADR-001. Cada carpeta de un módulo *captura* el nombre del módulo, y una dependencia entre capas solo se permite si origen y destino capturan el mismo módulo; así `sales` nunca usa archivos de `stock`. La política por defecto es rechazar: lo que no está en la tabla falla.
- **cspell** ([configuración](../frontend/cspell.json)): corrector ortográfico con diccionario en inglés para identificadores y comentarios, y en español para el texto visible de las plantillas. Ignora los textos entre comillas.
- **Prettier**: formato uniforme, para que las revisiones de código hablen de lógica y no de espacios. `eslint-config-prettier` apaga las reglas de ESLint que chocarían con él.

**Cómo se prueban.** Igual que en el backend: `naming-review.spec.ts`, `layer-naming.spec.ts` y `single-model-export.spec.ts` le pasan a las reglas código bueno y malo y esperan el resultado correcto, y además corren la revisión sobre el proyecto completo. `module-boundaries.spec.ts` escribe un proyecto de ejemplo en una carpeta temporal, con un archivo por cada flecha permitida y por cada error, y lo revisa con la configuración real; así el repositorio no guarda archivos incorrectos a propósito.

**Dónde viven estas pruebas.** Las pruebas que revisan el proyecto, y no la aplicación, están en `src/checks/<topic>/`: `conventions` (las de arriba), `quality` (cobertura, Playwright y verificación automática), `setup` (configuración) y `contracts` (código frente a OpenAPI). En la raíz de `src/` solo quedan `main.ts`, `main.spec.ts` e `index.html`, más `app/` y `styles/`. `source-layout.spec.ts` falla si aparece un archivo suelto ([ADR-001, sección 2](adr/ADR-001-arquitectura-base.md#frontend)). Separar "pruebas de la aplicación" de "pruebas del proyecto" deja ver de un vistazo qué protege el código y qué protege las reglas del repositorio.

> **Dilo así:** "En el frontend, ESLint, una regla propia de capas, cspell y Prettier aplican las mismas convenciones que el backend. La regla de capas es dirigida por datos: la arquitectura está declarada en una tabla, y la regla y la tabla tienen sus propias pruebas. Los límites entre módulos los verifica `eslint-plugin-boundaries` con política de rechazo por defecto, y la carga diferida se exige permitiendo solo `import()` dinámico hacia las rutas de cada módulo."

**Conceptos clave:** regla personalizada de ESLint, configuración dirigida por datos, linter frente a formateador, fitness function, política *deny by default*.

### 5.3 Pruebas primero

**Estado:** práctica en uso; cada plan en `docs/planes/` lo registra.

**Qué es.** En cada requisito se escriben las pruebas **antes** de la implementación, y se comprueba que **fallan**. Solo entonces se implementa hasta que pasen. Por ejemplo, en `NFR-MNT-001` backend, 33 de 39 pruebas fallaron antes de crear la configuración de Checkstyle y las reglas de ArchUnit.

**Por qué ver la prueba fallar.** Una prueba que nunca falló puede estar mal escrita y pasar siempre. En `NFR-FE-001` pasó exactamente eso: la prueba de compilación estricta pasaba sin compilar el archivo, por una diferencia de separadores de ruta en Windows. Se detectó y corrigió.

> **Dilo así:** "Escribimos la prueba primero y la vemos fallar; si nunca la vimos en rojo, no sabemos si prueba algo. Cada requisito queda trazado de criterio de aceptación a prueba en su plan."

**Conceptos clave:** TDD (rojo, verde, refactor), criterio de aceptación, falso positivo en pruebas, trazabilidad.

### 5.4 Cobertura: 80 % mínimo y 100 % como meta

**Estado:** implementado en el backend (`NFR-TST-001`): [regla](../backend/gradle/coverage.gradle.kts), `CoverageGateTests` y `TestTraceabilityRulesTests`. Implementado en el frontend (`NFR-TST-002`): [regla](../frontend/jest.config.js), `coverage-gate.spec.ts` y `main.spec.ts`.

**Qué es.** La cobertura mide qué porcentaje de líneas y de ramas ejecutan las pruebas. JaCoCo la mide sobre **todo** el código de producción del backend, sin excluir clases. El build falla por debajo de **80 %** de líneas o de ramas; entre 80 % y 100 % pasa, pero muestra una advertencia con el enlace al reporte. El 100 % es la meta.

**Por qué 80 % y no 100 %.** Un 100 % obligatorio empuja a escribir pruebas que solo repiten la implementación para cubrir código de infraestructura, o a excluir clases para llegar al número. Un mínimo de 80 % en todo el código detecta lo que quedó sin probar y deja margen para casos que no vale la pena forzar. La meta sigue siendo 100 %: la advertencia la recuerda en cada build. La regla se cambió el 2026-12-07; antes exigía 100 % solo en `model` y `usecase` ([plan de NFR-TST-001](planes/NFR-TST-001-backend.md)).

**Por qué ramas y no solo líneas.** `return a && b && c;` es una sola línea, pero tiene seis ramas: una prueba con `true, true, true` cubre la línea y deja sin probar tres caminos de falso. La cobertura de ramas es la que delata una condición sin probar.

**Cómo se prueba la regla.** Igual que las convenciones ([5.1](#51-convenciones-como-código-en-el-backend-checkstyle-y-archunit)): una regla que nunca vimos fallar no prueba nada. `CoverageGateTests` copia un proyecto de ejemplo a una carpeta temporal y lo construye con el wrapper de Gradle en otro proceso, aplicando el mismo archivo de la regla. Hay cuatro escenarios: 100 % (pasa sin advertencia), justo 80 % de líneas (pasa con advertencia), 73 % de líneas (falla) y 78 % de ramas (falla). Además, comprueba que el archivo de la regla no excluya clases.

**Trazabilidad.** El criterio también pide que cada criterio de aceptación tenga al menos una prueba. `TestTraceabilityRules`, con ArchUnit, exige que el nombre visible de cada prueba empiece con un ID que exista en `docs/requisitos/`, por ejemplo `NFR-TST-001: ...`. Así la tabla "criterio → prueba" de cada plan se puede revisar en los reportes de pruebas, y un ID mal escrito rompe el build.

**`main` también se prueba.** Con la cobertura sobre todo el código, el `main` de la clase principal (hoy `MainApplication`) dejaba el backend en 33 % de líneas. `ApplicationMainTests` arranca la aplicación por `main`, guarda el contexto con un *hook* de `SpringApplication` y lo cierra al terminar.

**En el frontend.** Jest aplica la misma regla con `coverageThreshold` en `frontend/jest.config.js`: 80 % de líneas y de ramas de todo el proyecto. Dos detalles importan:

- **`collectCoverageFrom`.** Sin él, Jest solo mide los archivos que alguna prueba carga, y un archivo olvidado no baja el porcentaje porque ni aparece. Con `src/**/*.ts` (salvo las pruebas), la regla propia de ESLint y los archivos de configuración, todo archivo cuenta, aunque ninguna prueba lo toque. `src/main.ts` también se mide: `main.spec.ts` arranca la aplicación por ahí y prueba el caso en que el arranque falla.
- **`verify` mide la cobertura.** `npm run verify` ejecuta `ng test --coverage`; sin `--coverage`, Jest no calcula nada y el umbral no se revisa.

La regla se prueba como en el backend: `coverage-gate.spec.ts` ejecuta Jest en otro proceso sobre un proyecto de ejemplo (`frontend/tests/nfr-tst-002/coverage-fixture/`) que importa el mismo umbral. Hay cuatro escenarios: 75 % de líneas (falla), 78 % de ramas (falla), justo 80 % (pasa) y 100 % (pasa). Jest no tiene una advertencia por debajo de la meta, como la del backend; el porcentaje queda en la tabla que imprime al final.

> **Dilo así:** "Medimos cobertura de líneas y ramas sobre todo el backend con JaCoCo. El build falla por debajo de 80 % y advierte por debajo de 100 %, que es la meta. No excluimos clases para llegar al número, y la propia regla tiene pruebas que la ven fallar. Además, cada prueba lleva el ID del requisito que demuestra, y una regla de ArchUnit lo verifica contra los documentos."

**Conceptos clave:** cobertura de líneas frente a ramas, umbral de cobertura, pirámide de pruebas, prueba unitaria frente a integración, JaCoCo, trazabilidad, *quality gate*.

### 5.5 Testcontainers en lugar de H2

**Estado:** implementado desde `NFR-DATA-002`: [`PostgresTestConfiguration`](../backend/applications/app-service/src/test/java/co/hielosgm/PostgresTestConfiguration.java) levanta un solo contenedor `postgres:18-alpine` para toda la ejecución y lo conecta con `@ServiceConnection`. Lo usan `BackendStartupTests`, `TimeConfigurationTests`, `TransactionalConsistencyTests` y `ApplicationMainTests`. Este último arranca la aplicación con `main` y le pasa la dirección del contenedor en `DB_URL`, `DB_USER` y `DB_PASSWORD`, como en producción.

**Qué es.** Testcontainers levanta un PostgreSQL real en un contenedor Docker durante las pruebas de integración y lo destruye al terminar.

**Cómo funciona aquí.**
- Cada prueba de Spring agrega `@Import(PostgresTestConfiguration.class)`. `@ServiceConnection` da la dirección, el usuario y la contraseña a R2DBC y a Flyway sin escribir propiedades.
- El contenedor es uno solo para todos los contextos de Spring: arranca una vez (unos segundos) y no se detiene cuando un contexto se cierra.
- `applications/app-service/src/test/resources/config/application.yml` da a las variables una dirección que no existe, solo para que la configuración cargue: si una prueba la usara por error, fallaría en lugar de pasar en silencio.
- Las tablas de ejemplo de `NFR-DATA-002` se crean con una migración de prueba y en sus propios esquemas, así no se mezclan con las migraciones reales.

**Por qué no H2 u otra base en memoria.** H2 difiere de PostgreSQL en tipos, bloqueos y restricciones. Una prueba de concurrencia o de `SELECT ... FOR UPDATE` que pasa en H2 no garantiza nada en producción.

> **Dilo así:** "Las pruebas de integración corren contra PostgreSQL real con Testcontainers, no contra H2, porque lo que más nos importa probar (bloqueos, restricciones, tipos exactos) es justo lo que una base en memoria simula mal. Un solo contenedor compartido mantiene la suite rápida."

**Conceptos clave:** paridad de entornos, prueba de integración, contenedor efímero, contenedor compartido (*singleton container*), *service connection*.

### 5.6 Pruebas de principio a fin con Playwright

**Estado:** infraestructura implementada (`NFR-TST-002`): [configuración](../frontend/playwright.config.ts), `e2e/app-shell.e2e.ts` y `e2e-setup.spec.ts`. Las pruebas de vender, cobrar, producir y cerrar la migración se escriben con cada requisito funcional (`FR-COM-006`, `FR-FIN-003`, `FR-INV-001` y `FR-MIG-006`).

**Qué es.** Playwright abre la aplicación en un navegador real y actúa como un usuario: entra a una dirección, busca elementos por su rol y su texto, y comprueba lo que ve. Es la punta de la pirámide de pruebas: pocas, lentas y las más parecidas al uso real.

**Cómo funciona aquí.** `npm run e2e` ejecuta `playwright test`. La configuración levanta `ng serve` en el puerto 4300, para no chocar con `npm start` en el 4200, y corre cada prueba dos veces: en Chromium de escritorio y en Chromium emulando un celular (Pixel 7), porque el negocio vende desde el celular (`NFR-UX-003`). En un equipo de desarrollo reutiliza un servidor que ya esté corriendo; en verificación automática (`CI`) arranca uno nuevo, reintenta una vez y rechaza las pruebas marcadas con `.only`. Los archivos se llaman `*.e2e.ts` para que Jest no los tome como pruebas unitarias. `npm run verify` termina con `npm run e2e`.

**Prueba de humo.** Hoy no hay flujos que probar, así que `app-shell.e2e.ts` solo comprueba que la aplicación abre, muestra el encabezado y el texto en español, no deja errores en la consola y vuelve al inicio desde una dirección desconocida. Sirve para demostrar que la infraestructura funciona: se comprobó que falla si se cambia el encabezado.

**Por qué Playwright.** Lo fija la ficha de `NFR-TST-002`. Frente a Cypress, maneja varios navegadores y emulación de celular desde la misma configuración, corre pruebas en paralelo sin pagar un servicio y espera solo a que los elementos estén listos, lo que evita pausas fijas.

**Cómo se prueba la configuración.** `e2e-setup.spec.ts` carga la configuración real dentro de Jest y comprueba la carpeta, el puerto, los dos dispositivos y el cambio de comportamiento con `CI`. Playwright no carga dentro de jsdom, así que la prueba lee la lista real de dispositivos en otro proceso de Node.

> **Dilo así:** "Las pruebas unitarias y de componentes corren en Jest y cuentan para la cobertura. Los flujos críticos se prueban de principio a fin con Playwright, en escritorio y en celular emulado. Hoy solo hay una prueba de humo; cada requisito funcional crítico agrega la suya."

**Conceptos clave:** pirámide de pruebas, prueba de principio a fin, prueba de humo, selectores por rol, esperas automáticas, pruebas inestables (*flaky*).

### 5.7 Verificación automática (CI)

**Estado:** implementado (`NFR-TST-003`, [ADR-002](adr/ADR-002-verificacion-automatica.md)): [flujo de trabajo](../.github/workflows/verify.yml), `ContinuousVerificationRulesTests` en el backend y `continuous-verification.spec.ts` en el frontend. El ruleset sobre `main` está activo y se demostró en GitHub: en el PR #1, una prueba del backend rota a propósito dejó el check `backend` en rojo y GitHub bloqueó la integración ([plan](planes/NFR-TST-003-backend.md#demostración-en-github)). Los dos primeros intentos fallaron por otras causas (el permiso de `gradlew` y archivos fuente ignorados por git), y eso enseñó algo: una demostración vale solo si el check falla por la razón que se quiere probar, así que hay que leer el log y no solo ver el rojo.

**Qué es.** Cada pull request y cada push a `main` disparan en GitHub Actions dos jobs en paralelo: `backend` ejecuta `./gradlew build` y `frontend` ejecuta `npm ci`, la instalación de Chromium y `npm run verify`. Son los mismos comandos de local, así que la integración continua no tiene reglas propias: compilar, probar y medir la cobertura de 80 % ya están en esos comandos ([5.4](#54-cobertura-80--mínimo-y-100--como-meta)).

**Cómo se impide integrar.** Un check en rojo no bloquea nada por sí solo. Lo que bloquea es un ruleset sobre `main` que exige pull request y los checks obligatorios `backend` y `frontend`. Por eso los ids y nombres de los jobs están fijos: si alguien renombra un job, el check obligatorio queda esperando un resultado que nunca llega. El ruleset vive en GitHub, no en el repositorio, y en un repositorio privado con el plan gratuito GitHub no lo aplica.

**Por qué sin atajos.** Hay tres formas comunes de debilitar una verificación sin que se note: filtrar por rutas (`paths`), con lo que un check obligatorio no corre; marcar un paso con `continue-on-error`; o terminar un comando con `|| true`. Las dos pruebas leen el flujo de trabajo real y rechazan las tres, además de un disparador faltante o un comando cambiado (`./gradlew test` en lugar de `build` se saltaría Checkstyle y la cobertura). Es la misma idea de [5.1](#51-convenciones-como-código-en-el-backend-checkstyle-y-archunit): la configuración también es código y también se prueba.

**Detalles que importan.**

- `concurrency` con `cancel-in-progress` cancela la ejecución anterior de la misma rama cuando llega un commit nuevo.
- `permissions: contents: read`: el flujo solo puede leer el repositorio.
- Java sale de Temurin 25 y Node de `frontend/.nvmrc`, el mismo archivo que usa el equipo; el caché de Gradle y de npm acelera las ejecuciones siguientes.
- `CI=true` cambia el comportamiento de Playwright ([5.6](#56-pruebas-de-principio-a-fin-con-playwright)), y si el job falla su reporte queda como artefacto.
- YAML 1.1, el que lee SnakeYAML, interpreta la clave `on` como el booleano `true`; la regla del backend lo tiene en cuenta.
- En Linux, `./gradlew` necesita el permiso de ejecución guardado en git (`100755`). En Windows, git usa `core.fileMode=false` y ese permiso se pierde sin avisar: pasó en el primer commit de la verificación, y el job `backend` falló con `Permission denied` antes de compilar. Desde entonces, `ContinuousVerificationRulesTests` comprueba el modo con `git ls-files -s` y falla en local con la instrucción para corregirlo.
- La verificación automática solo ve lo que git rastrea. Una regla `out/` sin anclar en `backend/.gitignore`, pensada para la salida de IntelliJ, ignoraba todos los paquetes `port/out`: en local compilaba y en GitHub faltaban 11 archivos. La regla quedó anclada (`/out/`), y una prueba en cada proyecto (`git ls-files --others --ignored --exclude-standard`) falla si git ignora algún archivo fuente. Lección: en un `.gitignore`, una carpeta de salida se ancla a la raíz.

**Por qué GitHub Actions.** El repositorio ya está en GitHub, no hay servidor que mantener y el flujo es un archivo versionado y revisado como el resto. Jenkins exige operar un servidor, GitLab CI exige mover el repositorio y un hook local se puede saltar. AWS CodeBuild se reconsidera en el ADR de despliegue, que puede reutilizar estos jobs ([ADR-002](adr/ADR-002-verificacion-automatica.md#alternativas-consideradas)).

> **Dilo así:** "Cada pull request corre en GitHub Actions el mismo comando que corremos en local, para backend y frontend por separado. Un ruleset en `main` exige los dos checks en verde, y unas pruebas leen el propio flujo de trabajo para que nadie lo debilite con filtros de rutas, `continue-on-error` o `|| true`."

**Conceptos clave:** integración continua, checks obligatorios, protección de rama, paridad entre local y CI, mínimo privilegio en CI, configuración como código, *shift left*.

---

## 6. Entorno local

### 6.1 PostgreSQL con Docker Compose

**Estado:** implementado desde `NFR-DATA-002`: [`compose.yaml`](../compose.yaml) en la raíz levanta `postgres:18-alpine` en el puerto 5432, con la base y el usuario `hielos_gm` y el volumen `postgres-data`. Los comandos están en el [README del backend](../backend/README.md#base-de-datos-postgresql).

**Qué es.** Docker Compose levanta servicios definidos en un archivo (`compose.yaml` en la raíz) con un solo comando: `docker compose up -d`. Aquí levanta un PostgreSQL de la misma versión mayor que usan las pruebas, con un volumen para que los datos sobrevivan al reiniciar el contenedor. La versión de producción se confirma con el proveedor en el ADR de despliegue.

**Por qué.** En local también se usa un PostgreSQL real, por la misma razón que en las pruebas: lo que funciona en local debe funcionar en producción. Y no agrega herramientas al equipo, porque Docker ya es necesario para Testcontainers.

> **Dilo así:** "El entorno local es una réplica mínima de producción: PostgreSQL real con Docker Compose y migraciones de Flyway al arrancar. Nada de bases en memoria que se comportan distinto."

**Conceptos clave:** paridad dev/prod (factor X de *Twelve-Factor App*), volumen persistente, infraestructura declarativa.

### 6.2 Perfiles `dev`, `qa` y `pdn` y variables de entorno

**Estado:** implementado desde `NFR-DATA-002`, con tres perfiles desde `FR-ACC-009` ([ADR-006](adr/ADR-006-administrador-inicial-y-enlaces.md#4-ambientes-dev-qa-y-pdn)): [`application.yml`](../backend/applications/app-service/src/main/resources/application.yml) exige `DB_URL`, `DB_USER` y `DB_PASSWORD`; [`application-dev.yml`](../backend/applications/app-service/src/main/resources/application-dev.yml) les da los valores de `compose.yaml` y un administrador de ejemplo; `application-qa.yml` y `application-pdn.yml` solo fijan el modo de correo. `DatabaseConfigurationTests` y `EnvironmentProfilesTests` comprueban los valores y que las variables tienen prioridad.

**Qué es.** Un perfil de Spring es un conjunto de configuración que se activa por nombre. Hay uno por [ambiente](GLOSARIO-TECNICO.md): `dev` (el equipo de cada desarrollador, que reemplazó a `local`), `qa` y `pdn`. Sin valores por defecto, la aplicación lee la conexión de variables de entorno y no arranca si falta alguna; solo `dev` agrega valores por defecto que coinciden con `compose.yaml`. Se arranca con `./gradlew bootRun --args='--spring.profiles.active=dev'`.

**Cómo funciona aquí.** `DB_URL` es la dirección **sin el esquema** (`//localhost:5432/hielos_gm`), porque R2DBC y Flyway usan esquemas distintos para la misma base: `r2dbc:postgresql:` y `jdbc:postgresql:`. Así hay una sola variable para la dirección y no pueden apuntar a bases distintas.

**Por qué.** Ninguna contraseña real se guarda en el repositorio, y quien prefiera un PostgreSQL instalado en Windows solo cambia las variables. Sin valores por defecto fuera del perfil `dev`, un despliegue con una variable olvidada falla al arrancar, en lugar de conectarse a una base equivocada.

> **Dilo así:** "La configuración vive en el entorno, no en el código: perfiles de Spring con variables de entorno y valores por defecto solo para desarrollo. Ningún secreto real entra al repositorio, y sin las variables la aplicación no arranca."

**Conceptos clave:** perfil de Spring, configuración externa (factor III de *Twelve-Factor App*), gestión de secretos, *fail fast*.

### 6.3 Correo por ambiente: modo `log` y `smtp`

**Estado:** implementado el modo `log` con `FR-ACC-009` ([ADR-001, sección 6](adr/ADR-001-arquitectura-base.md#6-correo-por-entorno), [ADR-006](adr/ADR-006-administrador-inicial-y-enlaces.md#5-correo-por-modo)): [`MailSenderService`](../backend/domain/model/src/main/java/co/hielosgm/model/access/gateways/service/MailSenderService.java), [`LogMailSenderAdapter`](../backend/infrastructure/driven-adapters/mail-log/src/main/java/co/hielosgm/drivenadapter/log/access/LogMailSenderAdapter.java) (subproyecto `:mail-log`) y [`MailConfiguration`](../backend/applications/app-service/src/main/java/co/hielosgm/config/MailConfiguration.java). Lo prueban `LogMailSenderAdapterTests` y `MailConfigurationTests`. El modo `smtp` llega con el ADR de despliegue; Mailpit no se agregó.

**Qué es.** El backend envía correos (crear y recuperar contraseña) a través del gateway `MailSenderService` del módulo `access`. El [modo de correo](GLOSARIO-TECNICO.md) elige el adaptador: en `pdn`, uno real envía el correo (`smtp`); en `dev`, en `qa` mientras no haya servicio y en las pruebas, `LogMailSenderAdapter` **no envía nada** y escribe en el log el destinatario, el asunto y el texto con el enlace. Un modo desconocido, o `smtp` mientras no esté implementado, impide arrancar: es mejor no arrancar que perder un enlace sin aviso.

**Por qué es un buen ejemplo de Clean Architecture.** El caso de uso solo conoce `MailSenderService`. Cambiar de "escribir en el log" a "enviar por SMTP" es cambiar el adaptador (`LogMailSenderAdapter` frente a un futuro `SmtpMailSenderAdapter`) en `MailConfiguration`, sin tocar el negocio.

**Por qué no hay atajo para fijar contraseñas en local.** El administrador inicial crea su contraseña con el enlace en todos los entornos. Si en local hubiera una vía distinta, lo que se prueba en local no sería lo que corre en producción.

> **Dilo así:** "El correo es un gateway con un adaptador por ambiente: log en `dev`, `qa` y pruebas, proveedor real en producción. El flujo de negocio es idéntico en todos lados, así que lo que probamos en local es lo que corre en producción."

**Conceptos clave:** adaptador por entorno, *test double* de infraestructura, paridad de flujos.

### 6.4 Problema de `TEMP` en Windows

**Estado:** documentado en el [README del backend](../backend/README.md#problema-conocido-en-windows).

**Qué pasa.** Si la carpeta temporal tiene espacios o un nombre corto con `~`, Gradle falla con `Unable to establish loopback connection`, porque el JDK no logra crear su socket local ahí. Se resuelve apuntando `TEMP` y `TMP` a una carpeta sin espacios, como `C:\Temp`.

> **Dilo así:** "Es un problema del JDK en Windows con rutas temporales con espacios, no del proyecto; está documentado con su solución en el README del backend."

**Conceptos clave:** diagnóstico de entorno frente a error de código, documentar problemas conocidos.

---

## 7. Cómo mantener esta guía

- Cada parte importante nueva (una tecnología, una capa, un patrón o una decisión de ADR) agrega o actualiza su tema aquí en el mismo cambio, como indica [PROJECT_RULES](PROJECT_RULES.md#guía-senior).
- Cuando algo pase de "decidido" a "implementado", se actualiza su **estado** y se agregan las clases, archivos o pruebas reales.
- Los términos nuevos se definen primero en el [glosario técnico](GLOSARIO-TECNICO.md); aquí se explican con contexto y se enlazan.
- Cada tema usa solo las partes que apliquen: qué es, para qué se usa, cómo funciona aquí, por qué (o por qué no la alternativa), **Dilo así** y **Conceptos clave**.
