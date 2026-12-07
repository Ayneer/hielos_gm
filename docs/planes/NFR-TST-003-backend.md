# Plan ejecutado — NFR-TST-003 · Integración solo con pruebas aprobadas

**Requisito:** [NFR-TST-003](../requisitos/00-no-funcionales.md#nfr-tst-003--integración-solo-con-pruebas-aprobadas)  
**Parte:** backend  
**Fecha:** 2026-12-07  
**Estado:** implementado; todas las pruebas pasan en local. La parte backend sigue `[ ] pendiente` hasta demostrar en GitHub que un cambio con una prueba fallida queda rechazado.

## Criterio de aceptación

Ningún cambio se integra si falla la compilación o una prueba, o si la cobertura baja de 80 %.

Parte backend: verificación automática en cada cambio. Pruebas: un cambio con una prueba fallida queda rechazado.

## Alcance aprobado

1. Decisión registrada en [ADR-002](../adr/ADR-002-verificacion-automatica.md): verificación automática con GitHub Actions.
2. Un flujo de trabajo, `.github/workflows/verify.yml`, compartido con la parte frontend, con un job `backend` que ejecuta `./gradlew build` (compilación, Checkstyle, todas las pruebas y el umbral de cobertura de 80 % de `NFR-TST-001`).
3. Una regla de convenciones, probada con TDD, que lee el flujo de trabajo real y rechaza los cambios que lo debilitarían.
4. La regla "no se integra" la aplica un ruleset de GitHub sobre `main`, que activa el responsable del proyecto en la configuración del repositorio.

La parte frontend tiene su propio plan: [NFR-TST-003, frontend](NFR-TST-003-frontend.md).

## Decisiones aprobadas

| Tema | Decisión | Motivo |
|---|---|---|
| Servicio de verificación | GitHub Actions ([ADR-002](../adr/ADR-002-verificacion-automatica.md)). | El remoto es `github.com/Ayneer/hielos_gm`; no agrega cuentas ni servidores. |
| Cuándo corre | En todo `pull_request` (cualquier rama) y en cada `push` a `main`. | Cada cambio se verifica antes de integrarse, y `main` se vuelve a verificar después. |
| Qué corre | Job `backend` (id y nombre exactos): `actions/checkout`, `actions/setup-java` con Temurin 25, `gradle/actions/setup-gradle` y `./gradlew build` en `backend/`. | `build` es el mismo comando que en local: compila, Checkstyle, pruebas y `jacocoTestCoverageVerification`. |
| Sin atajos | Sin filtros de rutas (`paths`, `paths-ignore`), sin `continue-on-error` y sin `\|\| true`. | Un check obligatorio que no corre o que no puede fallar deja pasar cambios rotos. |
| Permisos y concurrencia | `permissions: contents: read`; un grupo de concurrencia por rama que cancela la ejecución anterior. | Mínimo privilegio; no se gastan minutos en commits ya superados. |
| `gradlew` ejecutable | El índice de git marca `backend/gradlew` como ejecutable (`100755`). | En Linux, `./gradlew` necesita el permiso; hoy está como `100644`. |
| Lectura del YAML | SnakeYAML, que ya trae Spring Boot. Si no está en el classpath de compilación de pruebas, se agrega con versión exacta. | Sin dependencias nuevas si no hace falta. |
| Regla | `ContinuousVerificationRules` en `co.hielosgm.conventions`, probada por `ContinuousVerificationRulesTests` contra el flujo de trabajo real y contra fixtures incorrectos en `src/test/resources/nfr-tst-003/`. | Mismo estilo que las demás reglas de convenciones: una regla que nunca vimos fallar no prueba nada. |
| Ficha | La parte backend sigue `[ ] pendiente`, con una línea de avance. Se marca hecha cuando se demuestre en GitHub que un cambio con una prueba fallida queda rechazado. | La prueba de la ficha solo se puede ver en GitHub, después del push. |

## Tareas

1. [x] Registrar este plan.
2. [x] Escribir ADR-002 y agregarlo al índice.
3. [x] Escribir primero `ContinuousVerificationRulesTests` y los fixtures, y comprobar que fallan.
4. [x] Crear `.github/workflows/verify.yml`, implementar `ContinuousVerificationRules` y marcar `gradlew` como ejecutable.
5. [x] Ejecutar `.\gradlew.bat build` completo y validar el YAML.
6. [x] Actualizar el README de la raíz, el README del backend, el glosario técnico, la guía senior y la ficha.
7. [x] Completar este plan con los resultados reales y el commit sugerido.
8. [ ] Pendiente del responsable: activar el ruleset en GitHub y demostrar que un pull request con una prueba rota queda rechazado.

## Pasos ejecutados

1. Se leyeron `PROJECT_RULES.md`, la ficha, ADR-001, el índice de ADR, los planes de `NFR-TST-001` y `NFR-TST-002` y las reglas de `co.hielosgm.conventions`. Las dependencias `NFR-TST-001` y `NFR-TST-002` (infraestructura) están implementadas.
2. Se escribió [ADR-002](../adr/ADR-002-verificacion-automatica.md) y se agregó al índice.
3. Se consultaron las versiones mayores vigentes de las acciones en la API de GitHub: `actions/checkout` v7, `actions/setup-java` v6, `gradle/actions` v6, `actions/setup-node` v7 y `actions/upload-artifact` v7.
4. SnakeYAML 2.7 ya está en el classpath de pruebas (`testCompileClasspath`, por Spring Boot); no se agregó ninguna dependencia.
5. Se escribieron primero `ContinuousVerificationRulesTests`, los 13 ejemplos incorrectos y uno válido en `src/test/resources/nfr-tst-003/`, con `ContinuousVerificationRules` vacía: 14 de 16 pruebas fallaron. Las 2 que pasaron solo comprueban que no haya violaciones.
6. Se creó `.github/workflows/verify.yml` y se implementó la regla. Ajustes encontrados al implementar:
   - SnakeYAML lee YAML 1.1, donde la clave `on` es el booleano `true`; la regla busca `on` y `true`.
   - GitHub acepta los disparadores como un evento, una lista o un mapa; la regla entiende las tres formas (ejemplo `valid-trigger-list.yml`).
7. `git ls-files -s backend/gradlew` mostraba `100644`; se cambió el índice a `100755` con `git update-index --chmod=+x backend/gradlew`.
8. Se ejecutó el build completo en el equipo del desarrollador.

## Archivos creados o modificados

| Archivo | Cambio |
|---|---|
| `.github/workflows/verify.yml` | Nuevo: jobs `backend` y `frontend` (compartido con la parte frontend) |
| `backend/gradlew` | Modo `100755` en el índice de git; el contenido no cambia |
| `backend/src/test/java/co/hielosgm/conventions/ContinuousVerificationRules.java` | Nuevo |
| `backend/src/test/java/co/hielosgm/conventions/ContinuousVerificationRulesTests.java` | Nuevo |
| `backend/src/test/resources/nfr-tst-003/*.yml` | Nuevos: 13 ejemplos incorrectos y 1 válido |
| `docs/adr/ADR-002-verificacion-automatica.md`, `docs/adr/README.md` | Nuevo ADR y su línea en el índice |
| `README.md` | Sección "Verificación automática", pasos del ruleset y `.github/workflows/` en la estructura |
| `backend/README.md` | Sección "Verificación automática" |
| `docs/PROJECT_RULES.md` | `.github/` en la estructura y verificación automática en el stack |
| `docs/GLOSARIO-TECNICO.md` | Nuevos: artefacto, check obligatorio, flujo de trabajo, GitHub Actions, integración continua, job, pull request, ruleset, SnakeYAML, Temurin, YAML |
| `docs/GUIA-SENIOR.md` | Nuevo tema 5.7 |
| `docs/requisitos/00-no-funcionales.md` | Línea de avance en las dos partes de `NFR-TST-003`, que siguen `[ ] pendiente` |
| `docs/planes/NFR-TST-002-frontend.md` | El riesgo de instalar el navegador en la verificación automática apunta a este cambio |
| `docs/planes/NFR-TST-003-backend.md` | Este plan |

## Criterio de aceptación y pruebas

| Criterio | Prueba |
|---|---|
| Verificación automática en cada cambio | `NFR-TST-003: the real workflow verifies the backend on every change`; ejemplos `missing-pull-request.yml`, `pull-request-only-main.yml`, `missing-push-to-main.yml`, `pull-request-paths.yml` y `push-paths-ignore.yml`; `valid-trigger-list.yml` |
| No se integra si falla la compilación, una prueba o la cobertura baja de 80 % | `NFR-TST-003: the backend job of the real workflow runs the full Gradle build in the backend folder` (`./gradlew build` incluye la regla de `NFR-TST-001`); ejemplos `gradle-test-instead-of-build.yml`, `build-outside-backend.yml` y `java-21.yml` |
| Un fallo no se puede ocultar | Ejemplos `step-continue-on-error.yml`, `job-continue-on-error.yml` e `ignored-failure.yml` |
| El check obligatorio se llama `backend` | Ejemplos `missing-backend-job.yml` y `renamed-backend-job.yml` |
| Un cambio con una prueba fallida queda rechazado | **Pendiente**: activar el ruleset y abrir en GitHub un pull request con una prueba rota |

## Resultados

En el equipo del desarrollador (Windows, Amazon Corretto 25.0.5.1, `TEMP` y `TMP` en `C:\tmp`), desde `backend/`:

- `.\gradlew.bat test --tests co.hielosgm.conventions.ContinuousVerificationRulesTests` antes de implementar: 16 pruebas, 14 fallos (código de salida 1).
- `.\gradlew.bat clean build`: BUILD SUCCESSFUL, código de salida 0; Checkstyle sin violaciones; 90 pruebas, 90 aprobadas, 0 fallos, 0 omitidas (las 74 anteriores y 16 de `ContinuousVerificationRulesTests`).
- Cobertura: `Coverage: lines 100.0 %, branches none (minimum 80 %, target 100 %)`. La regla nueva vive en las pruebas, así que no cambia el código medido.
- No se validó el flujo con `actionlint` porque no está instalado en el equipo; la estructura la comprueban las pruebas de los dos proyectos.

## Riesgos y pendientes

- **Pendiente del responsable:** hacer push, activar el ruleset sobre `main` (pasos en el [README de la raíz](../../README.md#activar-el-bloqueo-en-github)), abrir un pull request con una prueba rota y comprobar que el check `backend` queda en rojo y la integración bloqueada. Después se marca `[x] hecho`.
- En un repositorio privado con GitHub Free, el ruleset no se aplica; hace falta repositorio público o GitHub Pro ([ADR-002](../adr/ADR-002-verificacion-automatica.md#consecuencias)).
- El flujo todavía no se ha ejecutado en GitHub: la primera ejecución puede revelar diferencias de Linux (por ejemplo, `CoverageGateTests` ejecuta `./gradlew` en otro proceso; ya se probó en Linux en `NFR-TST-001`).
- `actionlint` no se ejecutó.
- La regla revisa la forma del flujo, no su ejecución: un error de sintaxis de GitHub Actions que SnakeYAML acepte solo se verá en GitHub.

## Commit sugerido

```
git add .github README.md docs backend frontend
git commit -m "ci(NFR-TST-003): verify build, tests and coverage on every change"
```
