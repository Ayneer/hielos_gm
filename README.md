# Hielos G&M

Sistema para registrar pedidos, ventas, costos, inventario y dinero de Hielos G&M. Las reglas del negocio están en [docs/SPEC.md](docs/SPEC.md), las convenciones del repositorio en [docs/PROJECT_RULES.md](docs/PROJECT_RULES.md), los términos técnicos en [docs/GLOSARIO-TECNICO.md](docs/GLOSARIO-TECNICO.md) y la explicación de cada parte importante en [docs/GUIA-SENIOR.md](docs/GUIA-SENIOR.md).

## Estructura

| Carpeta | Contenido | Guía |
|---|---|---|
| `docs/` | Especificación, modelos, requisitos, OpenAPI y ADR | [Requisitos](docs/requisitos/README.md), [ADR](docs/adr/README.md) y [OpenAPI](docs/openapi/hielos-gm.yaml) |
| `backend/` | Aplicación reactiva Spring Boot (WebFlux), Java 25 | [backend/README.md](backend/README.md) |
| `frontend/` | Aplicación Angular 22, Node.js 26 | [frontend/README.md](frontend/README.md) |
| `.github/workflows/` | Verificación automática con GitHub Actions | [Verificación automática](#verificación-automática) |
| `compose.yaml` | PostgreSQL local con Docker Compose (`docker compose up -d`) | [Base de datos](backend/README.md#base-de-datos-postgresql) |

Cada README de proyecto tiene los requisitos del equipo, los comandos para ejecutar, probar, probar con cobertura y construir, dónde quedan los reportes, las versiones fijadas y las revisiones automáticas de idioma, estilo y capas.

## Arquitectura

Monolito modular con Clean Architecture dentro de cada módulo, PostgreSQL (R2DBC y Flyway), API JSON bajo `/api/v1` y correos reales solo en producción (perfiles `dev`, `qa` y `pdn`, [ADR-006](docs/adr/ADR-006-administrador-inicial-y-enlaces.md)). Detalle y alternativas en [ADR-001](docs/adr/ADR-001-arquitectura-base.md); índice de decisiones en [docs/adr](docs/adr/README.md).

En local, el backend también usa un PostgreSQL real levantado con Docker Compose desde `compose.yaml` y el perfil `dev` de Spring; los pasos están en el [README del backend](backend/README.md#base-de-datos-postgresql). Las pruebas del backend usan PostgreSQL con Testcontainers, así que necesitan Docker en ejecución.

## Comandos principales

### Backend

Todos se ejecutan **dentro de `backend/`**; desde la raíz, PowerShell no reconoce `.\gradlew.bat`. En Windows se usa `.\gradlew.bat` en lugar de `./gradlew`. Detalle en [backend/README.md](backend/README.md#comandos).

```powershell
cd backend
.\gradlew.bat test
```

| Acción | Comando |
|---|---|
| Levantar PostgreSQL local (desde la raíz del repositorio) | `docker compose up -d` |
| Ejecutar en local (http://localhost:8080) | `./gradlew bootRun --args='--spring.profiles.active=dev'` |
| Probar | `./gradlew test` |
| Probar con cobertura y umbral de 80 % | `./gradlew check` |
| Construir con todas las verificaciones | `./gradlew build` |

Reporte de cobertura (agregado de todos los subproyectos): `backend/applications/app-service/build/reports/jacoco/testCodeCoverageReport/html/index.html`. Si en Windows Gradle falla con `Unable to establish loopback connection`, ver el [problema conocido en Windows](backend/README.md#problema-conocido-en-windows).

### Frontend

Todos se ejecutan **dentro de `frontend/`**; los comandos son iguales en Windows, Linux y macOS. Detalle en [frontend/README.md](frontend/README.md#comandos).

```bash
cd frontend
npm ci
npx playwright install chromium
npm test
```

| Acción | Comando |
|---|---|
| Instalar dependencias | `npm ci` |
| Instalar el navegador de las pruebas de principio a fin (una vez por equipo) | `npx playwright install chromium` |
| Ejecutar en local (http://localhost:4200) | `npm start` |
| Probar | `npm test` |
| Probar con cobertura y umbral de 80 % | `npx ng test --coverage` |
| Pruebas de principio a fin (Playwright) | `npm run e2e` |
| Construir para producción | `npm run build` |
| Verificar todo (revisión, build, pruebas con cobertura y de principio a fin) | `npm run verify` |

Reporte de cobertura: `frontend/coverage/lcov-report/index.html`.

## Verificación automática

Cada pull request, hacia cualquier rama, y cada push a `main` ejecutan el flujo de trabajo de GitHub Actions [`.github/workflows/verify.yml`](.github/workflows/verify.yml) (`NFR-TST-003`, [ADR-002](docs/adr/ADR-002-verificacion-automatica.md)). Tiene dos jobs, que corren los mismos comandos de local:

| Check | Qué ejecuta | Falla si |
|---|---|---|
| `backend` | `./gradlew build` en `backend/`, con Java 25 (Temurin) | No compila, Checkstyle o una regla de arquitectura falla, una prueba falla o la cobertura baja de 80 % |
| `frontend` | `npm ci`, `npx playwright install --with-deps chromium` y `npm run verify` en `frontend/`, con el Node de `.nvmrc` | La revisión de idioma y estilo, el build de producción, una prueba de Jest o de Playwright falla, o la cobertura baja de 80 % |

Si el job `frontend` falla, el reporte de Playwright queda como artefacto (`playwright-report`) en la página de la ejecución. Una prueba en cada proyecto (`ContinuousVerificationRulesTests` y `continuous-verification.spec.ts`) rechaza los cambios que debilitarían el flujo: quitar un disparador, filtrar por rutas, cambiar el comando o ignorar un fallo con `continue-on-error` o `|| true`.

### Activar el bloqueo en GitHub

Los checks muestran el resultado, pero solo un ruleset sobre `main` impide integrar un cambio en rojo. Lo activa una persona con permiso de administración del repositorio, una sola vez:

1. En GitHub, abrir el repositorio y entrar a **Settings > Rules > Rulesets**.
2. **New ruleset > New branch ruleset**. Nombre: `main`. **Enforcement status:** `Active`.
3. En **Target branches**, **Add target > Include default branch** (o **Include by pattern** con `main`).
4. Marcar **Require a pull request before merging**.
5. Marcar **Require status checks to pass**, **Add checks** y agregar `backend` y `frontend`. Los nombres aparecen en la lista después de la primera ejecución del flujo.
6. Marcar **Block force pushes** y guardar con **Create**.

En un repositorio privado con el plan GitHub Free, GitHub no aplica los rulesets ni la protección de rama: hace falta que el repositorio sea público o una cuenta GitHub Pro, Team o Enterprise ([ADR-002](docs/adr/ADR-002-verificacion-automatica.md#consecuencias)).

Para comprobar que funciona, abrir un pull request con una prueba rota a propósito: el check correspondiente queda en rojo y el botón de integrar queda bloqueado.
