# ADR-002 · Verificación automática con GitHub Actions

**Estado:** aceptado  
**Fecha:** 2026-12-07  
**Requisitos relacionados:** [NFR-TST-003](../requisitos/00-no-funcionales.md#nfr-tst-003--integración-solo-con-pruebas-aprobadas), [NFR-TST-001](../requisitos/00-no-funcionales.md#nfr-tst-001--pruebas-del-backend), [NFR-TST-002](../requisitos/00-no-funcionales.md#nfr-tst-002--pruebas-del-frontend)

Los términos técnicos de este documento se definen en el [glosario técnico](../GLOSARIO-TECNICO.md).

## Contexto

`NFR-TST-003` pide que ningún cambio se integre si falla la compilación o una prueba, o si la cobertura baja de 80 %. Las verificaciones ya existen y se ejecutan con un solo comando por proyecto:

- Backend: `./gradlew build` compila, revisa Checkstyle, ejecuta todas las pruebas y falla por debajo de 80 % de cobertura ([NFR-TST-001](../planes/NFR-TST-001-backend.md)).
- Frontend: `npm run verify` revisa idioma y estilo, construye para producción, ejecuta Jest con el umbral de 80 % y las pruebas de Playwright ([NFR-TST-002](../planes/NFR-TST-002-frontend.md)).

Falta que se ejecuten solas en cada cambio y que un resultado rojo impida integrarlo. Hoy depende de que cada persona las corra en su equipo.

El repositorio está en GitHub (`github.com/Ayneer/hielos_gm`) y es un monorepo con `backend/` y `frontend/`. El equipo es pequeño y no tiene personal de infraestructura ([ADR-001](ADR-001-arquitectura-base.md#contexto)).

## Decisión

### 1. Servicio: GitHub Actions

La verificación automática corre en GitHub Actions, con un flujo de trabajo versionado en el repositorio: `.github/workflows/verify.yml`.

### 2. Cuándo corre

- En todo pull request, hacia cualquier rama.
- En cada push a `main`, para confirmar el estado de la rama principal después de integrar.
- Sin filtros de rutas (`paths` ni `paths-ignore`): los dos jobs corren siempre. Un check obligatorio que no se ejecuta deja el pull request esperando o, según la configuración, lo deja pasar sin verificar.
- Un grupo de concurrencia por rama cancela la ejecución anterior cuando llega un commit nuevo.

### 3. Qué corre

Dos jobs independientes en `ubuntu-latest`, con id y nombre exactos `backend` y `frontend`, que son los nombres de los checks obligatorios:

| Job | Pasos |
|---|---|
| `backend` | `actions/checkout`; `actions/setup-java` con Temurin 25; `gradle/actions/setup-gradle`; en `backend/`, `./gradlew build`. |
| `frontend` | `actions/checkout`; `actions/setup-node` con la versión de `frontend/.nvmrc` y caché de npm; en `frontend/`, `npm ci`, `npx playwright install --with-deps chromium` y `npm run verify`, con `CI=true`. Si falla, sube el reporte de Playwright como artefacto. |

Reglas del flujo de trabajo:

- Cada job ejecuta el mismo comando que se usa en local; la verificación automática no tiene reglas propias.
- Ningún paso ni job usa `continue-on-error`, y ningún comando termina en `|| true`: un fallo siempre deja el check en rojo.
- `permissions: contents: read`: el flujo solo lee el código.
- Las acciones se usan en su versión mayor vigente.
- Una prueba de convenciones en cada proyecto lee el flujo de trabajo real y falla si se quita un disparador, se cambia el comando o se agrega una de las vías anteriores para ignorar fallos (`ContinuousVerificationRulesTests` en el backend y `continuous-verification.spec.ts` en el frontend).

### 4. Cómo se impide integrar

Un ruleset (o protección de rama) de GitHub sobre `main` exige:

- Que todo cambio entre por pull request.
- Que los checks `backend` y `frontend` estén en verde antes de integrar.

El ruleset se configura en GitHub (**Settings > Rules > Rulesets**); los pasos están en el [README de la raíz](../../README.md#verificación-automática). No se puede versionar en el repositorio.

### 5. Relación con el despliegue

Este ADR solo verifica; no construye imágenes ni despliega. El despliegue en AWS sigue pendiente de su propio ADR, que puede reutilizar estos jobs como paso previo.

## Alternativas consideradas

| Alternativa | Por qué no |
|---|---|
| GitLab CI | Exigiría mover el repositorio o reflejarlo en GitLab solo para la verificación. |
| Jenkins | Hay que instalar, actualizar y asegurar un servidor; el equipo no tiene personal de infraestructura. |
| Solo un hook local `pre-push` | Depende de cada equipo: se puede saltar con `--no-verify` o no estar instalado, y no bloquea la integración en GitHub. Puede sumarse más adelante como ayuda, no como regla. |
| AWS CodeBuild o CodePipeline | Tiene sentido si el despliegue queda en AWS, pero eso se decide en el ADR de despliegue. Para verificar, GitHub Actions no necesita cuenta ni permisos de AWS. |
| Un job por proyecto solo cuando cambian sus archivos (`paths`) | Ahorra minutos, pero un check obligatorio que no corre bloquea o deja pasar el pull request según la configuración. Con dos jobs cortos no vale la complejidad. |
| Un solo job para todo | Un fallo del frontend ocultaría el estado del backend, y no se podrían exigir por separado. |

## Consecuencias

**Positivas**

- Cada pull request muestra en GitHub si el backend y el frontend compilan, pasan sus pruebas y cumplen el 80 % de cobertura.
- La regla ya no depende de la disciplina de cada persona: con el ruleset activo, GitHub no permite integrar un cambio en rojo.
- El flujo de trabajo es código revisado y probado, y repite los comandos de local: lo que pasa en local pasa en la verificación automática.

**Negativas y riesgos**

- En un repositorio privado con el plan GitHub Free, los rulesets y la protección de rama no se aplican: GitHub permite configurarlos solo en repositorios públicos o con GitHub Pro, Team o Enterprise. Sin eso, los checks se ven en rojo, pero no bloquean la integración.
- Los minutos de GitHub Actions de repositorios privados tienen un límite mensual gratuito.
- El job `frontend` descarga Chromium y sus dependencias del sistema en cada ejecución.
- Cuando existan pruebas con Testcontainers (`NFR-DATA-002`), el job `backend` necesitará Docker; `ubuntu-latest` lo trae instalado.
- La configuración del ruleset vive en GitHub, no en el repositorio: hay que documentarla y revisarla a mano.

## Seguimiento

- Planes de implementación: [NFR-TST-003, backend](../planes/NFR-TST-003-backend.md) y [NFR-TST-003, frontend](../planes/NFR-TST-003-frontend.md).
- 2026-12-07: el ruleset sobre `main` está activo, y en el PR #1 una prueba fallida dejó el check `backend` en rojo y bloqueó la integración ([demostración](../planes/NFR-TST-003-backend.md#demostración-en-github)).
- El ADR de despliegue en AWS decide si reutiliza estos jobs.
