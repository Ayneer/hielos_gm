# Plan ejecutado — NFR-MNT-001 · Idioma técnico y de documentación

**Requisito:** [NFR-MNT-001](../requisitos/00-no-funcionales.md#nfr-mnt-001--idioma-técnico-y-de-documentación)  
**Parte:** backend  
**Fecha:** 2026-12-07  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Código, contratos API, estados, campos, enums y comentarios en inglés; documentación de producto en español.

Parte backend: identificadores y comentarios en inglés. Pruebas: revisión automática de estilo y nombres.

## Decisiones aprobadas antes de empezar

| Tema | Decisión | Motivo |
|---|---|---|
| Idioma y estilo | Checkstyle 14.5.0 con el plugin `checkstyle` de Gradle y la configuración en `backend/config/checkstyle/checkstyle.xml`. Revisa `main` y `test` dentro de `./gradlew build`; cualquier violación rompe el build. | Revisión automática sin pasos manuales. |
| Nombres | Convenciones de Java con solo caracteres ASCII (sin tildes ni `ñ`). | Un identificador con tilde o `ñ` no está en inglés. |
| Palabras en español | Lista corta de palabras en español (palabras de función y términos del dominio de [SPEC](../SPEC.md)) prohibidas en identificadores y comentarios; los comentarios tampoco admiten `á é í ó ú ü ñ ¿ ¡`. Los textos entre comillas no se revisan. | Ninguna herramienta prueba que un texto esté en inglés; esta heurística atrapa los casos comunes y la revisión de código la complementa. |
| Estilo básico | Sangría en múltiplos de 4 espacios, sin tabuladores, sin `import *` ni imports sin usar, llaves obligatorias y líneas de hasta 120 caracteres. La sangría se revisa con una expresión regular y no con el check `Indentation` de Checkstyle. | `Indentation` rechazaba el formato habitual de las lambdas dentro de cadenas reactivas del código existente. |
| Nombres por capa | ArchUnit 1.5.1 verifica los paquetes y sufijos de [ADR-001, sección 2](../adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture). | Checkstyle no puede exigir un nombre según el paquete. |
| Dependencias entre capas | Fuera de este requisito. | Corresponden a `NFR-MNT-002`. |
| OpenAPI y ADR | No se requieren. | No hay endpoints; la herramienta de revisión es una decisión de plan, como la de ArchUnit o Spring Modulith en ADR-001. |
| Ficha de `NFR-BE-001` | Se corrige su marca a `[x] hecho`. | Su plan ejecutado dice que quedó terminado y la ficha decía `[ ] pendiente`. |

## Reglas de nombres por capa

Dentro de cada módulo `co.hielosgm.<module>`:

1. Los paquetes de capa solo pueden ser `model`, `port.in`, `port.out`, `usecase`, `adapter` (con subpaquetes) y `controller`.
2. Las interfaces de `port.in` y `port.out` terminan en `Port`.
3. Las demás clases de `port.in` terminan en `Command`, `Query` o `Result`.
4. Las clases de `usecase` terminan en `UseCase` e implementan un `Port` de `port.in`.
5. Las clases de `adapter` que implementan un `Port` de `port.out` terminan en `Adapter`; las clases de `adapter.persistence` son adaptadores o filas, y las filas terminan en `Row`.
6. Las clases con `@RestController` están en `controller` y terminan en `Controller`; las demás clases de `controller` terminan en `Request` o `Response`.
7. Cada sufijo solo se usa en su capa, y el sufijo `Service` no se usa en el backend.

## Tareas

1. Registrar este plan.
2. Escribir primero las pruebas `NFR-MNT-001` y comprobar que fallan:
   - `LanguageAndStyleRulesTests`: pasa archivos de ejemplo por Checkstyle. El correcto pasa; fallan `calcularVenta`, un identificador con `ñ`, un comentario con tilde, un comentario en español sin tildes, la constante `PENDIENTE` e `import *`. Otra prueba revisa todo el código real y espera cero violaciones.
   - `LayerNamingRulesTests`: usa clases de ejemplo de un módulo `sales` de prueba. El módulo correcto pasa; cada regla de nombres por capa tiene un caso que falla. Otra prueba revisa todo el código real y espera cero violaciones.
3. Crear `backend/config/checkstyle/checkstyle.xml` y agregar Checkstyle y ArchUnit con versiones fijas a `build.gradle.kts`.
4. Ejecutar `./gradlew clean build` completo en el equipo del desarrollador, con `TEMP` y `TMP` sin espacios, y medir la cobertura con JaCoCo de forma temporal.
5. Actualizar el README, el glosario técnico (Checkstyle) y la ficha: `[x] hecho` en la parte backend de `NFR-MNT-001` solo si todo pasa, y `[x] hecho` en `NFR-BE-001`.
6. Completar este plan con los resultados reales.

## Pasos ejecutados

1. Se leyeron `PROJECT_RULES.md`, la ficha, ADR-001, el glosario, el plan de `NFR-BE-001` y el código del backend. `NFR-MNT-001` no tiene dependencias.
2. El plan se ajustó a Clean Architecture (sección 2 del ADR-001) y se aprobó con los sufijos `Port`, `UseCase`, `Adapter`, `Controller`, `Command`/`Query`/`Result`, `Request`/`Response` y `Row`, sin `Service`.
3. Se escribieron primero las pruebas y los archivos de ejemplo. Sin la configuración de Checkstyle ni las reglas de ArchUnit, 33 de 39 pruebas fallaron (las 4 de arranque fallaban además por un conflicto de logging, ver siguiente paso).
4. Se agregaron Checkstyle y ArchUnit. Ajustes encontrados al implementar:
   - Checkstyle trae `slf4j-simple`, que choca con Logback de Spring Boot; se excluye en `build.gradle.kts`.
   - Las clases de ejemplo de ArchUnit están en el paquete `conventionsfixture`, fuera de `co.hielosgm`, para que Spring no registre sus `@RestController` al arrancar.
   - La regla de palabras en español distingue los límites de palabra en camelCase y en MAYÚSCULAS para no rechazar `CONFIG` o `REST_CONTROLLER`.
5. Se comprobó que el build falla al agregar un comentario en español a `HielosGmApplication` (`nonAsciiComment`), y se revirtió.
6. Se ejecutó el build completo en el equipo del desarrollador.

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `backend/build.gradle.kts` | Plugin `checkstyle` 14.5.0 con `maxWarnings = 0`; Checkstyle y ArchUnit 1.5.1 como dependencias de prueba |
| `backend/config/checkstyle/checkstyle.xml` | Nuevo |
| `backend/src/test/java/co/hielosgm/conventions/LanguageAndStyleRulesTests.java` | Nuevo |
| `backend/src/test/java/co/hielosgm/conventions/LayerNamingRulesTests.java` | Nuevo |
| `backend/src/test/java/co/hielosgm/conventions/LayerNamingRules.java` | Nuevo (reglas de ArchUnit) |
| `backend/src/test/java/conventionsfixture/**` | Nuevos (30 clases de ejemplo: un módulo correcto y 15 casos incorrectos) |
| `backend/src/test/resources/nfr-mnt-001/checkstyle/*.java` | Nuevos (15 archivos de ejemplo, no se compilan) |
| `README.md` | Sección "Idioma, estilo y nombres por capa" y versiones |
| `docs/GLOSARIO-TECNICO.md` | Nuevo término Checkstyle; ArchUnit enlazado también a `NFR-MNT-001` |
| `docs/requisitos/00-no-funcionales.md` | `[x] hecho` en la parte backend de `NFR-MNT-001` y en `NFR-BE-001` |

## Criterio de aceptación y pruebas

| Criterio | Prueba |
|---|---|
| Identificadores en inglés (sin tildes ni `ñ`) | `LanguageAndStyleRulesTests.invalidSampleIsRejected`: `NonAsciiIdentifier` (`MemberName`), `NonAsciiEnumConstant` (`asciiEnumConstant`) |
| Identificadores sin palabras en español, incluidos enums y paquetes | `invalidSampleIsRejected`: `SpanishIdentifier`, `SpanishEnumConstant` (`spanishIdentifier`), `SpanishPackage` (`PackageName`) |
| Comentarios en inglés | `invalidSampleIsRejected`: `AccentedComment` (`nonAsciiComment`), `SpanishComment` (`spanishComment`) |
| Textos para el usuario en español permitidos | `LanguageAndStyleRulesTests.englishSamplePasses` (literal "Venta registrada con éxito") |
| Revisión automática de estilo | `invalidSampleIsRejected`: `StarImport`, `UnusedImport`, `TabIndentation`, `WrongIndentation`, `MissingBraces`, `LongLine`; límite de 120 caracteres aceptado en `englishSamplePasses` |
| Nombres por capa (ADR-001, sección 2) | `LayerNamingRulesTests.validModulePasses` y 15 casos de `invalidSampleIsRejected` |
| Todo el código actual cumple | `LanguageAndStyleRulesTests.projectSourcesPass`, `LayerNamingRulesTests.productionCodePasses`, y `checkstyleMain`/`checkstyleTest` dentro de `./gradlew build` |

## Resultados

En el equipo del desarrollador (OpenJDK 25.0.5.1 Corretto, Gradle 9.9.3, `TEMP` y `TMP` en `C:\Temp`):

- `.\gradlew.bat clean build`: BUILD SUCCESSFUL; `checkstyleMain` y `checkstyleTest` sin violaciones; 40 pruebas, 0 fallos, 0 omitidas (`BackendStartupTests` 4, `BlockingCallDetectionTests` 4, `LanguageAndStyleRulesTests` 15, `LayerNamingRulesTests` 17).
- Cobertura con JaCoCo 0.8.15 aplicado de forma temporal con un init script fuera del proyecto: `HielosGmApplication` 1 de 3 líneas, sin ramas; las líneas sin cubrir son `main()`. Este requisito no agrega código de producción ni lógica de negocio, así que el 100 % aún no tiene nada que medir.

## Riesgos y pendientes

- Las reglas de idioma son una heurística: un comentario en español sin tildes y sin palabras de la lista (por ejemplo, "Punto de entrada") pasa. La revisión de código sigue siendo necesaria.
- Un comentario en inglés que cite una palabra de la lista (por ejemplo, la etiqueta "Venta") se rechaza; se debe reescribir o mover a un texto entre comillas.
- `adapter.persistence` solo admite clases `Adapter` y `Row`; un conversor aparte se rechaza, porque el ADR pone la conversión dentro del adaptador. Las clases de `controller` que no son `@RestController` deben terminar en `Request` o `Response`; un manejador de errores (`@RestControllerAdvice`) necesitará una regla en el ADR.
- El módulo `shared` no se revisa por capas: el ADR no le define capas.
- Al medir la cobertura, las dos primeras ejecuciones de `test jacocoTestReport` fallaron con `java.io.EOFException` en la tarea `test` (sin pruebas fallidas); la tercera pasó. Es un riesgo para `NFR-TST-001` cuando JaCoCo se agregue al build.
- BlockHound sigue mostrando avisos de opciones obsoletas de la JVM en Java 25.
- Las reglas de dependencias entre capas quedan para `NFR-MNT-002`.
