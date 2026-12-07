# Hielos G&M

Sistema para registrar pedidos, ventas, costos, inventario y dinero de Hielos G&M. Las reglas del negocio están en [docs/SPEC.md](docs/SPEC.md), las convenciones del repositorio en [docs/PROJECT_RULES.md](docs/PROJECT_RULES.md), los términos técnicos en [docs/GLOSARIO-TECNICO.md](docs/GLOSARIO-TECNICO.md) y la explicación de cada parte importante en [docs/GUIA-SENIOR.md](docs/GUIA-SENIOR.md).

## Estructura

| Carpeta | Contenido | Guía |
|---|---|---|
| `docs/` | Especificación, modelos, requisitos, OpenAPI y ADR | [Requisitos](docs/requisitos/README.md) y [ADR](docs/adr/README.md) |
| `backend/` | Aplicación reactiva Spring Boot (WebFlux), Java 25 | [backend/README.md](backend/README.md) |
| `frontend/` | Aplicación Angular 22, Node.js 26 | [frontend/README.md](frontend/README.md) |

Cada README de proyecto tiene los requisitos del equipo, los comandos para ejecutar, probar, probar con cobertura y construir, dónde quedan los reportes, las versiones fijadas y las revisiones automáticas de idioma, estilo y capas.

## Arquitectura

Monolito modular con Clean Architecture dentro de cada módulo, PostgreSQL (R2DBC y Flyway), API JSON bajo `/api/v1` y correos reales solo en entornos productivos. Detalle y alternativas en [ADR-001](docs/adr/ADR-001-arquitectura-base.md); índice de decisiones en [docs/adr](docs/adr/README.md).

En local, el backend también usa un PostgreSQL real levantado con Docker Compose; los pasos se documentan en el [README del backend](backend/README.md#ejecutar) cuando se implementen.

## Comandos principales

### Backend

Todos se ejecutan **dentro de `backend/`**; desde la raíz, PowerShell no reconoce `.\gradlew.bat`. En Windows se usa `.\gradlew.bat` en lugar de `./gradlew`. Detalle en [backend/README.md](backend/README.md#comandos).

```powershell
cd backend
.\gradlew.bat test
```

| Acción | Comando |
|---|---|
| Ejecutar en local (http://localhost:8080) | `./gradlew bootRun` |
| Probar | `./gradlew test` |
| Probar con cobertura y umbral de 80 % | `./gradlew check` |
| Construir con todas las verificaciones | `./gradlew build` |

Reporte de cobertura: `backend/build/reports/jacoco/test/html/index.html`. Si en Windows Gradle falla con `Unable to establish loopback connection`, ver el [problema conocido en Windows](backend/README.md#problema-conocido-en-windows).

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
