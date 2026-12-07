# Plan ejecutado — NFR-MNT-002 · Módulos con límites de dominio claros

**Requisito:** [NFR-MNT-002](../requisitos/00-no-funcionales.md#nfr-mnt-002--módulos-con-límites-de-dominio-claros)  
**Parte:** backend  
**Fecha:** 2026-12-07  
**Estado:** terminado; todas las pruebas pasan.

## Criterio de aceptación

Módulos desacoplados; no se exigen microservicios. Partición, datos y despliegue se registran en ADR antes de implementarse.

Parte backend: paquetes por módulo de dominio sin dependencias circulares. Pruebas: prueba de arquitectura que rechaza dependencias no permitidas.

## Decisiones aprobadas antes de empezar

| Tema | Decisión | Motivo |
|---|---|---|
| Herramienta | ArchUnit 1.5.1, ya presente en el build, en lugar de Spring Modulith. | Modulith exige anotar cada `port.in` con `@NamedInterface` y no revisa la tabla de capas; ArchUnit cubre módulos y capas en un solo lugar sin dependencias nuevas. |
| API pública entre módulos | Un módulo solo usa el `port.in` de otro; `shared` lo pueden usar todos. | [ADR-001, sección 1](../adr/ADR-001-arquitectura-base.md#1-topología-monolito-modular). |
| Ciclos | Sin ciclos entre módulos. | ADR-001, sección 1. |
| Módulos conocidos | Solo existen los paquetes de módulo de la tabla de ADR-001. Un módulo nuevo exige actualizar el ADR primero. | La partición se registra en ADR antes de implementarse. |
| Dependencias entre capas del proyecto | La columna "Puede depender de" de [ADR-001, sección 2](../adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture) es una lista cerrada (más la propia capa y `shared`). | Tabla del ADR. |
| Dependencias de librerías externas | `model`: solo Java. `port.in`, `port.out` y `usecase`: sin Spring web (`org.springframework.web`, `org.springframework.http`) ni R2DBC. `adapter` y `controller`: sin restricción de librerías. | Columna "No puede depender de". Con esta lectura, `@Component` está permitido en `usecase`, porque el ADR solo prohíbe ahí R2DBC y WebFlux; así Spring registra los casos de uso sin una capa de configuración que el ADR no define. |
| `shared` | No depende de ningún otro módulo y, como `model`, solo de Java. | ADR-001: "tipos del modelo comunes y utilidades sin dependencias de infraestructura". |
| OpenAPI y ADR | No se requieren. | No hay endpoints; ADR-001 deja la herramienta para este plan. |

## Tareas

1. Registrar este plan.
2. Escribir primero `ModuleBoundaryRulesTests` y los fixtures de `modulesfixture/` (un ejemplo válido con `sales`, `inventory` y `shared`, y un caso inválido por regla), y comprobar que fallan.
3. Implementar `ModuleBoundaryRules` con ArchUnit y ajustar el comentario de `LayerNamingRules`.
4. Ejecutar `.\gradlew.bat clean build` completo en el equipo del desarrollador, con `TEMP` y `TMP` sin espacios.
5. Actualizar el README, el glosario técnico, la guía senior y la ficha (`[x] hecho` solo si todo pasa).
6. Completar este plan con los resultados reales.

## Pasos ejecutados

1. Se leyeron `PROJECT_RULES.md`, la ficha, ADR-001, la guía senior, el glosario, el plan de `NFR-MNT-001` y el código del backend. Las dependencias `NFR-BE-001` y `NFR-FE-001` están terminadas.
2. Se escribieron primero `ModuleBoundaryRulesTests` y los 56 archivos de `modulesfixture/`, con un `ModuleBoundaryRules` vacío. 17 de 19 pruebas fallaron; las 2 que pasaron (el ejemplo válido y el código real) solo comprueban que no haya violaciones.
3. Se implementó `ModuleBoundaryRules`. Ajustes encontrados al implementar:
   - Las reglas de dependencias revisan todas las clases, también las anidadas y las anónimas, porque ArchUnit registra sus dependencias en ellas y no en la clase que las contiene.
   - Las dependencias hacia tipos primitivos se ignoran y las de arreglos se revisan por su tipo base.
   - La regla de ciclos usa los *slices* de ArchUnit con `allowEmptyShould(true)`, porque hoy el código real no tiene módulos.
4. Se ejecutó el build completo en el equipo del desarrollador.

## Reglas implementadas

| Regla (`id`) | Qué rechaza |
|---|---|
| `knownModules` | Un paquete de módulo que no está en la tabla de ADR-001 |
| `modulePublicApi` | Usar de otro módulo algo que no sea su `port.in` (salvo `shared`) |
| `moduleCycles` | Un ciclo de dependencias entre módulos |
| `layerDependencies` | Usar una capa del proyecto que la tabla de ADR-001 no permite |
| `layerLibraries` | `model` o `shared` con algo distinto de Java; `port.in`, `port.out` o `usecase` con Spring web o R2DBC |
| `sharedIndependence` | `shared` que depende de un módulo de dominio |

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `backend/src/test/java/co/hielosgm/conventions/ModuleBoundaryRules.java` | Nuevo (reglas de ArchUnit) |
| `backend/src/test/java/co/hielosgm/conventions/ModuleBoundaryRulesTests.java` | Nuevo |
| `backend/src/test/java/co/hielosgm/conventions/LayerNamingRules.java` | Comentario: las dependencias viven en `ModuleBoundaryRules` |
| `backend/src/test/java/modulesfixture/**` | Nuevos (56 clases: un ejemplo válido y 17 casos incorrectos) |
| `README.md` | Sección "Límites de módulos y capas" |
| `docs/GLOSARIO-TECNICO.md` | Nuevos: API pública de un módulo, dependencia circular, slice; actualizados: Shared, Spring Modulith |
| `docs/GUIA-SENIOR.md` | Temas 1.1, 1.2 y 5.1 actualizados |
| `docs/requisitos/00-no-funcionales.md` | `[x] hecho` en la parte backend de `NFR-MNT-002` |
| `docs/planes/NFR-MNT-002-backend.md` | Este plan |

## Criterio de aceptación y pruebas

| Criterio | Prueba |
|---|---|
| Un módulo solo usa la API pública (`port.in`) de otro | `ModuleBoundaryRulesTests.invalidSampleIsRejected`: `crossmodulemodel`, `crossmoduleoutport`, `crossmoduleadapter` (`modulePublicApi`); permitido en `validModulesPass` (`sales` usa `ReserveStockPort` de `inventory`) |
| Sin dependencias circulares | `invalidSampleIsRejected`: `modulecycle` (`moduleCycles`) |
| Paquetes por módulo de dominio registrados en ADR | `invalidSampleIsRejected`: `unknownmodule` (`knownModules`) |
| Dependencias entre capas según ADR-001 | `invalidSampleIsRejected`: `modeltoport`, `inporttooutport`, `controllertooutport`, `controllertousecase`, `adaptertousecase`, `adaptertootherinport` (`layerDependencies`) |
| Librerías por capa según ADR-001 | `invalidSampleIsRejected`: `modelwithreactor`, `modelwithspring`, `inportwithweb`, `usecasewithweb`, `sharedwithreactor` (`layerLibraries`); `@Component` en un caso de uso permitido en `validModulesPass` |
| `shared` no depende de los módulos | `invalidSampleIsRejected`: `sharedtomodule` (`sharedIndependence`) |
| Todo el código actual cumple | `ModuleBoundaryRulesTests.productionCodePasses` dentro de `./gradlew build` |

## Resultados

En el equipo del desarrollador (OpenJDK 25.0.5.1 Corretto, `TEMP` y `TMP` en `C:\Temp`):

- `.\gradlew.bat clean build`: BUILD SUCCESSFUL; `checkstyleMain` y `checkstyleTest` sin violaciones; 59 pruebas, 0 fallos, 0 omitidas (`BackendStartupTests` 4, `BlockingCallDetectionTests` 4, `LanguageAndStyleRulesTests` 15, `LayerNamingRulesTests` 17, `ModuleBoundaryRulesTests` 19).
- Cobertura: este requisito no agrega código de producción ni lógica de negocio; solo pruebas. JaCoCo no está en el build (`NFR-TST-001`), así que no se midió.

## Riesgos y pendientes

- Que cada módulo sea dueño de sus tablas no se puede verificar en el bytecode; queda para cuando lleguen R2DBC y Flyway.
- La prohibición de R2DBC en `port.in`, `port.out` y `usecase` no tiene fixture, porque R2DBC no está en el classpath. Conviene agregarlo cuando entre la dependencia.
- Las clases ubicadas directamente en el paquete del módulo (sin capa) no tienen reglas de capa; `LayerNamingRules` tampoco las rechaza. Si aparece una configuración de Spring por módulo, el ADR debería ubicarla.
- `controller` puede leer `model` según el ADR; la prueba no distingue lectura de modificación.
- Un `Result` de `port.in` que exponga una entidad del `model` de su módulo obligaría al otro módulo a usar ese `model`, y `modulePublicApi` lo rechazaría. Los `Result` deben usar tipos propios o de `shared`.
- El orden del [README de requisitos](../requisitos/README.md) pone `NFR-MNT-002` después de `NFR-TST-001` a `003`, que siguen pendientes; la ficha solo depende de `NFR-BE-001` y `NFR-FE-001`, así que se siguió la ficha.
- BlockHound sigue mostrando el aviso de `AllowRedefinitionToAddDeleteMethods` en Java 25.
