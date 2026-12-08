# Plan ejecutado — NFR-DATA-001 · Importes en COP con decimales

**Requisito:** [NFR-DATA-001](../requisitos/00-no-funcionales.md#nfr-data-001--importes-en-cop-con-decimales)  
**Parte:** backend  
**Fecha:** 2026-12-07  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Sin errores de redondeo binario; la política de redondeo se documenta en OpenAPI.

Parte backend: tipos decimales exactos para dinero y costos. Pruebas: sumas, divisiones y redondeo.

## Alcance aprobado

1. Un objeto de valor `Money` en `co.hielosgm.shared`, final e inmutable, que solo depende de Java (`BigDecimal`), como permite [ADR-001, sección 2](../adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture).
2. El contrato OpenAPI `docs/openapi/hielos-gm.yaml`, compartido con la parte frontend, con el esquema `Money` y la política de redondeo ([ADR-001, sección 3](../adr/ADR-001-arquitectura-base.md#3-comunicación-frontendbackend)).
3. La precisión de la regla de redondeo al peso en [SPEC](../SPEC.md), [FR-COST-006](../requisitos/03-compras-costos.md#fr-cost-006--decimales-y-redondeo) y [MODELO-DOMINIO](../MODELO-DOMINIO.md), aprobada por el responsable del proyecto.

La parte frontend tiene su propio plan: [NFR-DATA-001, frontend](NFR-DATA-001-frontend.md).

Fuera de alcance: la columna `NUMERIC` con escala fija, que llega con la primera migración con importes (`FR-COST-001`), y el momento en que se redondea al cobrar, que es de `FR-COST-006`.

## Decisiones aprobadas

| Tema | Decisión | Motivo |
|---|---|---|
| Escala | Pesos COP con escala fija 2 (centavos). | Los costos conservan decimales ([SPEC](../SPEC.md)). |
| Divisiones y productos | El resultado se redondea al centavo con `RoundingMode.HALF_UP`. | Un resultado exacto puede tener infinitos decimales (37000 / 3). |
| Redondeo al peso | `roundToPeso()` redondea al peso entero con `HALF_UP`: 12333.49 → 12333.00; 12333.50 → 12334.00; 12334.50 → 12335.00; para negativos la mitad se aleja de cero (-0.50 → -1.00). | Regla aprobada: las mitades suben al peso siguiente. |
| Cuándo se redondea al peso | El tipo solo ofrece la operación; aplicarla al cobrar es de `FR-COST-006`. | No adelantar otro requisito. |
| Lectura | `Money.parse` solo acepta el formato del contrato (`^-?\d+\.\d{2}$`); `Money.of(BigDecimal)` acepta hasta 2 decimales. Más de 2 decimales se **rechaza**, no se redondea. | Redondear en silencio una entrada esconde errores del cliente. |
| Negativos | Se permiten. | Ajustes y diferencias pueden ser negativos. |
| Formato API | Cadena `"12500.00"`, nunca número; el cero siempre es `"0.00"`, nunca `"-0.00"`. | [ADR-001, sección 3](../adr/ADR-001-arquitectura-base.md#3-comunicación-frontendbackend). |
| Errores | Nulos, texto inválido y división por cero lanzan `IllegalArgumentException`. | Un solo tipo de error de entrada. |
| Pruebas del contrato | Una prueba lee `docs/openapi/hielos-gm.yaml` con SnakeYAML (ya en el classpath de pruebas) y comprueba que el patrón del esquema acepta las salidas de `Money` y que la descripción documenta `HALF_UP`. | El contrato y el código no pueden divergir sin que falle el build. |

## Tareas

1. [x] Registrar este plan.
2. [x] Escribir primero `MoneyTests` y comprobar que falla.
3. [x] Crear `docs/openapi/hielos-gm.yaml` con el esquema `Money`.
4. [x] Implementar `co.hielosgm.shared.Money`.
5. [x] Actualizar SPEC, FR-COST-006 y MODELO-DOMINIO con la regla aprobada.
6. [x] Actualizar README del backend, ADR-001, README raíz, PROJECT_RULES, glosario y guía senior.
7. [x] Ejecutar `.\gradlew.bat clean build` completo.
8. [x] Marcar la ficha y completar este plan con los resultados y el commit sugerido.

## Pasos ejecutados

1. `git pull` en `main` falló porque la rama local no tenía rama remota asociada. Se hizo `git fetch origin main`: `origin/main` (`b86a49f`) llevaba 5 commits más que el `main` local (`384d88e`), solo de `NFR-TST-003`. Se avanzó `main` con `git merge --ff-only`, se le asignó `origin/main` como rama remota y se creó `feat/NFR-DATA-001-money` desde ahí.
2. Se leyeron `PROJECT_RULES.md`, la ficha, ADR-001 (secciones 2, 3 y 4), las reglas `ModuleBoundaryRules`, `LayerNamingRules` y `TestTraceabilityRules`, y el plan de `NFR-TST-003`. La dependencia `NFR-MNT-002` está hecha. El módulo `shared` no tiene capas y solo puede usar `java.*`: `Money` vive directamente en `co.hielosgm.shared`.
3. Se escribió `MoneyTests` (60 pruebas, contando cada caso parametrizado) con una versión de `Money` que solo lanzaba `UnsupportedOperationException`: 60 de 60 fallaron.
4. Se creó `docs/openapi/hielos-gm.yaml` y se implementó `Money`: las 60 pasaron.
5. Se actualizaron los documentos y se ejecutó el build completo.

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `backend/src/main/java/co/hielosgm/shared/Money.java` | Nuevo |
| `backend/src/test/java/co/hielosgm/shared/MoneyTests.java` | Nuevo |
| `docs/openapi/hielos-gm.yaml` | Nuevo: OpenAPI 3.1, servidor `/api/v1`, sin rutas, esquema `Money` (compartido con la parte frontend) |
| `docs/SPEC.md`, `docs/requisitos/03-compras-costos.md`, `docs/MODELO-DOMINIO.md` | Las mitades suben al peso siguiente ($12.333,50 → $12.334), regla aprobada |
| `docs/adr/ADR-001-arquitectura-base.md` | La sección 3 enlaza el contrato y el esquema `Money`; línea en **Cambios** |
| `docs/PROJECT_RULES.md` | `openapi/hielos-gm.yaml` y `planes/` en la estructura del repositorio |
| `README.md` | Enlace al contrato OpenAPI en la tabla de estructura |
| `backend/README.md` | Nueva sección "Dinero: `Money`" |
| `docs/GLOSARIO-TECNICO.md` | Nuevos: `bigint`, error de redondeo binario, escala (decimal), `HALF_UP`; actualizados: `BigDecimal`, objeto de valor, OpenAPI, punto flotante, SnakeYAML, YAML |
| `docs/GUIA-SENIOR.md` | Tema 3.4 pasa a "Dinero exacto: `Money`", con estado implementado |
| `docs/requisitos/00-no-funcionales.md` | `[x] hecho` en las dos partes de `NFR-DATA-001`, con la nota de lo pendiente |
| `docs/planes/NFR-DATA-001-backend.md` | Este plan |

## Criterio de aceptación y pruebas

Todas en `MoneyTests`:

| Criterio | Prueba |
|---|---|
| Sumas sin error de redondeo binario | `NFR-DATA-001: 0.10 plus 0.20 is exactly 0.30`; `adding 0.10 a thousand times is exactly 100.00`; `subtraction is exact and may give a negative amount` |
| Divisiones exactas al centavo | `37000.00 divided by 3 is 12333.33`; `{0} divided by {1} rounds half up to {2}` (7 casos, con negativos y divisor decimal); `100.00 divided by 3 and multiplied by 3 has no binary error`; `{0} times {1} rounds half up to {2}` (6 casos) |
| Redondeo al peso con mitades hacia arriba | `{0} rounds to the peso as {1}` (12 casos: ,49, ,50, ,51, 12334.50, negativos y -0.50 → -1.00) |
| Sin `-0.00` | `negative zero {0} is written as 0.00`; `a product that rounds to zero from a negative amount is 0.00` |
| Formato y escala fija | `amounts are always written with two decimals and no exponent`; `equal amounts are equal, have the same hash and compare as equal` |
| Errores y límites | `the text [{0}] is rejected` (16 textos); `a null text is rejected`; `a decimal with more than two decimal places is rejected, not rounded`; `null arguments are rejected`; `dividing by {0} is rejected`; `very large amounts stay exact` |
| Política documentada en OpenAPI | `the OpenAPI Money schema is a decimal string that accepts every Money output`; `the OpenAPI Money schema documents the HALF_UP rounding policy` |

## Resultados

En el equipo del desarrollador (Windows, `TEMP` y `TMP` en `C:\tmp`), desde `backend/`:

- `.\gradlew.bat test --tests co.hielosgm.shared.MoneyTests` con la versión vacía: 60 pruebas, 60 fallos (código de salida 1).
- `.\gradlew.bat clean build` al final, después de todos los cambios de documentos: BUILD SUCCESSFUL, código de salida 0; Checkstyle sin violaciones; 157 pruebas, 157 aprobadas, 0 fallos, 0 omitidas (97 anteriores y 60 nuevas); `Coverage: lines 100.0 %, branches 100.0 % (minimum 80 %, target 100 %)`.

## Riesgos y pendientes

- La columna `NUMERIC` con escala fija queda pendiente para la primera migración con importes (`FR-COST-001`); PostgreSQL, R2DBC, Flyway y Testcontainers llegan con `FR-ACC-009`. Esa migración debe fijar la precisión de la columna; `Money` no impone un máximo.
- El momento del redondeo al peso es de `FR-COST-006`; hasta entonces nada lo aplica.
- El contrato OpenAPI aún no tiene rutas; no se validó con un linter de OpenAPI (no hay uno instalado), solo con las pruebas que lo leen.
- `Money` no guarda la moneda: todo importe es COP, como dice la ficha de `NFR-DATA-001`. Si algún día hubiera otra moneda, haría falta un ADR.

## Commit sugerido

Un solo commit para las dos partes:

```
git commit -m "feat(NFR-DATA-001): add exact Money type for COP amounts"
```
