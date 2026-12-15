# Plan ejecutado — Modelo del backend segmentado por tipo de pieza

**Requisito:** [NFR-MNT-001](../requisitos/00-no-funcionales.md#nfr-mnt-001--idioma-técnico-y-de-documentación) (nombres por capa de [ADR-004](../adr/ADR-004-estructura-scaffold-backend.md)) y [ADR-007](../adr/ADR-007-modelo-por-tipo-de-pieza.md)  
**Parte:** backend  
**Fecha:** 2026-12-15  
**Estado:** terminado; todas las pruebas pasan.

## Objetivo

Que el modelo de cada módulo sea simétrico y que la carpeta y el nombre de cada pieza digan su papel. Va en la misma rama que [FR-ACC-009, backend](FR-ACC-009-backend.md) (`feat/FR-ACC-009-backend`), antes de su commit, porque ese requisito es el que agregó la mayoría de las piezas. No agrega reglas de negocio ni cambia el comportamiento.

## Decisiones aprobadas (responsable, 2026-12-15)

| Tema | Decisión | Motivo |
|---|---|---|
| Organización | Por tipo de pieza: `entity`, `value`, `enums`, `exception`, `gateways/repository` y `gateways/service`. | El responsable no quería ver todo junto ni mezclar `record` y `class`. |
| Puertos hacia otros servicios | Sufijo `Service` en vez de `Gateway`, solo en `gateways.service`. | Preferencia del responsable; dentro de ese paquete el nombre no es ambiguo. |
| Objetos de valor | Carpeta `value` y sufijo `Value`. Se descartaron `Vo`, `ValueObject`, sin sufijo y `validators`. | Se lee sin siglas y ArchUnit puede exigir que carpeta y sufijo coincidan. |
| Entidades | Sin sufijo. | `*Entity` es la clase de tabla del adaptador en el scaffold. |
| Piezas que no eran `record` | `Money` y `BusinessTime` pasan a `record` en `value`, `SystemActor` a `enum`, `RawPassword` y `PasswordLinkToken` a `record`; las excepciones van a `exception`. | Solo `record`, `enum`, `interface` y excepciones en el modelo. |

## Tareas

1. [x] Clasificar cada tipo del modelo y de los ejemplos de pruebas (`*fixture`).
2. [x] Escribir primero los casos de `LayerNamingRulesTests` (10 muestras inválidas nuevas, muestras válidas de `value`, `enums` y `exception`) y comprobar que fallan (18 de 34).
3. [x] Cambiar `ScaffoldLocation` (tipo de pieza) y `LayerNamingRules` (reglas `modelPieces` y `portNaming`; `suffixPlacement` para `Repository`, `Service`, `Value` y `Gateway`; se elimina `noServiceSuffix`).
4. [x] Mover con `git mv` los 31 tipos de producción, sus pruebas y los ejemplos, y renombrar `*Gateway` a `*Service` y los objetos de valor a `*Value`.
5. [x] Convertir `MoneyValue`, `BusinessTimeValue`, `RawPasswordValue` y `PasswordLinkTokenValue` a `record`, y `SystemActor` a `enum`.
6. [x] Escribir ADR-007 y actualizar ADR-001, 003, 004, 005 y 006, el índice de ADR, glosario, guía senior, `PROJECT_RULES`, README del backend y el plan de FR-ACC-009.
7. [x] Ejecutar `./gradlew clean build` completo.
8. [x] Revisión del responsable: el caso de uso solo orquesta. Pruebas primero (`PersonNameValueTests`, `PublicUrlValueTests`, `MailMessageValueTests`, `PasswordLinkTokenValueTests`, `RecordAuditCommandTests` y la muestra `usecasewithnestedtype`; 19 errores de compilación y la regla en rojo). Después, `PersonNameValue` y `PublicUrlValue` reemplazan al `record Administrator` interno, el correo y el enlace pasan al modelo, la auditoría usa `RecordAuditCommand.creation`, y `useCaseNaming` prohíbe tipos internos en un `UseCase`.
9. [x] Ejecutar otra vez `./gradlew clean build` completo.

## Resultado

- `./gradlew clean build`: correcto, 481 pruebas, 0 fallos; cobertura agregada 100 % de líneas y 100 % de ramas.
- Ya no queda ningún tipo con sufijo `Gateway`, y `Service` solo aparece en `model.<module>.gateways.service`.

## Commit sugerido

Los archivos de FR-ACC-009 y de este cambio se cruzan y ninguno está en un commit, así que van juntos en el commit de [FR-ACC-009, backend](FR-ACC-009-backend.md#commit-sugerido).
