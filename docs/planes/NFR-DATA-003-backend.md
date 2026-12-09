# Plan ejecutado — NFR-DATA-003 · Reintentos sin duplicados

**Requisito:** [NFR-DATA-003](../requisitos/00-no-funcionales.md#nfr-data-003--reintentos-sin-duplicados)  
**Parte:** backend  
**Fecha:** 2026-12-09  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Una solicitud repetida con la misma clave de idempotencia produce un solo efecto y devuelve el resultado original.

Parte backend: registro de claves de idempotencia. Pruebas: dos envíos simultáneos de la misma venta.

## Dependencias

- [NFR-DATA-002](../requisitos/00-no-funcionales.md#nfr-data-002--consistencia-transaccional), backend: terminado e integrado en `main` (PR #10). La clave se guarda en la misma transacción que los efectos.
- Antes de este requisito se hizo el cambio [REFACTOR-backend-input-ports](REFACTOR-backend-input-ports.md): los puertos de entrada terminan en `InPort` y tienen un único método `execute`.

## Decisiones aprobadas (responsable, 2026-12-09)

| Tema | Decisión | Motivo |
|---|---|---|
| Dónde vive | Módulo transversal nuevo `idempotency` en ADR-001, sección 1, dueño de la tabla `idempotency.idempotency_record`. Su API es `ApplyIdempotencyInPort`, que los casos de uso que crean efectos llaman dentro de su transacción. | ADR-001 pide una sola tabla; así la lógica se escribe una vez. `shared` no puede tener infraestructura. |
| Nombre del puerto | `ApplyIdempotencyInPort` con `ApplyIdempotencyCommand`. | Elegido por el responsable entre cuatro opciones. |
| Encabezado | Obligatorio en las operaciones que crean efectos, con formato UUID. Si falta o es inválido, 400. | El frontend siempre lo envía; sin él no hay protección. |
| Misma clave, otra solicitud | Se rechaza con `IdempotencyKeyReusedException` y no se guarda nada. Se compara la operación y la huella SHA-256 de los datos. El código de error es de `NFR-UX-001`. | Devolver el resultado de otra solicitud sería un error silencioso. |
| Operación que falla | La clave se deshace con todo y el reintento se ejecuta de nuevo. | Atomicidad de `NFR-DATA-002`. |
| Vencimiento | Las claves no vencen en el MVP; `created_at` permite limpiarlas después. | El volumen es bajo (10 a 30 usuarios) y una limpieza exige una tarea programada. |
| Organización | Llega en el comando, porque aún no hay sesión. | La tomará de la sesión el requisito que la traiga. |

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama `feat/NFR-DATA-003-idempotency` sobre el cambio de los puertos de entrada.
3. [x] Escribir primero las pruebas: `IdempotencyRecordTests`, `ApplyIdempotencyUseCaseTests`, `JsonRequestFingerprintAdapterTests`, `IdempotencyContractTests` e `IdempotencyTests` con el módulo de ejemplo `idempotencyfixture`, y comprobar que fallan con un caso de uso que no es idempotente.
4. [x] Implementar el modelo, los puertos, el caso de uso, los adaptadores y la migración `V1__create_idempotency_records.sql` hasta que pasen.
5. [x] Agregar `idempotency` a la lista de módulos de `ModuleBoundaryRules`.
6. [x] Agregar el parámetro `IdempotencyKey` a OpenAPI.
7. [x] Actualizar la ficha, ADR-001, el README del backend, el glosario y la guía senior.
8. [x] Ejecutar `./gradlew clean build` completo y repetir `IdempotencyTests` 5 veces.

## Diseño

```text
co/hielosgm/idempotency/
├── model/
│   ├── IdempotencyKey.java                 UUID de la clave y nombre del encabezado
│   ├── IdempotencyRecord.java              organización, clave, operación y huella; sameRequestAs
│   ├── StoredOutcome.java                  solicitud confirmada y su resultado
│   └── IdempotencyKeyReusedException.java
├── port/in/
│   ├── ApplyIdempotencyInPort.java         <T> Mono<T> execute(command, resultType, operation)
│   └── ApplyIdempotencyCommand.java
├── port/out/
│   ├── IdempotencyRecordRepositoryPort.java  claim, complete, find
│   └── RequestFingerprintPort.java
├── usecase/
│   └── ApplyIdempotencyUseCase.java        @Transactional; se une a la transacción de quien lo llama
└── adapter/
    ├── persistence/
    │   ├── IdempotencyRecordR2dbcAdapter.java  INSERT ... ON CONFLICT DO NOTHING; resultado en jsonb
    │   └── IdempotencyRecordRow.java
    └── fingerprint/
        └── JsonRequestFingerprintAdapter.java  SHA-256 del JSON con campos y claves ordenados
```

Flujo: se calcula la huella, se reclama la clave y, si se obtiene, se ejecuta la operación y se guarda su resultado. Si no se obtiene, se lee la fila confirmada: con la misma operación y huella se devuelve su resultado; si no, se lanza `IdempotencyKeyReusedException`. Una segunda solicitud con la misma clave espera en el `INSERT` mientras la primera tiene su transacción abierta.

## Pruebas previstas

- Dos envíos simultáneos de la misma venta por HTTP: una sola venta y dos respuestas iguales. La prueba detiene la primera solicitud después de guardar la venta y comprueba en `pg_stat_activity` que la segunda espera el bloqueo de la clave antes de dejarla seguir.
- Reintento después de terminar: mismo resultado y ninguna venta nueva.
- Misma clave con otra venta: rechazo, por el puerto y por HTTP, sin nada nuevo guardado.
- Fallo a mitad de la venta: no queda la clave ni la venta, y el reintento registra una sola venta.
- Una operación que no devuelve nada se guarda una vez y su reintento no devuelve nada.
- Claves distintas y la misma clave en otra organización: efectos independientes.
- Encabezado ausente o que no es un UUID: 400 sin nada guardado.
- Caso de uso con dobles; modelo; huella; contrato OpenAPI.

## Pasos ejecutados

1. La rama se creó en un contenedor Linux con Java 25 (OpenJDK 25) y Docker, sobre el commit del cambio de puertos. El build base antes del cambio de puertos tenía 230 de 230 pruebas.
2. Se escribieron primero las pruebas y el módulo de ejemplo, con el modelo y los puertos definitivos, y un caso de uso y adaptadores de relleno: el caso de uso ejecutaba la operación siempre, el repositorio no guardaba nada y la huella era fija. `./gradlew test`: 269 pruebas, **17 fallos**. Todos eran esperados: los 14 casos de idempotencia, la regla de módulos (el paquete `idempotency` aún no estaba en la lista), el contrato OpenAPI y Checkstyle (4 líneas de más de 120 caracteres en las pruebas, que se corrigieron).
3. Se implementaron el caso de uso, los adaptadores y la migración, se agregó `idempotency` a `ModuleBoundaryRules` y se agregó el parámetro de OpenAPI. Quedó un fallo: la huella de dos `record` con los mismos campos en distinto orden era distinta, porque Jackson escribe primero los parámetros del constructor (`SORT_CREATOR_PROPERTIES_FIRST`). Se desactivó esa opción en el escritor de huellas.
4. Además de lo planeado, se agregó la prueba de integración de una operación que no devuelve nada, para cubrir el resultado `NULL` del adaptador.
5. `IdempotencyTests` se ejecutó 5 veces seguidas con `--rerun`: 10 de 10 en cada una.

## Decisiones tomadas durante la ejecución

Ninguna cambia una regla del negocio. Quedan para la revisión del responsable:

| Tema | Decisión | Motivo |
|---|---|---|
| Huella | SHA-256 del JSON escrito con el `JsonMapper` de la aplicación, con propiedades y claves de mapas ordenadas por nombre (sin poner primero las del constructor). | El mismo dato siempre da el mismo texto, sin importar el orden de los campos. |
| Digest compartido | Un solo `MessageDigest` por adaptador, usado dentro de `synchronized`; el constructor declara `NoSuchAlgorithmException`. | Calcular el hash es corto y no espera entrada ni salida; así no hay una rama imposible de probar. |
| Resultado | Se guarda en `jsonb` con el `JsonMapper` de la aplicación y se lee con el tipo que pide quien llama. Un resultado vacío se guarda como `NULL`. | El reintento recibe el mismo objeto; la respuesta HTTP sale idéntica (lo comprueba la prueba de envíos simultáneos). |
| `created_at` | Lo pone el adaptador con el `Clock` inyectable. | `NFR-DATA-005`: los instantes salen del reloj inyectable. |
| Migración de ejemplo | `FlywayMigrationStrategy` en `IdempotencyFixtureConfiguration`: primero las migraciones de la aplicación y después la tabla de ejemplo, en el esquema `sales_idempotency_fixture` con su propio historial. | Si la tabla de ejemplo compartiera el historial de la aplicación, los otros contextos de prueba que usan la misma base fallarían al ver una migración que no conocen. |
| Organización en el ejemplo | Encabezado `X-Fixture-Organization`, solo en el módulo de ejemplo. | Representa la sesión, que aún no existe. |
| Puerta de pasos | `StepGate` en el ejemplo: detener un paso hasta liberarlo, o hacerlo fallar una vez. | El `FaultPlan` de `NFR-DATA-002` no permite liberar un paso detenido ni fallar solo una vez. |

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `backend/src/main/java/co/hielosgm/idempotency/` | Nuevo: módulo con 12 clases (modelo, puertos, caso de uso y adaptadores) |
| `backend/src/main/resources/db/migration/V1__create_idempotency_records.sql` | Nuevo: primera migración de la aplicación |
| `backend/src/test/java/co/hielosgm/conventions/ModuleBoundaryRules.java` | `idempotency` en la lista de módulos |
| `backend/src/test/java/co/hielosgm/IdempotencyTests.java` | Nuevo: 10 pruebas de integración |
| `backend/src/test/java/co/hielosgm/idempotency/` | Nuevo: `IdempotencyContractTests`, `IdempotencyRecordTests`, `ApplyIdempotencyUseCaseTests` y `JsonRequestFingerprintAdapterTests` |
| `backend/src/test/java/idempotencyfixture/` | Nuevo: módulo de ejemplo `sales` (12 clases), `StepGate` e `IdempotencyFixtureConfiguration` |
| `backend/src/test/resources/db/idempotencyfixture/V1__create_idempotency_fixture_tables.sql` | Nuevo: tabla de ventas de ejemplo |
| `docs/openapi/hielos-gm.yaml` | Parámetro `IdempotencyKey` |
| `docs/requisitos/00-no-funcionales.md` | `NFR-DATA-003` backend `[x] hecho` con su nota |
| `docs/adr/ADR-001-arquitectura-base.md` | Módulo `idempotency` en la sección 1, precisiones en las secciones 3 y 4 y línea en **Cambios** |
| `backend/README.md` | Sección "Idempotencia: `Idempotency-Key`" y migraciones |
| `docs/GLOSARIO-TECNICO.md` | Nuevos: huella, idempotencia, `INSERT ... ON CONFLICT DO NOTHING`, Jackson, `jsonb`, nivel de aislamiento, SHA-256 y UUID; actualizado: clave de idempotencia |
| `docs/GUIA-SENIOR.md` | Tema 3.6 pasa a implementado, con el flujo, los envíos simultáneos y por qué no es un filtro HTTP |
| `docs/planes/NFR-DATA-003-backend.md` | Este plan |

## Criterio de aceptación y pruebas

| Criterio | Prueba |
|---|---|
| Dos envíos simultáneos de la misma venta: un solo efecto y el resultado original | `IdempotencyTests`: "two simultaneous sends of the same sale save one sale and get the same response" |
| Una solicitud repetida devuelve el resultado original sin nuevo efecto | `IdempotencyTests`: "a retry after the first response saves nothing new and returns the original response"; "an operation that returns nothing is saved once and its retry returns nothing"; `ApplyIdempotencyUseCaseTests`: "a retry with the same key and data returns the original result without running again" |
| La misma clave con otra solicitud no produce efecto | `IdempotencyTests`: "the same key with a different sale is rejected and nothing new is saved", "... over HTTP saves nothing new"; `ApplyIdempotencyUseCaseTests`: "the same key with different data ...", "the same key in a different operation ..." |
| Fallo intermedio sin clave ni efecto, y reintento válido | `IdempotencyTests`: "a sale that fails halfway leaves no key, and its retry registers the sale once"; `ApplyIdempotencyUseCaseTests`: "a failed operation saves no result and passes its error on" |
| La clave es única por organización; claves distintas son intentos distintos | `IdempotencyTests`: "the same key in another organization is another attempt", "different keys are different attempts and save one sale each" |
| Encabezado obligatorio con UUID | `IdempotencyTests`: "a request without the header Idempotency-Key is rejected with 400 ...", "a key that is not a UUID is rejected with 400 ..."; `IdempotencyContractTests` |
| Huella estable | `JsonRequestFingerprintAdapterTests` (3) |
| Datos completos | `IdempotencyRecordTests` (12) |

## Resultados

En un contenedor Linux con Java 25 (OpenJDK 25) y Docker, desde `backend/`:

- Rojo: `./gradlew test`, 269 pruebas, 17 fallos (paso 2).
- `./gradlew test --rerun --tests 'co.hielosgm.IdempotencyTests'`, 5 veces: 10 de 10 en cada una.
- `./gradlew clean build`: BUILD SUCCESSFUL, código de salida 0; Checkstyle sin violaciones; **270 pruebas, 270 aprobadas**, 0 fallos, 0 omitidas (236 anteriores y 34 nuevas); cobertura de líneas **100 %** (166 de 166) y de ramas **100 %** (52 de 52).

## Riesgos y pendientes

- **No se ejecutó en Windows** ni en GitHub Actions; solo en Linux con Docker. La verificación automática del PR lo confirmará.
- **El encabezado no se verifica por regla:** nada impide hoy que un endpoint nuevo que crea efectos olvide `@RequestHeader(IdempotencyKey.HEADER)` o no llame a `ApplyIdempotencyInPort`. Una regla de ArchUnit exigiría distinguir qué endpoints crean efectos; mientras tanto, la revisión del plan de cada requisito lo verifica.
- **Código de error** de `IdempotencyKeyReusedException`: hoy llega como 500. Su código estable es de `NFR-UX-001`.
- **Organización:** llega en el comando. El ADR de autenticación y sesión debe decir de dónde sale.
- **Resultado guardado:** el reintento recibe el resultado tal como era al confirmarse, aunque los datos cambien después (por ejemplo, una venta anulada). Es lo que pide el criterio.
- **Cambios de forma del resultado:** si un `Result` cambia sus campos en una versión nueva, un reintento de una clave vieja leería un JSON antiguo. En el MVP los reintentos ocurren en segundos; si se vuelve un problema, se decide en su momento (por ejemplo, limpiar claves viejas).
- Fuera de alcance: la parte frontend (clave por intento y bloqueo del doble toque) y la carga con 30 usuarios (`NFR-OPS-003`).

## Commit sugerido

```
git add backend/src/main/java/co/hielosgm/idempotency backend/src/main/resources/db/migration backend/src/test/java/co/hielosgm/IdempotencyTests.java backend/src/test/java/co/hielosgm/idempotency backend/src/test/java/idempotencyfixture backend/src/test/resources/db/idempotencyfixture backend/src/test/java/co/hielosgm/conventions/ModuleBoundaryRules.java docs/openapi/hielos-gm.yaml docs/requisitos/00-no-funcionales.md docs/adr/ADR-001-arquitectura-base.md backend/README.md docs/GLOSARIO-TECNICO.md docs/GUIA-SENIOR.md docs/planes/NFR-DATA-003-backend.md
git commit -m "feat(NFR-DATA-003): add idempotency keys for retried requests"
```
