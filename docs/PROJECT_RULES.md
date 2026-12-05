# Reglas del proyecto — Hielos G&M

**Estado:** convenciones acordadas. La topología de arquitectura y el despliegue se decidirán mediante ADR.

## Estructura del repositorio

Se usará un solo repositorio con una carpeta raíz de proyecto. Para el MVP no se separarán frontend y backend en repositorios distintos.

```text
hielos-gm/
├── docs/
│   ├── SPEC.md
│   ├── MODELO-DOMINIO.md
│   ├── MODELO-LOGICO.md
│   ├── requisitos/
│   └── adr/
├── frontend/
│   └── aplicación Angular 22
├── backend/
│   └── aplicación reactiva Spring Boot (WebFlux)
├── README.md
└── .gitignore
```

Los documentos, diagramas, OpenAPI y decisiones de arquitectura viven en `docs/`. El código fuente vive solo en `frontend/` o `backend/`. La configuración compartida del proyecto puede estar en la raíz.

## Idioma y nomenclatura

- La documentación del proyecto se redacta en español.
- Todo identificador técnico que forme parte del código o de sus contratos se escribe en inglés: paquetes, clases, interfaces, métodos, variables, campos de base de datos, rutas API, esquemas OpenAPI y comentarios de código.
- Los estados y enums persistidos o intercambiados por la API usan valores en inglés. Para entregas se distinguen `PENDING`, `PARTIALLY_DELIVERED`, `COMPLETED`, `COMPLETED_PARTIALLY`, `CANCELLED` y `ANNULLED`; la interfaz muestra etiquetas distintas en español según su significado.
- Las etiquetas, mensajes y documentos visibles para los usuarios de Hielos G&M se presentan en español.
- En los documentos de diseño, el texto explicativo se escribe en español y los identificadores técnicos se muestran en inglés.

## Stack acordado

- Frontend: Angular 22.
- Backend: Java 25 con Spring Boot 4.2.x, WebFlux, procesamiento reactivo y Gradle.
- Pruebas obligatorias en frontend y backend, con 100 % de cobertura de líneas y ramas en la lógica de negocio.
- Un repositorio con carpetas separadas para frontend, backend y documentación.
- La base de datos, los servicios de AWS, el alojamiento y la topología de microservicios no están fijados; requieren ADR después de validar el modelo lógico y los contratos API.
- No se crearán microservicios solo para cumplir una lista tecnológica. Se mantendrán límites claros entre módulos para permitir una separación futura cuando el despliegue independiente, la escala o la propiedad del dominio lo justifiquen.

## Flujo SDD

1. Mantener las reglas del negocio en `SPEC.md`.
2. Mantener conceptos y transiciones del dominio en `MODELO-DOMINIO.md`.
3. Mantener entidades, relaciones e invariantes transaccionales en `MODELO-LOGICO.md`.
4. Derivar requisitos funcionales y no funcionales identificados en `requisitos/` después de validar los modelos.
5. Definir contratos HTTP de solicitud, respuesta y error en OpenAPI.
6. Registrar las decisiones y sus alternativas en ADR antes de implementar.
