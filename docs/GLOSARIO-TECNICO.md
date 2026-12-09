# Glosario técnico — Hielos G&M

Términos técnicos usados en la documentación y el código del proyecto, en orden alfabético. Los conceptos del negocio (venta, cobro, sede, migración del negocio, etc.) se definen en [SPEC](SPEC.md) y [MODELO-DOMINIO](MODELO-DOMINIO.md).

Cuando un documento use un término técnico nuevo, se agrega aquí con su definición.

| Término | Definición | Dónde se decide o usa |
|---|---|---|
| Adaptador | Clase que implementa un puerto de salida con una tecnología concreta, por ejemplo, guardar una venta con R2DBC o enviar un correo. Vive en `adapter`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| ADR (Architecture Decision Record) | Documento corto que registra una decisión de arquitectura: contexto, decisión, alternativas y consecuencias. | [docs/adr](adr/README.md) |
| Angular | Framework de Google para construir aplicaciones web en TypeScript. El frontend usa la versión 22. | [PROJECT_RULES](PROJECT_RULES.md) |
| API (interfaz de programación) | Conjunto de operaciones que el backend ofrece al frontend por HTTP, por ejemplo, registrar una venta. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| ArchUnit | Biblioteca de Java para escribir pruebas que verifican reglas de arquitectura, como qué paquete puede usar a cuál o qué sufijo lleva una clase según su capa. | `NFR-MNT-001`, `NFR-MNT-002` |
| Argumentos (`Args`) | Objeto inmutable que agrupa todas las entradas de un componente, para recibirlas en un solo `input`. Vive en `arguments`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Artefacto (GitHub Actions) | Archivo que un job guarda al terminar para descargarlo desde la página de la ejecución. El job `frontend` guarda el reporte de Playwright solo cuando falla. | [ADR-002](adr/ADR-002-verificacion-automatica.md) |
| Atomicidad | Propiedad de una transacción: sus cambios ocurren todos o ninguno, nunca a medias. Es lo que pide `NFR-DATA-002` para caja, inventario, saldos, estado y auditoría. | `NFR-DATA-002` |
| Autocommit | Modo en que la base confirma cada instrucción SQL apenas se ejecuta. Sin una transacción abierta, un fallo a mitad de un flujo dejaría escritos los primeros cambios. | `NFR-DATA-002` |
| AWS (Amazon Web Services) | Proveedor de servicios en la nube de Amazon. Los servicios concretos se deciden en el ADR de despliegue. | ADR pendiente |
| Base de datos relacional | Base que guarda la información en tablas con filas y columnas relacionadas entre sí, y se consulta con SQL. PostgreSQL es una. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Base documental | Base que guarda documentos (por ejemplo, JSON) en lugar de tablas relacionadas, como DynamoDB o MongoDB. Se descartó en ADR-001. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| `BigDecimal` | Tipo de Java para números decimales exactos. Se usa para dinero y costos, en lugar de `double`; en el backend lo envuelve `Money`. | `NFR-DATA-001` |
| `bigint` | Tipo de JavaScript para enteros de cualquier tamaño, sin pérdida de precisión. El `Money` del frontend guarda los importes como centavos en un `bigint`, nunca como `number`. | `NFR-DATA-001` |
| BlockHound | Herramienta que detecta llamadas bloqueantes dentro de flujos reactivos y hace fallar la prueba. Su única excepción en el proyecto es el nonce de SCRAM al iniciar sesión en PostgreSQL (`ScramBlockHoundIntegration`). | `NFR-BE-001`, `NFR-DATA-002` |
| Bloqueo de fila (`SELECT ... FOR UPDATE`) | Instrucción que reserva filas de la base mientras dura una transacción, para que otra operación simultánea espere y no se descuente dos veces el mismo inventario o dinero. Cuando la primera confirma, la segunda lee el valor nuevo. Se usa al descontar inventario o caja, junto con una restricción `CHECK`. | [ADR-001](adr/ADR-001-arquitectura-base.md), `NFR-DATA-002` |
| Bloqueo optimista | Técnica de concurrencia: cada registro lleva un número de versión (columna `version`, anotada con `@Version`) y, si otro usuario lo cambió mientras tanto, el guardado se rechaza con `OptimisticLockingFailureException` en lugar de sobrescribir. No bloquea a nadie mientras se edita. | [ADR-001](adr/ADR-001-arquitectura-base.md), `NFR-DATA-002` |
| Bootstrap | Biblioteca de estilos CSS que da la rejilla adaptable para celular, tablet y escritorio. | `NFR-FE-001` |
| Bundle inicial | Archivos JavaScript que el navegador descarga al abrir la aplicación, antes de entrar a ningún módulo. La carga diferida lo mantiene pequeño. | `NFR-MNT-002` |
| Bytecode | Código intermedio que genera el compilador de Java (archivos `.class`) y que ejecuta la JVM. ArchUnit analiza el bytecode, no el texto del código. | `NFR-MNT-001` |
| Cancelación (de un flujo) | Aviso de quien se suscribió a un `Mono` o `Flux` de que ya no quiere el resultado, por ejemplo cuando el usuario cierra la conexión. Si había una transacción abierta, se deshace. | `NFR-DATA-002` |
| Carga diferida (lazy loading) | El frontend descarga el código de un módulo solo cuando el usuario entra en él, lo que acelera la primera carga. | `NFR-MNT-002` |
| Caso de uso | Acción completa del negocio que un usuario puede pedir, como registrar una venta. Coordina el modelo y los puertos. Vive en `usecase` (backend) y `use-cases` (frontend). | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Check obligatorio (required status check) | Resultado de un job que GitHub exige en verde antes de integrar un pull request. En `main` son `backend` y `frontend`. | [ADR-002](adr/ADR-002-verificacion-automatica.md) |
| Checkstyle | Herramienta que revisa el código Java contra reglas de nombres, idioma y estilo, y hace fallar el build si alguna no se cumple. Su configuración está en `backend/config/checkstyle/checkstyle.xml`. | `NFR-MNT-001` |
| Clave de idempotencia (`Idempotency-Key`) | Identificador único que el frontend envía con cada intento de guardado. Si la misma solicitud llega dos veces, el backend la aplica una sola vez y devuelve el resultado original. | `NFR-DATA-003` |
| Clean Architecture | Forma de organizar el código en capas donde las reglas del negocio no dependen de frameworks, bases de datos ni pantallas; las dependencias apuntan siempre hacia el modelo. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| `Clock` (reloj inyectable) | Clase de Java (`java.time.Clock`) que da la hora actual. Se inyecta en lugar de leer la hora del sistema directamente, así las pruebas pueden fijarla, por ejemplo, un segundo antes de medianoche. | `NFR-DATA-005` |
| Cobertura | Porcentaje de líneas y ramas del código que las pruebas ejecutan. El proyecto exige al menos 80 % en todo el código y busca el 100 %. | `NFR-TST-001`, `NFR-TST-002` |
| Cobertura de líneas | Porcentaje de líneas ejecutables que alguna prueba ejecuta al menos una vez. | `NFR-TST-001` |
| Cobertura de ramas | Porcentaje de caminos de cada decisión (`if`, `&&`, `switch`) que las pruebas recorren. Es más exigente que la de líneas: `return a && b;` es una sola línea con cuatro ramas. | `NFR-TST-001` |
| Commit | Confirmación de una transacción: desde ese momento sus cambios quedan guardados y los ven las demás conexiones. | `NFR-DATA-002` |
| Configuración de funcionalidad | Función `provide<Module>Feature()` que indica qué implementación usa cada contrato del módulo y define sus valores (ruta de la API, tamaño de página). Vive en `config`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Consistencia eventual | Modelo en el que los datos de varios servicios quedan de acuerdo después de un tiempo, no al instante. Es propio de los microservicios y se evita en ADR-001. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Contenedor | Paquete aislado que trae un programa con todo lo que necesita para ejecutarse igual en cualquier equipo. Docker los crea y ejecuta. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Contexto de Reactor | Datos que viajan junto a un flujo de `Mono` o `Flux` desde quien se suscribe, en lugar de guardarse en el hilo. Ahí viaja la transacción reactiva; por eso un flujo suscrito aparte la pierde. | `NFR-DATA-002` |
| Contrato de servicio | Clase abstracta que declara lo que un caso de uso del frontend necesita de la API, sin decir cómo se obtiene. Vive en `interfaces`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Controlador | Clase que recibe una solicitud HTTP, la convierte en comando, llama al caso de uso y devuelve la respuesta. Vive en `controller`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Core | Carpeta del frontend con lo transversal y único de la aplicación: interceptores, guards y configuración global. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| cspell | Revisor ortográfico de código. En el frontend comprueba que identificadores y comentarios usen palabras en inglés y que el texto visible de las plantillas esté en español. Su configuración está en `frontend/cspell.json`. | `NFR-MNT-001` |
| `DatabaseClient` | Clase de Spring para ejecutar SQL con R2DBC, por ejemplo un `SELECT ... FOR UPDATE`. Usa la transacción abierta del flujo. | `NFR-DATA-002` |
| Desfase (offset) | Diferencia de una hora local con UTC, escrita `±hh:mm`; Bogotá usa `-05:00`. Todo instante de la API lo lleva, por ejemplo `2026-12-07T23:59:59-05:00`. | `NFR-DATA-005` |
| `/dev/urandom` | Archivo especial de Linux que entrega bytes aleatorios sin esperar nunca. Java lo lee con `FileInputStream` para `SecureRandom`, y por eso BlockHound lo marca aunque no bloquea. | `NFR-DATA-002` |
| Display name (`@DisplayName`) | Nombre visible de una prueba de JUnit en los reportes. En este proyecto empieza con el ID del requisito que la prueba demuestra. | `NFR-TST-001` |
| Doble de prueba | Implementación falsa de un puerto (por ejemplo, un repositorio en memoria) que se usa en las pruebas para no depender de la base de datos ni de la red. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Docker | Herramienta para crear y ejecutar contenedores. Se usa para PostgreSQL local y para las pruebas de integración. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Docker Compose | Herramienta de Docker que levanta varios contenedores descritos en un archivo `compose.yaml` con un solo comando (`docker compose up -d`). | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| DTO (objeto de transferencia de datos) | Clase que representa exactamente los datos que viajan en la API. Se convierte al modelo y desde él. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Endpoint | Dirección concreta de la API que atiende una operación, por ejemplo, `POST /api/v1/sales`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Error de redondeo binario | Diferencia que aparece al guardar decimales en punto flotante, porque muchos valores, como 0,1, no tienen representación binaria exacta: `0.1 + 0.2` da `0.30000000000000004`. Repetido en sumas de caja, descuadra los saldos. | `NFR-DATA-001` |
| Escala (decimal) | Número de decimales que conserva un valor. El dinero usa escala fija 2 (centavos): `12500` se guarda como `12500.00`. | `NFR-DATA-001` |
| ESLint | Herramienta que revisa el código TypeScript y las plantillas del frontend contra reglas de nombres y estilo (con `typescript-eslint` y `angular-eslint`), con una regla propia que verifica carpetas, archivos y sufijos por capa, y `eslint-plugin-boundaries`, que verifica las dependencias entre módulos y capas. Su configuración está en `frontend/eslint.config.js`. | `NFR-MNT-001`, `NFR-MNT-002` |
| `eslint-plugin-boundaries` | Complemento de ESLint que clasifica cada archivo del frontend por capa y módulo y rechaza los imports que la tabla de dependencias de ADR-001 no permite, como usar archivos de otro módulo. Su configuración está en `frontend/eslint.config.js`. | `NFR-MNT-002` |
| Esquema (de base de datos) | Agrupación de tablas dentro de una base PostgreSQL. ADR-001 usa un esquema por módulo. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Event loop (bucle de eventos) | Pocos hilos que atienden muchas solicitudes sin esperar: cuando una operación espera la red o la base, el hilo pasa a otra tarea. Es el modelo de WebFlux; por eso un hilo así nunca debe bloquearse. | `NFR-BE-001` |
| EventBridge Scheduler | Servicio de AWS que ejecuta tareas programadas, por ejemplo, una vez al día. Recomendado para limpiar cotizaciones vencidas. | [SPEC](SPEC.md) |
| Fecha de negocio | Día del calendario en la zona del negocio, `America/Bogota`, sin hora, por ejemplo `2026-12-07`. El día empieza a las 00:00 de Bogotá, sin importar la zona del servidor ni la del dispositivo. | `NFR-DATA-005` |
| Fecha efectiva y fecha de captura | La efectiva (`effectiveAt`) es cuándo ocurrió el hecho; la de captura (`recordedAt`), cuándo se registró en la aplicación. Se guardan las dos; en un movimiento retroactivo son distintas. | `NFR-DATA-005` |
| Fin de línea (LF y CRLF) | Caracteres que marcan el final de cada línea de un archivo de texto: LF en Linux y macOS, CRLF en Windows. El repositorio guarda todo en LF; con `core.autocrlf=true`, git los convertía a CRLF en Windows y Prettier los rechazaba. | [PROJECT_RULES](PROJECT_RULES.md) |
| Fitness function (función de aptitud) | Prueba automática que verifica una característica de la arquitectura, como los nombres por capa o los límites entre módulos, y hace fallar el build si se rompe. | `NFR-MNT-001`, [Guía senior](GUIA-SENIOR.md) |
| Fixture | Datos o código de ejemplo creados solo para una prueba. Las reglas de convenciones usan fixtures correctos y otros incorrectos a propósito; las pruebas de transacciones usan módulos de ejemplo (`transactionfixture`) con tablas que solo existen en las pruebas. | `NFR-MNT-001`, `NFR-DATA-002` |
| Flujo de trabajo (workflow) | Archivo YAML en `.github/workflows/` que le dice a GitHub Actions cuándo ejecutarse y qué jobs correr. El del proyecto es `verify.yml`. | [ADR-002](adr/ADR-002-verificacion-automatica.md) |
| Flyway | Herramienta que crea y modifica las tablas de la base con archivos SQL numerados (`V1__...sql`, `V2__...sql`) guardados en el repositorio. Al arrancar, aplica en orden los que falten. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| `.gitattributes` | Archivo de git en la raíz del repositorio que fija cómo se tratan los archivos, por ejemplo con qué fin de línea se guardan y se sacan, sin depender de la configuración de cada equipo. | [PROJECT_RULES](PROJECT_RULES.md) |
| GitHub Actions | Servicio de GitHub que ejecuta flujos de trabajo en máquinas temporales cuando ocurre algo en el repositorio, como un pull request o un push. Hace la verificación automática del proyecto. | [ADR-002](adr/ADR-002-verificacion-automatica.md) |
| Gradle | Herramienta que compila, prueba y empaqueta el backend. El wrapper (`gradlew`) descarga la versión fijada, sin instalarla a mano. | `NFR-BE-001` |
| Guard | Función de Angular que decide si se puede entrar a una ruta, por ejemplo, si hay sesión iniciada. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| H2 | Base de datos que corre en memoria, usada a veces en pruebas. Se descartó porque se comporta distinto a PostgreSQL. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| `HALF_UP` (redondeo de mitades hacia arriba) | Modo de redondeo en el que una mitad exacta se aleja de cero y lo demás va al valor más cercano: 12333,50 → 12334; 12333,49 → 12333; -0,50 → -1. Es la política de dinero del proyecto, tanto al centavo como al peso. | `NFR-DATA-001`, `FR-COST-006` |
| Helper | Función pura genérica reutilizable, como dar formato a pesos. Vive en `shared/helpers`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| HTTP | Protocolo con el que el navegador y el backend se comunican. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Import dinámico (`import()`) | Forma de cargar un archivo de TypeScript en el momento en que se necesita, en lugar de al inicio. Angular la usa en `loadChildren` para la carga diferida, y la regla de dependencias solo permite entrar a un módulo de esta forma. | `NFR-MNT-002` |
| Integración continua (CI) | Práctica de verificar automáticamente cada cambio (compilar, probar, medir cobertura) antes de integrarlo a la rama principal, para que nunca se rompa. Aquí la hace GitHub Actions. | `NFR-TST-003`, [ADR-002](adr/ADR-002-verificacion-automatica.md) |
| Interceptor | Pieza de Angular que revisa o modifica todas las solicitudes HTTP, por ejemplo, para agregar la clave de idempotencia o manejar errores. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| `Intl.DateTimeFormat` | API estándar de JavaScript para mostrar fechas en una zona e idioma dados. El frontend la usa con `timeZone: 'America/Bogota'` para no depender de la zona del dispositivo. | `NFR-DATA-005` |
| Inversión de dependencias | Principio de diseño: el código de alto nivel (el caso de uso) depende de una interfaz que él define, no de la implementación concreta (el adaptador). Es la base de los puertos. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| ISO 8601 | Formato estándar de fechas y horas, por ejemplo, `2026-12-07T12:30:00-05:00`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| `isolatedModules` | Opción de TypeScript que exige que cada archivo se pueda compilar por separado. Jest la usa para compilar rápido, archivo por archivo y sin revisar tipos; por eso los tipos de las pruebas los revisa `tsc`. | `NFR-TST-002` |
| JaCoCo | Herramienta que mide la cobertura de las pruebas en Java. Genera un reporte HTML y XML, y hace fallar el build si la cobertura baja del umbral. | `NFR-TST-001` |
| JDBC | Forma clásica (bloqueante) de conectar Java con una base relacional. Solo se usa para que Flyway ejecute las migraciones. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Jest | Herramienta para ejecutar las pruebas unitarias y de componentes del frontend. Su configuración propia, con el umbral de cobertura, está en `frontend/jest.config.js`. | `NFR-FE-001`, `NFR-TST-002` |
| Job (GitHub Actions) | Grupo de pasos de un flujo de trabajo que corre en su propia máquina temporal. El proyecto tiene dos, `backend` y `frontend`, que corren en paralelo. | [ADR-002](adr/ADR-002-verificacion-automatica.md) |
| JPA | Estándar de Java que traduce tablas a objetos automáticamente. Es bloqueante y por eso no se usa. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| jsdom | Imitación del navegador escrita en JavaScript que Jest usa para renderizar componentes sin abrir un navegador real. No sirve para cargar Playwright, que necesita Node.js completo. | `NFR-TST-002` |
| JSON | Formato de texto con el que viajan los datos entre frontend y backend. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Lambda | Servicio de AWS que ejecuta una función sin administrar un servidor. Recomendado para limpiar cotizaciones vencidas. | [SPEC](SPEC.md) |
| Layout | Marco común de varias pantallas (menú, encabezado, sede activa) dentro del cual se muestran las páginas. Vive en `layouts`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Liquibase | Herramienta equivalente a Flyway. Se descartó por ser más compleja. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Llamada bloqueante | Operación que deja un hilo esperando sin hacer nada (por ejemplo, una consulta JDBC). En un backend reactivo está prohibida en los flujos principales. | `NFR-BE-001` |
| Locale | Configuración regional que define cómo se muestran números, monedas y fechas. El frontend usa `es-CO`. | `NFR-FE-001` |
| Lockfile (`package-lock.json`) | Archivo que guarda la versión exacta de cada dependencia, también las indirectas, para que `npm ci` instale lo mismo en cualquier equipo. | `NFR-FE-001` |
| Log | Registro de texto donde la aplicación escribe lo que va haciendo. En local, los correos se escriben ahí en lugar de enviarse. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Mailpit | Buzón de correo de prueba que corre en un contenedor y muestra los correos en una página web local, sin enviarlos a nadie. Opcional en desarrollo. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Mapper | Función o clase pura que convierte los datos de la API (DTO) en modelo y viceversa. Vive en `mappers`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Microservicios | Arquitectura en la que cada parte del sistema es una aplicación separada con su propio despliegue y, a menudo, su propia base. Se descartó para el MVP. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Migración de esquema | Cambio versionado en la estructura de la base (crear una tabla, agregar una columna), aplicado por Flyway. No confundir con la migración del negocio desde Excel, descrita en [SPEC](SPEC.md). | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Modelo | Capa con las entidades, los objetos de valor y las reglas del negocio, sin dependencias de frameworks. Vive en `model`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Módulo de dominio | Parte del sistema que agrupa una capacidad del negocio (ventas, inventario, finanzas...) con su código y sus tablas. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| `Mono` y `Flux` | Tipos de Reactor que representan resultados futuros: `Mono` entrega cero o un valor y `Flux` cero o varios. Se usan en puertos, casos de uso y adaptadores del backend, pero no en `model`. | `NFR-BE-001`, [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Monolito modular | Una sola aplicación desplegada como una unidad, dividida por dentro en módulos con límites claros que una prueba verifica. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Node.js y npm | Node.js ejecuta las herramientas del frontend; npm instala sus dependencias. | `NFR-FE-001` |
| Nonce | Valor aleatorio que se usa una sola vez, por ejemplo en un inicio de sesión, para que una respuesta grabada no sirva para entrar otra vez. | `NFR-DATA-002` |
| `NUMERIC` | Tipo de PostgreSQL para números decimales exactos. Se usa para dinero y costos. | `NFR-DATA-001` |
| Objeto de valor | Tipo del modelo que se identifica por su valor y no por un identificador, por ejemplo, `Money` (un importe en pesos colombianos). | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| OpenAPI | Formato estándar para describir la API: rutas, datos de entrada, respuestas y errores. Se escribe antes de implementar cada endpoint. El contrato del proyecto está en `docs/openapi/hielos-gm.yaml`. | [PROJECT_RULES](PROJECT_RULES.md) |
| `OptimisticLockingFailureException` | Error de Spring que indica que un registro con `@Version` cambió desde que se leyó (bloqueo optimista). Deshace toda la transacción; su código de error para la interfaz es de `NFR-UX-001`. | `NFR-DATA-002` |
| Página | Componente asociado a una ruta que muestra una pantalla completa usando su presentador. Vive en `pages`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Perfil de Spring | Conjunto de configuración que se activa según el entorno. El perfil `local` (`application-local.yml`) da valores por defecto para conectarse al PostgreSQL de `compose.yaml` y escribe los correos en el log. Se activa con `--spring.profiles.active=local`. | [ADR-001](adr/ADR-001-arquitectura-base.md), `NFR-DATA-002` |
| Playwright | Herramienta que prueba flujos completos en un navegador real, abriendo la aplicación y actuando como un usuario. Su configuración está en `frontend/playwright.config.ts` y sus pruebas en `frontend/e2e/`. | `NFR-TST-002` |
| Política de rechazo por defecto (deny by default) | Forma de escribir reglas en la que todo está prohibido salvo lo que se permite de forma explícita. La regla de dependencias del frontend la usa: un import que la tabla de ADR-001 no lista falla. | `NFR-MNT-002` |
| PostgreSQL | Base de datos relacional de código abierto elegida para el sistema. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Presentador | En el frontend, clase sin plantilla que guarda el estado de una pantalla y sus acciones, y llama a los casos de uso. La página lo muestra. Vive en `presenters`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Prettier | Herramienta que da un formato uniforme al código del frontend (sangría, comillas, largo de línea). `npm run lint` falla si un archivo no tiene ese formato. | `NFR-MNT-001` |
| Programación reactiva | Estilo en el que el código no espera bloqueado las respuestas lentas (base, red), sino que reacciona cuando llegan. Permite atender más usuarios con menos hilos. | `NFR-BE-001` |
| Prueba de arquitectura | Prueba automática que falla si el código rompe reglas de diseño, por ejemplo, si un módulo usa partes internas de otro. | `NFR-MNT-002` |
| Prueba de humo (smoke test) | Prueba corta que solo comprueba que lo básico funciona, por ejemplo, que la aplicación abre y muestra su estructura. Si falla, no vale la pena correr las demás. | `NFR-TST-002` |
| Prueba de integración | Prueba que ejecuta varias piezas reales juntas, por ejemplo, el backend con PostgreSQL. | `NFR-TST-001` |
| Prueba de principio a fin (E2E, end to end) | Prueba que recorre un flujo completo como lo haría un usuario, desde la pantalla hasta el servidor, en un navegador real. En el frontend se escriben con Playwright en archivos `*.e2e.ts`. | `NFR-TST-002` |
| Publicador frío y caliente | Un publicador frío (como los `Mono` y `Flux` del backend) no hace nada hasta que alguien se suscribe, y repite el trabajo con cada suscripción. Uno caliente emite aunque nadie escuche. Por eso devolver un `Mono` sin suscribirse no ejecuta nada todavía. | `NFR-DATA-002` |
| Puerto de entrada | Interfaz que declara un caso de uso; es lo único que los controladores y otros módulos pueden llamar. Vive en `port/in`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Puerto de salida | Interfaz que declara lo que un caso de uso necesita del exterior (guardar, consultar, enviar correo) sin decir cómo se hace. Vive en `port/out`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Pull request | Solicitud en GitHub para integrar los cambios de una rama en otra. Muestra el resultado de los checks y permite revisarlos antes de integrar. | [ADR-002](adr/ADR-002-verificacion-automatica.md) |
| Punto flotante | Forma binaria aproximada de guardar decimales (`double`, `float` en Java; `number` en JavaScript). Produce errores de redondeo binario y está prohibida para dinero. | `NFR-DATA-001` |
| R2DBC | Forma reactiva (no bloqueante) de conectar Java con una base relacional. No es una base de datos: es el conector entre el backend y PostgreSQL. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| `R2dbcEntityTemplate` | Clase de Spring Data R2DBC que inserta, lee y actualiza filas (clases `*Row`). Al actualizar una fila con `@Version`, aplica el bloqueo optimista. | `NFR-DATA-002` |
| `ReactiveTransactionManager` | Interfaz de Spring que abre, confirma y deshace transacciones en flujos reactivos. Con R2DBC la implementa `R2dbcTransactionManager`, que Spring Boot configura solo. | `NFR-DATA-002` |
| Restricción `CHECK` | Regla en la base que rechaza datos inválidos, por ejemplo, un inventario o un saldo negativo (`CHECK (balance >= 0)`). Es la última defensa: actúa aunque el código olvide revisar. | [ADR-001](adr/ADR-001-arquitectura-base.md), `NFR-DATA-002` |
| Rollback | Deshacer una transacción: ninguno de sus cambios queda guardado. Ocurre ante un error o una cancelación. | `NFR-DATA-002` |
| Ruleset (protección de rama) | Conjunto de reglas de GitHub sobre una rama, por ejemplo, exigir pull request y checks obligatorios en verde antes de integrar en `main`. Se configura en GitHub, no en el repositorio. | [ADR-002](adr/ADR-002-verificacion-automatica.md) |
| Saga | Serie de pasos en varios servicios con acciones de compensación si uno falla. Es necesaria con microservicios y se evita con un monolito. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| SCRAM-SHA-256 | Forma de iniciar sesión en PostgreSQL en la que la contraseña nunca viaja por la red: cliente y servidor intercambian nonces y pruebas calculadas con SHA-256. Es la forma por defecto de PostgreSQL. | `NFR-DATA-002` |
| Script de Gradle (`apply(from = ...)`) | Archivo `.gradle.kts` con configuración reutilizable que otro build aplica. La regla de cobertura vive en `backend/gradle/coverage.gradle.kts`. | `NFR-TST-001` |
| SDD (desarrollo guiado por especificación) | Flujo del proyecto: primero se escriben especificación, modelos, requisitos, contratos y ADR; después se implementa. | [PROJECT_RULES](PROJECT_RULES.md) |
| `SecureRandom` | Generador de números aleatorios de Java apto para seguridad (contraseñas, nonces). En Linux obtiene los bytes de `/dev/urandom`. | `NFR-DATA-002` |
| `@ServiceConnection` | Anotación de Spring Boot que toma la dirección, el usuario y la contraseña de un contenedor de Testcontainers y se los da a R2DBC y a Flyway, sin escribir propiedades a mano. | `NFR-DATA-002` |
| `ServiceLoader` (`META-INF/services`) | Mecanismo de Java para encontrar implementaciones de una interfaz listadas en un archivo `META-INF/services/<interfaz>`. BlockHound lo usa para cargar sus excepciones (`BlockHoundIntegration`). | `NFR-DATA-002` |
| Servicio (frontend) | Clase Angular que implementa un contrato de `interfaces` llamando a la API por HTTP y usa un mapper para convertir los datos. Vive en `services`. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Shared | Carpeta del frontend con lo reutilizable entre módulos que no tiene reglas de negocio de un módulo. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Signal | Valor reactivo de Angular que avisa a la vista cuando cambia. Los presentadores guardan el estado de cada pantalla en signals. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| SnakeYAML | Biblioteca de Java para leer YAML. Viene con Spring Boot; la prueba de la verificación automática del backend la usa para leer el flujo de trabajo, y `MoneyTests` para leer el contrato OpenAPI. | [ADR-002](adr/ADR-002-verificacion-automatica.md) |
| SPA (aplicación de una sola página) | Aplicación web que se descarga una vez y cambia de pantalla sin recargar la página. El frontend Angular lo es. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Spring Boot | Framework de Java con el que se construye el backend. | [PROJECT_RULES](PROJECT_RULES.md) |
| Spring Data R2DBC | Parte de Spring que simplifica las consultas a la base usando R2DBC. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Spring Modulith | Proyecto de Spring para organizar y verificar los módulos de un monolito modular. | `NFR-MNT-002` |
| `StepVerifier` y `WebTestClient` | Herramientas de prueba de Spring: la primera verifica flujos reactivos; la segunda llama a la API en las pruebas. | `NFR-TST-001` |
| Suscripción | Momento en que alguien pide el resultado de un `Mono` o `Flux` (`subscribe`), y solo entonces el flujo se ejecuta. En el backend se suscribe WebFlux; el código de `src/main` no llama a `subscribe` ni a `block`. | `NFR-DATA-002` |
| TDD (desarrollo guiado por pruebas) | Práctica de escribir la prueba antes del código, verla fallar y luego implementar hasta que pase. | Planes en `docs/planes/` |
| Temurin | Distribución gratuita del JDK publicada por Eclipse Adoptium. La verificación automática compila el backend con Temurin 25. | [ADR-002](adr/ADR-002-verificacion-automatica.md) |
| Testcontainers | Biblioteca que levanta contenedores (por ejemplo, PostgreSQL) durante las pruebas y los elimina al terminar. En el backend, todas las pruebas de Spring comparten un solo contenedor PostgreSQL (`PostgresTestConfiguration`). Necesita Docker en ejecución. | [ADR-001](adr/ADR-001-arquitectura-base.md), `NFR-DATA-002` |
| `timestamptz` | Tipo de PostgreSQL para fecha y hora con zona horaria. | `NFR-DATA-005` |
| Token de inyección | Identificador con el que Angular entrega una dependencia; una clase abstracta o un `InjectionToken` cumplen este papel. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Transacción | Grupo de cambios en la base que se confirman todos juntos (commit) o no se registra ninguno (rollback). En el backend la define el caso de uso con `@Transactional`. | `NFR-DATA-002` |
| `@Transactional` | Anotación de Spring que ejecuta un método dentro de una transacción; con `Mono` o `Flux` la transacción es reactiva. En el backend va en la clase de cada caso de uso y nunca en `adapter` ni `controller` (`TransactionRules`). | [ADR-001](adr/ADR-001-arquitectura-base.md), `NFR-DATA-002` |
| `TransactionalOperator` | Clase de Spring que envuelve un flujo reactivo en una transacción desde el código, sin anotación. Spring Boot la configura; el proyecto usa `@Transactional` en los casos de uso. | [ADR-001](adr/ADR-001-arquitectura-base.md), `NFR-DATA-002` |
| Trazabilidad | Relación verificable entre un criterio de aceptación y la prueba que lo demuestra. Aquí, el nombre visible de cada prueba empieza con el ID de su requisito. | `NFR-TST-001` |
| `tsc` | Compilador de TypeScript. En el frontend, `npm run typecheck` lo ejecuta con `-p tsconfig.spec.json --noEmit` y con `-p tsconfig.e2e.json --noEmit` para revisar los tipos de las pruebas unitarias, de las de principio a fin y de `playwright.config.ts` sin generar archivos. | `NFR-TST-002` |
| TypeScript estricto | Lenguaje del frontend con la revisión de tipos más exigente activada. | `NFR-FE-001` |
| Umbral de cobertura | Porcentaje mínimo de cobertura por debajo del cual el build falla. Es 80 % de líneas y de ramas; el 100 % es la meta. En el frontend es `coverageThreshold` de Jest. | `NFR-TST-001`, `NFR-TST-002` |
| Variable de entorno | Valor de configuración que se da al programa desde fuera del código, como la URL o la contraseña de la base. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| Volumen (Docker) | Carpeta que guarda los datos de un contenedor para que no se pierdan al reiniciarlo. | [ADR-001](adr/ADR-001-arquitectura-base.md) |
| WebFlux | Parte de Spring Boot para construir aplicaciones web reactivas. | `NFR-BE-001` |
| Wrapper de Gradle | Script versionado (`gradlew`, `gradlew.bat`) que descarga y verifica la versión exacta de Gradle del proyecto, para no tener que instalarlo. | `NFR-BE-001` |
| YAML | Formato de texto para configuración basado en sangría. Los flujos de trabajo de GitHub Actions y el contrato OpenAPI se escriben en YAML; las pruebas lo leen con SnakeYAML en el backend y con el paquete `yaml` en el frontend. | [ADR-002](adr/ADR-002-verificacion-automatica.md) |
