# Plan ejecutado — Puertos de entrada `InPort` con un único `execute`

**Requisito:** [NFR-MNT-001](../requisitos/00-no-funcionales.md#nfr-mnt-001--idioma-técnico-y-de-documentación) (sufijos por capa de ADR-001, sección 2)  
**Parte:** backend  
**Fecha:** 2026-12-09  
**Estado:** terminado; todas las pruebas pasan.

## Objetivo

Que un puerto de entrada se reconozca por su nombre y sea una sola acción. Hasta ahora, los puertos de entrada y de salida compartían el sufijo `Port` y solo se distinguían por el paquete. Dentro de un caso de uso, que usa los dos tipos, no se veía cuál era cuál. Este cambio va antes de [NFR-DATA-003](../requisitos/00-no-funcionales.md#nfr-data-003--reintentos-sin-duplicados), para que su módulo `idempotency` nazca con los nombres nuevos. No agrega reglas de negocio ni cambia el comportamiento.

## Decisiones aprobadas (responsable, 2026-12-09)

| Tema | Decisión | Motivo |
|---|---|---|
| Puerto de entrada | Sufijo `InPort` y un único método abstracto llamado `execute`, sin métodos `default` ni `static`. | Es una sola acción y su nombre ya la dice: `registerSale.execute(command)` no repite `register`. |
| Puerto de salida | Conserva `Port`, nunca termina en `InPort` y puede tener varios métodos. | Su nombre ya dice qué representa (`SaleRepositoryPort`). |
| Datos del puerto de entrada | Se mantienen `Command`, `Query` y `Result`. Se descartaron `Record` (nombra la forma y no el papel, y choca con `IdempotencyRecord`), `Request`/`Response` (son de los DTO del `controller`) y el nombre sin sufijo (se confunde con la acción). | El sufijo dice el papel: cambia datos, consulta o respuesta. |
| Alcance | Un cambio propio, en la rama `refactor/backend-input-ports` desde `main` después de integrar `NFR-DATA-002` (PR #10), con su propio commit. | Cambia una convención de ADR-001 que no es de `NFR-DATA-003`. |
| Traslado | `git mv`, para conservar el historial. | |

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama `refactor/backend-input-ports`.
3. [x] Renombrar los 20 puertos de entrada de los ejemplos de pruebas (`conventionsfixture`, `modulesfixture`, `transactionfixture` y `transactionrulesfixture`) a `…InPort`, con su método `execute`, y actualizar sus casos de uso y llamadas.
4. [x] Escribir primero los casos de `LayerNamingRulesTests` para las reglas nuevas y comprobar que fallan.
5. [x] Cambiar `LayerNamingRules` hasta que pasen.
6. [x] Actualizar ADR-001 (sección 2, tabla de nombres y línea en **Cambios**), guía senior (1.2, 1.3 y 5.1), glosario y README del backend.
7. [x] Ejecutar `./gradlew clean build` completo.

## Reglas de `LayerNamingRules`

| Regla | Antes | Ahora |
|---|---|---|
| `portInterfaceSuffix` | Toda interfaz de `port.in` y `port.out` termina en `Port`. | Se reemplaza por las dos siguientes. |
| `inPortSuffix` | — | Toda interfaz de `port.in` termina en `InPort`. |
| `outPortSuffix` | — | Toda interfaz de `port.out` termina en `Port` y no en `InPort`. |
| `inPortSingleExecute` | — | Toda interfaz de `port.in` declara exactamente un método, abstracto y llamado `execute`. |
| `suffixPlacement` | `Port` solo en `port`. | `InPort` solo en `port.in`; `Port` solo en `port`. |

## Pruebas

| Caso | Prueba (`LayerNamingRulesTests`) |
|---|---|
| Módulo de ejemplo correcto con `RegisterSaleInPort.execute` | "NFR-MNT-001: a module that follows every layer naming rule passes" |
| Puerto de entrada sin sufijo (`RegisterSale`) | `inportwithoutsuffix` → `inPortSuffix` |
| Puerto de entrada con `Port` (`RegisterSalePort`) | `inportwithportsuffix` → `inPortSuffix` |
| Puerto de salida sin sufijo | `outportwithoutsuffix` → `outPortSuffix` |
| Puerto de salida con `InPort` | `outportwithinportsuffix` → `outPortSuffix`, `suffixPlacement` |
| Único método con otro nombre (`register`) | `inportwithoutexecute` → `inPortSingleExecute` |
| Dos métodos | `inportwithtwomethods` → `inPortSingleExecute` |
| Sin métodos | `inportwithoutmethod` → `inPortSingleExecute` |
| `execute` más un método `default` | `inportwithdefaultmethod` → `inPortSingleExecute` |
| Código de producción | "NFR-MNT-001: the production code of the backend follows every layer naming rule" |

Los ejemplos `usecasewithoutsuffix`, `servicesuffix` e `inportwithoutsuffix` tenían puertos sin métodos. Se les agregó `execute`, para que cada uno siga fallando solo por la regla que demuestra.

## Resultados

En un contenedor Linux con Java 25 (OpenJDK 25) y Docker, desde `backend/`:

- Antes del cambio: `./gradlew build`, 230 pruebas, 230 aprobadas.
- Rojo: `./gradlew test --tests 'co.hielosgm.conventions.*'`, 112 pruebas y 8 fallos, todos de los casos nuevos o cambiados (la regla vieja reportaba `portInterfaceSuffix` o no reportaba nada).
- Verde: `./gradlew clean build`, BUILD SUCCESSFUL, código de salida 0; Checkstyle sin violaciones; 236 pruebas, 236 aprobadas, 0 fallos, 0 omitidas (230 anteriores y 6 nuevas); cobertura de líneas 100 % (84 de 84) y de ramas 100 % (26 de 26).

## Riesgos y pendientes

- El build se ejecutó en Linux y no en el equipo con Windows. La verificación automática de GitHub también corre en Linux.
- Los planes ya ejecutados (`NFR-MNT-001`, `NFR-MNT-002`, `NFR-DATA-002`) mencionan los nombres viejos (`RegisterSalePort`) y no se cambian, porque registran lo que se hizo entonces.
- El frontend no cambia: sus contratos de servicio siguen las reglas de su propia tabla en ADR-001.

## Commit sugerido

```
git add -A backend/src/test/java docs/adr/ADR-001-arquitectura-base.md docs/GUIA-SENIOR.md docs/GLOSARIO-TECNICO.md backend/README.md docs/planes/REFACTOR-backend-input-ports.md
git commit -m "refactor(NFR-MNT-001): name input ports InPort with a single execute method"
```
