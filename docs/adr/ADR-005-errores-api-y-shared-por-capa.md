# ADR-005 · Errores de la API con código estable y `shared` por capa

**Estado:** aceptado  
**Fecha:** 2026-12-14  
**Cambios:** 2026-12-15, [ADR-007](ADR-007-modelo-por-tipo-de-pieza.md) ubica `ErrorCode` en `model.shared.enums` y `BusinessRuleException` en `model.shared.exception`; la decisión no cambia. 2026-12-17, se agrega `INVALID_CREDENTIALS` (401) con `FR-ACC-001` ([ADR-009](ADR-009-autenticacion-y-sesion.md)). 2026-12-17, se agrega `SESSION_INVALID` (401) con `FR-ACC-003` ([ADR-009](ADR-009-autenticacion-y-sesion.md)).  
**Amplía:** [ADR-001, sección 3](ADR-001-arquitectura-base.md#3-comunicación-frontendbackend) (errores con código estable) y [ADR-004, secciones 2 y 3](ADR-004-estructura-scaffold-backend.md#2-paquetes-y-módulos-de-negocio) (el módulo `shared` ya no es solo del modelo).  
**Requisitos relacionados:** [NFR-UX-001](../requisitos/00-no-funcionales.md#nfr-ux-001--interfaz-en-español-y-conceptos-separados), [NFR-MNT-001](../requisitos/00-no-funcionales.md#nfr-mnt-001--idioma-técnico-y-de-documentación), [NFR-MNT-002](../requisitos/00-no-funcionales.md#nfr-mnt-002--módulos-con-límites-de-dominio-claros), [NFR-DATA-002](../requisitos/00-no-funcionales.md#nfr-data-002--consistencia-transaccional), [NFR-DATA-003](../requisitos/00-no-funcionales.md#nfr-data-003--reintentos-sin-duplicados), [NFR-SEC-004](../requisitos/00-no-funcionales.md#nfr-sec-004--trazabilidad-de-acciones)

Los términos técnicos de este documento se definen en el [glosario técnico](../GLOSARIO-TECNICO.md).

## Contexto

ADR-001 decidió que los errores de la API llevan un código estable que la interfaz traduce, y dejó el formato para `NFR-UX-001`. Hasta el 2026-12-14 ningún error se traducía: la clave de idempotencia reutilizada (`NFR-DATA-003`), el conflicto de versión (`NFR-DATA-002`) y un evento de auditoría inválido (`NFR-SEC-004`) respondían 500 con el cuerpo genérico de Spring Boot, y una solicitud mal formada respondía 400 sin código.

El traductor de errores es una pieza web que sirve a todos los módulos. ADR-004 solo permitía el módulo `shared` en el modelo, así que no tenía un lugar válido en `entrypoint`. El responsable pidió que cada capa pueda tener su propio `shared` para reutilizar componentes y funciones dentro de ella.

## Decisión

### 1. Formato de los errores: Problem Details

Toda respuesta de error usa Problem Details ([RFC 9457](https://www.rfc-editor.org/rfc/rfc9457)) con el tipo de contenido `application/problem+json`:

| Campo | Contenido |
|---|---|
| `type` | `about:blank` mientras no haya páginas de ayuda por error. |
| `title` | Título corto en español. |
| `status` | Estado HTTP. |
| `detail` | Explicación en español para el usuario; es el texto que muestra la interfaz. Nunca lleva el mensaje interno de la excepción, que solo va al log. |
| `instance` | Ruta de la solicitud. |
| `code` | Código estable en inglés (`UPPER_SNAKE_CASE`) con el que la interfaz decide qué hacer. |

El contrato está en los esquemas `Problem` y `ErrorCode` y en las respuestas `InvalidRequest`, `NotFound`, `Conflict` e `InternalError` de [OpenAPI](../openapi/hielos-gm.yaml). El dueño del texto en español es el backend: la interfaz muestra `detail` y usa `code` solo para decidir qué hacer (por ejemplo, ofrecer recargar ante `CONCURRENT_MODIFICATION`). El frontend solo escribe sus propios textos cuando no hay una respuesta útil: sin conexión, una respuesta que no es Problem Details o un `detail` vacío (decisión del responsable del 2026-12-14).

### 2. Códigos

Los códigos son el enum `ErrorCode` de `model.shared.enums`, igual a la lista del esquema `ErrorCode` (una prueba lo verifica). Un código publicado no cambia de nombre ni de significado.

| Código | Estado | Cuándo |
|---|---|---|
| `INVALID_REQUEST` | 400 (o el 4xx que eligió WebFlux, como 405 o 415) | Falta un encabezado o un parámetro, no tiene el formato esperado o el cuerpo no se puede leer. |
| `RESOURCE_NOT_FOUND` | 404 | La ruta o el registro no existe. |
| `IDEMPOTENCY_KEY_REUSED` | 409 | La clave de idempotencia ya se usó con otros datos (`NFR-DATA-003`). |
| `CONCURRENT_MODIFICATION` | 409 | Otra persona cambió el registro desde que se leyó (`OptimisticLockingFailureException`, `NFR-DATA-002`). |
| `PASSWORD_LINK_INVALID` | 400 | El enlace de contraseña no existe o ya se usó (`FR-ACC-002`, agregado el 2026-12-15). |
| `PASSWORD_LINK_EXPIRED` | 400 | El enlace de contraseña venció (`FR-ACC-002`, agregado el 2026-12-15). |
| `PASSWORD_TOO_WEAK` | 400 | La contraseña nueva no cumple la política de contraseñas (`FR-ACC-002`, agregado el 2026-12-15). |
| `INVALID_CREDENTIALS` | 401 | El correo o la contraseña no son correctos, o el usuario no puede iniciar sesión; la misma respuesta en todos los casos (`FR-ACC-001`, [ADR-009](ADR-009-autenticacion-y-sesion.md), agregado el 2026-12-17). |
| `SESSION_INVALID` | 401 | No hay sesión vigente: falta la cookie, su token no tiene sesión, o la sesión venció, se cerró o es de un usuario que ya no puede iniciar sesión; la misma respuesta en todos los casos (`FR-ACC-003`, [ADR-009](ADR-009-autenticacion-y-sesion.md), agregado el 2026-12-17). |
| `INTERNAL_ERROR` | 500 | Cualquier otro error. |

- Cada regla de negocio que el usuario pueda romper es una subclase de `BusinessRuleException` (`model.shared.exception`, solo Java) con su `ErrorCode`. Un requisito funcional que agregue una regla agrega su código al enum, al esquema y a la tabla de textos. Su estado HTTP se decide con ese requisito.
- Un argumento inválido que solo un error de programación puede producir sigue siendo `IllegalArgumentException` y responde `INTERNAL_ERROR`. Es el caso de un evento de auditoría inválido: lo arma el propio caso de uso, no el usuario, y la transacción se deshace. Lo que el usuario sí escribe, como el motivo de una corrección, lo valida antes el caso de uso funcional con su propio código.

### 3. Traductor global

`ApiErrorHandler` (`co.hielosgm.entrypoint.api.shared`, subproyecto `reactive-web`) es un `WebExceptionHandler` con orden -2, antes del manejador de errores de Spring Boot (-1). Traduce cada excepción a su código, su estado HTTP y sus textos en español, que viven en una sola tabla. Los errores `INTERNAL_ERROR` se escriben en el log con su traza; los demás, solo en nivel `DEBUG`. El dominio no conoce HTTP: el estado y los textos son asunto del punto de entrada.

### 4. Un `shared` por capa

Cada capa puede tener un paquete `shared` para reutilizar piezas dentro de ella:

| Capa | Paquete |
|---|---|
| Modelo | `co.hielosgm.model.shared` |
| Casos de uso | `co.hielosgm.usecase.shared` |
| Adaptadores de salida | `co.hielosgm.drivenadapter.<technology>.shared` |
| Puntos de entrada | `co.hielosgm.entrypoint.<technology>.shared` |

Reglas, verificadas por `ModuleBoundaryRules` y `LayerNamingRules`:

- Un `shared` sigue la dirección de las capas de ADR-004: por ejemplo, `model.shared` no puede usar `usecase.shared`.
- Un `shared` nunca usa un módulo de negocio, así que cualquier módulo de la capa puede usarlo sin crear ciclos.
- Sus clases no están obligadas a llevar el sufijo de la capa (un ayudante no es un `UseCase` ni un `Handler`). Si una clase lleva un sufijo, cumple su regla (un `UseCase` tiene un único `execute`) y nunca lleva el sufijo de otra capa.

## Alternativas consideradas

| Alternativa | Por qué no |
|---|---|
| Cuerpo de error propio (`{ "error": ..., "message": ... }`) | Problem Details es un estándar que Spring ya trae (`ProblemDetail`) y que entienden otras herramientas; solo se agrega la extensión `code`. |
| Solo el código, sin texto en español | Obligaría a repetir cada texto en el frontend y a publicar el frontend con cada código nuevo. |
| Texto propio del frontend por código, con `detail` de respaldo | Dos textos para el mismo error que pueden divergir; el responsable eligió un solo dueño, el backend (2026-12-14). |
| El estado HTTP en `ErrorCode` | Ataría el dominio a HTTP; el dominio solo dice qué regla se rompió. |
| `@ControllerAdvice` con `@ExceptionHandler` | Solo atiende a controladores anotados; las rutas funcionales (`RouterRest`) y los errores de WebFlux, como una ruta inexistente, pasan por `WebExceptionHandler`. |
| Responder 400 a un evento de auditoría inválido | Le diría al usuario que corrija algo que no puede corregir: el evento lo arma el código. |
| Dejar el traductor en `co.hielosgm.config` | Funciona sin cambiar reglas, pero mezcla HTTP con el armado de la aplicación. |
| Mantener `shared` solo en el modelo | Obligaría a repetir ayudantes en cada módulo o a meterlos en un módulo de negocio. |

## Consecuencias

**Positivas**

- Todas las respuestas de error tienen la misma forma, con un texto en español que el frontend muestra tal cual y un código que puede usar y probar.
- Ningún error filtra mensajes internos, trazas ni datos de la solicitud.
- La clave reutilizada y el conflicto de versión dejan de responder 500.
- Cada capa tiene un lugar verificado para lo reutilizable, sin crear dependencias entre módulos.

**Negativas y riesgos**

- Cada código nuevo exige tocar tres lugares (enum, OpenAPI y tabla de textos); `ErrorCodeTests` y `ApiErrorHandlerTests` fallan si falta alguno.
- Un `shared` puede crecer hasta volverse un cajón de sastre; se revisa en cada plan que lo use.
- Un texto mal redactado en el backend llega tal cual a la pantalla; las pruebas de `ApiErrorHandlerTests` revisan que cada texto esté en español.

## Seguimiento

- Plan de ejecución: [NFR-UX-001-backend.md](../planes/NFR-UX-001-backend.md).
- Los errores por campo (qué dato del formulario falló) se decidirán con el primer endpoint funcional que los necesite.
- Precisión del 2026-12-14 (`NFR-UX-001`, frontend): `apiErrorInterceptor` convierte cada respuesta de error en `ApiError` con el `code` del contrato y el `detail` del backend como mensaje. El frontend agrega dos códigos propios en el enum `ApiErrorCode`: `NETWORK_ERROR` (sin respuesta del servidor) y `UNKNOWN_ERROR` (respuesta sin Problem Details o con un código que aún no conoce, que también muestra el `detail`). Solo esos casos, y un `detail` vacío, usan un texto del frontend ([plan](../planes/NFR-UX-001-frontend.md)).
