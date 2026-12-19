# Registro de decisiones de arquitectura (ADR)

Cada decisión de arquitectura se registra aquí antes de implementarse, como indica el [flujo SDD](../PROJECT_RULES.md#flujo-sdd).

Los términos técnicos se definen en el [glosario técnico](../GLOSARIO-TECNICO.md).

## Índice

| ADR | Título | Estado | Fecha |
|---|---|---|---|
| [ADR-001](ADR-001-arquitectura-base.md) | Arquitectura base: monolito modular, Clean Architecture y PostgreSQL | aceptado; parte backend de la sección 2 reemplazada por ADR-004; componentes del frontend precisados por ADR-008 | 2026-12-07 |
| [ADR-002](ADR-002-verificacion-automatica.md) | Verificación automática con GitHub Actions | aceptado | 2026-12-07 |
| [ADR-003](ADR-003-almacenamiento-contrasenas.md) | Almacenamiento de contraseñas con Argon2id | aceptado | 2026-12-10 |
| [ADR-004](ADR-004-estructura-scaffold-backend.md) | Estructura del backend según el scaffold de Bancolombia (reemplaza la parte backend de la sección 2 de ADR-001) | aceptado; ampliado por ADR-005 (`shared` por capa) | 2026-12-14 |
| [ADR-005](ADR-005-errores-api-y-shared-por-capa.md) | Errores de la API con código estable y `shared` por capa | aceptado | 2026-12-14 |
| [ADR-006](ADR-006-administrador-inicial-y-enlaces.md) | Administrador inicial, enlaces de contraseña y ambientes `dev`, `qa` y `pdn` | aceptado | 2026-12-15 |
| [ADR-007](ADR-007-modelo-por-tipo-de-pieza.md) | Modelo del backend segmentado por tipo de pieza (`entity`, `value`, `enums`, `exception`, `gateways/repository`, `gateways/service`) | aceptado | 2026-12-15 |
| [ADR-008](ADR-008-atomic-design-frontend.md) | Componentes del frontend con atomic design (precisa la parte frontend de la sección 2 de ADR-001) | aceptado | 2026-12-15 |
| [ADR-009](ADR-009-autenticacion-y-sesion.md) | Autenticación y sesión con token opaco en cookie | aceptado | 2026-12-17 |
| [ADR-010](ADR-010-sobre-de-respuesta.md) | Sobre de las respuestas exitosas de la API (`data` y `meta`) | aceptado | 2026-12-17 |
| [ADR-011](ADR-011-sede-activa.md) | Sede activa en cada solicitud (encabezado `X-Site-Id`) | aceptado | 2026-12-19 |

ADR pendientes:

- Despliegue en AWS: alojamiento, copias, monitoreo, proveedor de correo y tarea programada de cotizaciones (antes de `NFR-OPS-002`). Hasta que elija el proveedor de correo, el perfil `pdn` no arranca ([ADR-006](ADR-006-administrador-inicial-y-enlaces.md#5-correo-por-modo)).

## Estados

- **propuesto:** en revisión; no se implementa todavía.
- **aceptado:** aprobado; se puede implementar.
- **reemplazado:** sustituido por otro ADR, que se enlaza.

Un ADR aceptado no se edita para revertir su decisión: se escribe uno nuevo que lo reemplace. Sí se puede ampliar con una decisión complementaria aprobada, anotada con su fecha en la línea **Cambios** del encabezado.

## Plantilla

Archivo `ADR-NNN-titulo-corto.md`:

```markdown
# ADR-NNN · Título

**Estado:** propuesto  
**Fecha:** AAAA-MM-DD  
**Requisitos relacionados:** enlaces a las fichas

## Contexto
## Decisión
## Alternativas consideradas
## Consecuencias
## Seguimiento
```
