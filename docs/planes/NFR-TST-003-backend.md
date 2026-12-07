# Plan ejecutado — NFR-TST-003 · Integración solo con pruebas aprobadas

**Requisito:** [NFR-TST-003](../requisitos/00-no-funcionales.md#nfr-tst-003--integración-solo-con-pruebas-aprobadas)  
**Parte:** backend  
**Fecha:** 2026-12-07  
**Estado:** implementado; todas las pruebas pasan en local. En GitHub, el job `backend` falló primero por el permiso de `gradlew` y después por fuentes de `port/out` que git ignoraba (ver [Corrección: `gradlew` sin permiso de ejecución](#corrección-gradlew-sin-permiso-de-ejecución) y [Corrección: fuentes de `port/out` ignoradas por git](#corrección-fuentes-de-portout-ignoradas-por-git)). La parte backend sigue `[ ] pendiente` hasta demostrar en GitHub que un cambio con una prueba fallida queda rechazado por esa prueba.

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
9. [x] Corregir el permiso de ejecución de `gradlew` en git y agregar la prueba que lo protege (rama `fix/gradlew-exec`).
10. [x] Anclar las reglas `out/` y `bin/` de `backend/.gitignore`, agregar los 11 archivos de `port/out` que faltaban y la prueba que lo protege (rama `fix/gradlew-exec`).
11. [ ] Pendiente del responsable: integrar las correcciones, comprobar que `backend` queda en verde en `main` y repetir el pull request con la prueba rota.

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
| El job puede ejecutar `./gradlew` en Linux | `NFR-TST-003: keeps the Gradle wrapper executable in git`; `NFR-TST-003: an executable wrapper in the git index passes`; entradas `100644 ...` y vacía rechazadas con la indicación de cómo corregirlo |
| El job compila lo mismo que un equipo de desarrollo | `NFR-TST-003: keeps every source file tracked by git`; `NFR-TST-003: no ignored source files pass`; `NFR-TST-003: ignored source files are rejected and listed`; build de una copia limpia del índice |
| Un cambio con una prueba fallida queda rechazado | **Pendiente**: el PR #1 quedó bloqueado, pero el check `backend` falló por `Permission denied` en `./gradlew`, no por la prueba rota. Hay que repetirlo después de integrar la corrección |

## Resultados

En el equipo del desarrollador (Windows, Amazon Corretto 25.0.5.1, `TEMP` y `TMP` en `C:\tmp`), desde `backend/`:

- `.\gradlew.bat test --tests co.hielosgm.conventions.ContinuousVerificationRulesTests` antes de implementar: 16 pruebas, 14 fallos (código de salida 1).
- `.\gradlew.bat clean build`: BUILD SUCCESSFUL, código de salida 0; Checkstyle sin violaciones; 90 pruebas, 90 aprobadas, 0 fallos, 0 omitidas (las 74 anteriores y 16 de `ContinuousVerificationRulesTests`).
- Cobertura: `Coverage: lines 100.0 %, branches none (minimum 80 %, target 100 %)`. La regla nueva vive en las pruebas, así que no cambia el código medido.
- No se validó el flujo con `actionlint` porque no está instalado en el equipo; la estructura la comprueban las pruebas de los dos proyectos.

## Riesgos y pendientes

- **Pendiente del responsable:** integrar `fix/gradlew-exec`, comprobar que el check `backend` queda en verde y repetir el pull request con una prueba rota: el log del check `backend` debe mostrar el fallo de esa prueba. Después se marca `[x] hecho`.
- En un repositorio privado con GitHub Free, el ruleset no se aplica; hace falta repositorio público o GitHub Pro ([ADR-002](../adr/ADR-002-verificacion-automatica.md#consecuencias)).
- El job `backend` todavía no ha terminado en verde en GitHub: la primera ejecución con el permiso corregido puede revelar otras diferencias de Linux (por ejemplo, `CoverageGateTests` ejecuta `./gradlew` en otro proceso; ya se probó en Linux en `NFR-TST-001`).
- `actionlint` no se ejecutó.
- La regla revisa la forma del flujo, no su ejecución: un error de sintaxis de GitHub Actions que SnakeYAML acepte solo se verá en GitHub.

## Corrección: `gradlew` sin permiso de ejecución

**Síntoma.** En el PR #1 (rama `test/broken_pr_ckeck`, commit `a1bbb53`, con una prueba del backend rota a propósito), el check `backend` falló a los 17 s con `Permission denied` al ejecutar `./gradlew build`. El responsable lo confirmó en el log del job. El check falló antes de compilar, así que no demuestra que una prueba fallida rechace el cambio, y habría fallado igual en cualquier pull request.

**Causa.** En Windows, git trabaja con `core.fileMode=false` y no lee el permiso de ejecución de los archivos. El cambio de índice a `100755` (paso 7) no quedó en el commit `384d88e` (`ci(NFR-TST-003): ...`): `git ls-tree 384d88e backend/gradlew` muestra `100644`.

**Corrección**, en la rama `fix/gradlew-exec`, creada desde `main` (`main` igual a `origin/main`, `384d88e`):

1. Prueba primero: `ContinuousVerificationRulesTests` agrega `NFR-TST-003: keeps the Gradle wrapper executable in git`, que ejecuta `git ls-files -s -- gradlew` en `backend/` y exige el modo `100755`. La lectura del modo está en el método puro `ContinuousVerificationRules.wrapperModeProblem`, probado con una entrada `100755` (pasa), una `100644` (rechazada) y una vacía (archivo sin rastrear, rechazada); el mensaje de error dice cómo corregirlo. Si git no está disponible o termina con error, la prueba falla con una excepción; nunca pasa en silencio.
2. Con los métodos vacíos, las 2 pruebas de rechazo fallaron. Con la regla implementada y el modo todavía en `100644`, falló la prueba real con `backend/gradlew is not executable in git (mode 100644, expected 100755); run git update-index --chmod=+x backend/gradlew`.
3. `git update-index --chmod=+x backend/gradlew`: `git ls-files -s backend/gradlew` muestra `100755 249efbb032ce46a80c687c0723eb172e85f6a136 0\tbackend/gradlew`.
4. `.\gradlew.bat clean build` (`TEMP` y `TMP` en `C:\tmp`): BUILD SUCCESSFUL, código de salida 0; 94 pruebas, 94 aprobadas, 0 fallos, 0 omitidas (90 anteriores y 4 nuevas); `Coverage: lines 100.0 %, branches none (minimum 80 %, target 100 %)`. El frontend no cambia.

Desde ahora, la prueba falla en cualquier equipo si el wrapper pierde el permiso, antes de llegar a GitHub. Esta corrección quedó en el commit `c1fbc6a` de la rama `fix/gradlew-exec`.

## Corrección: fuentes de `port/out` ignoradas por git

**Síntoma.** En el pull request de `fix/gradlew-exec`, el job `backend` ya ejecutó `./gradlew`, pero falló con 31 errores de compilación en las pruebas: `package ....port.out does not exist` y `cannot find symbol SaleRepositoryPort` o `StockRepositoryPort` en los ejemplos de `conventionsfixture` y `modulesfixture`. En local compilaba porque los archivos existen en el disco.

**Causa.** `backend/.gitignore` tenía la regla `out/` (carpeta de salida de IntelliJ) sin anclar, así que ignoraba **cualquier** carpeta `out/`, también los paquetes `port/out` de Clean Architecture ([ADR-001, sección 2](../adr/ADR-001-arquitectura-base.md#2-capas-dentro-de-cada-módulo-clean-architecture)). `git check-ignore -v` lo confirmó:

```
backend/.gitignore:6:out/	backend/src/test/java/modulesfixture/invalid/inporttooutport/sales/port/out/SaleRepositoryPort.java
```

Ningún `port/out` llegó a git desde que existen los ejemplos de `NFR-MNT-001` y `NFR-MNT-002`. Habría pasado lo mismo con el primer puerto de salida real del código de producción. La regla `bin/` (salida de Eclipse y VS Code) tenía el mismo riesgo con un paquete `bin`.

**Corrección**, sobre la rama `fix/gradlew-exec`:

1. Prueba primero: `ContinuousVerificationRulesTests` agrega `NFR-TST-003: keeps every source file tracked by git`, que ejecuta `git ls-files --others --ignored --exclude-standard -- src` en `backend/` y falla si devuelve algún archivo. La lectura de la salida está en el método puro `ContinuousVerificationRules.ignoredSourcesProblem`, probado con una salida vacía (pasa) y con dos archivos (rechazada, con la lista y la indicación de revisar el `.gitignore`). Si git no está disponible o termina con error, la prueba falla; nunca pasa en silencio. Con los métodos vacíos falló la prueba de rechazo; con la regla implementada y el `.gitignore` sin corregir falló la prueba real, con `11 source files are ignored by git, ...` y la lista de archivos.
2. `backend/.gitignore`: `out/` pasa a `/out/` y `bin/` a `/bin/`, anclados a la raíz de `backend/`, donde los crean los IDE. Las demás reglas no cambian.
3. Se agregaron a git los 11 archivos que faltaban, todos interfaces de ejemplo de puertos de salida:
   - `conventionsfixture`: `invalid/adapterwithoutsuffix/sales/port/out/SaleRepositoryPort.java`, `invalid/outportwithoutsuffix/sales/port/out/SaleRepository.java` y `valid/sales/port/out/SaleRepositoryPort.java`.
   - `modulesfixture`: `SaleRepositoryPort.java` en `invalid/adaptertootherinport`, `invalid/adaptertousecase`, `invalid/controllertooutport`, `invalid/inporttooutport` y `valid`, y `StockRepositoryPort.java` en `invalid/crossmoduleadapter`, `invalid/crossmoduleoutport` y `valid`.
4. `git ls-files --others --ignored --exclude-standard -- backend/src frontend/src` queda vacío; en el resto del repositorio solo quedan ignoradas carpetas generadas (`build/`, `node_modules/`, `coverage/`, `dist/`, `.gradle/`, `.angular/`). `git ls-files -s backend/gradlew` sigue en `100755`.
5. La parte frontend agrega la misma prueba ([plan](NFR-TST-003-frontend.md#corrección-fuentes-ignoradas-por-git)); en `frontend/` no había archivos ignorados.

**Resultados.**

- **Copia limpia del índice**, que imita el checkout de GitHub: `git checkout-index -a --prefix=C:\tmp\hgm-index\`, y como las pruebas nuevas usan git, `git init`, `git add -A` y `git update-index --chmod=+x backend/gradlew` en esa copia. Después, `.\gradlew.bat build`: BUILD SUCCESSFUL, código de salida 0; 97 pruebas, 97 aprobadas, 0 fallos, 0 omitidas; `Coverage: lines 100.0 %, branches none (minimum 80 %, target 100 %)`. La copia se borró al terminar.
- **Repositorio real**, `.\gradlew.bat build` (`TEMP` y `TMP` en `C:\tmp`): BUILD SUCCESSFUL, código de salida 0; 97 pruebas, 97 aprobadas (94 anteriores y 3 nuevas); la misma línea de cobertura.

## Commit sugerido

El commit `ci(NFR-TST-003): verify build, tests and coverage on every change` ya está en `main` (`384d88e`), y `fix(NFR-TST-003): make the Gradle wrapper executable on Linux` en `fix/gradlew-exec` (`c1fbc6a`). Para esta corrección, en la misma rama:

```
git commit -m "fix(NFR-TST-003): track ignored port/out sources and guard against it"
```
