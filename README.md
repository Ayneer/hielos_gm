# Hielos G&M

Sistema para registrar pedidos, ventas, costos, inventario y dinero de Hielos G&M. Las reglas del negocio están en [docs/SPEC.md](docs/SPEC.md) y las convenciones del repositorio en [docs/PROJECT_RULES.md](docs/PROJECT_RULES.md).

## Estructura

| Carpeta | Contenido |
|---|---|
| `docs/` | Especificación, modelos, requisitos, OpenAPI y ADR |
| `backend/` | Aplicación reactiva Spring Boot (WebFlux) |
| `frontend/` | Aplicación Angular 22 |

## Backend

Requisitos del equipo: JDK 25 instalado. No hace falta instalar Gradle: el wrapper versionado descarga Gradle 9.9.3 y verifica su suma SHA-256.

Compilar y ejecutar todas las pruebas con un solo comando, desde `backend/`:

```bash
./gradlew build
```

En Windows:

```powershell
.\gradlew.bat build
```

Levantar la aplicación en local:

```bash
./gradlew bootRun
```

| Componente | Versión |
|---|---|
| Java (toolchain) | 25 |
| Spring Boot | 4.2.0 |
| Gradle (wrapper) | 9.9.3 |
| BlockHound (solo pruebas) | 1.0.19.RELEASE |

Las pruebas instalan BlockHound en todas las ejecuciones: cualquier llamada bloqueante dentro de un flujo reactivo hace fallar la prueba (`NFR-BE-001`).

### Problema conocido en Windows

Si la ruta de la carpeta temporal (`TEMP`) contiene espacios o un nombre corto con `~` (por ejemplo, un usuario con espacios en el nombre), Gradle falla con `Unable to establish loopback connection`. El JDK no logra crear su socket local en esa carpeta. La solución es apuntar `TEMP` y `TMP` a una carpeta sin espacios antes de ejecutar el comando:

```powershell
$env:TEMP = "C:\Temp"; $env:TMP = $env:TEMP; .\gradlew.bat build
```

## Frontend

Requisitos del equipo: Node.js 26 (fijado en `frontend/.nvmrc`). npm rechaza instalar con una versión menor (`engine-strict`) y guarda versiones exactas (`save-exact`).

Instalar exactamente las versiones del `package-lock.json`, compilar para producción y ejecutar todas las pruebas, desde `frontend/`:

```bash
npm ci
npm run verify
```

Levantar la aplicación en local (http://localhost:4200):

```bash
npm start
```

| Componente | Versión |
|---|---|
| Node.js | 26 (probado con 26.14.0) |
| Angular y Angular CLI | 22.3 |
| TypeScript (estricto) | 6.0.3 |
| Bootstrap | 5.3.9 |
| Jest | 30.5.2 |
| `@angular-builders/jest` | 22.0.1 |
| `jest-preset-angular` | 17.0.3 |

Las pruebas unitarias usan Jest mediante `@angular-builders/jest`, porque Angular 22 trae Vitest por defecto y ya no ofrece Jest de forma oficial. La interfaz usa `lang="es"` y el locale `es-CO`.
