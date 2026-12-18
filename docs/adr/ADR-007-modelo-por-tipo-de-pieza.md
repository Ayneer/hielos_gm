# ADR-007 · Modelo del backend segmentado por tipo de pieza

**Estado:** aceptado  
**Fecha:** 2026-12-15  
**Cambios:** 2026-12-17, se agrega `model.<module>.value.utils` para ayudantes de los objetos de valor: clases `final` con sufijo `Utils` y solo métodos estáticos; la primera es `access.value.utils.HashUtils` (revisión del responsable, plan de [FR-ACC-001, backend](../planes/FR-ACC-001-backend.md)).  
**Precisa:** las secciones 2, 3 y 4 de [ADR-004](ADR-004-estructura-scaffold-backend.md) (paquetes del modelo y de los gateways, y sus sufijos) y la regla de ADR-004 que prohíbe el sufijo `Service`.  
**Requisitos relacionados:** [NFR-MNT-001](../requisitos/00-no-funcionales.md#nfr-mnt-001--idioma-técnico-y-de-documentación), [NFR-MNT-002](../requisitos/00-no-funcionales.md#nfr-mnt-002--módulos-con-límites-de-dominio-claros)

Los términos técnicos de este documento se definen en el [glosario técnico](../GLOSARIO-TECNICO.md).

## Contexto

Con [FR-ACC-009](../requisitos/01-acceso-sedes.md) el modelo de `access` llegó a 15 tipos en dos paquetes. En `co.hielosgm.model.access` convivían entidades (`User`, `Role`), objetos de valor (`EmailAddress`, `RawPassword`) y enums (`UserStatus`), y en `gateways` convivían puertos hacia la base (`UserRepository`) y hacia otros servicios (`MailSenderGateway`). Además, unos objetos de valor eran `record` y otros `class`. El responsable pidió que el modelo sea simétrico y que cada carpeta diga para qué sirve lo que contiene. También pidió que los puertos hacia otros servicios terminen en `Service`.

## Decisión

### 1. Una carpeta por tipo de pieza

El modelo de cada módulo, `model.shared` incluido, se divide en estos paquetes, y cada uno admite un solo tipo de declaración:

| Paquete | Qué contiene | Tipo de Java | Sufijo | Ejemplo |
|---|---|---|---|---|
| `model.<module>.entity` | Entidades: tienen identidad propia y se guardan por un repositorio | `record` | ninguno | `User`, `Role`, `PasswordResetToken` |
| `model.<module>.value` | Objetos de valor: se identifican por su contenido, validan al crearse y no cambian | `record` | `Value` | `EmailAddressValue`, `MoneyValue` |
| `model.<module>.value.utils` | Comprobaciones puras que comparten varios objetos de valor o entidades (precisión del 2026-12-17) | `final class`, constructor privado y solo métodos `static` | `Utils` | `HashUtils` |
| `model.<module>.enums` | Listas cerradas de valores | `enum` | ninguno | `UserStatus`, `ErrorCode`, `SystemActor` |
| `model.<module>.exception` | Reglas de negocio rotas | `class` que hereda de una excepción | `Exception` | `IdempotencyKeyReusedException`, `BusinessRuleException` |
| `model.<module>.gateways.repository` | Puertos de salida hacia la base de datos | `interface` | `Repository` | `UserRepository` |
| `model.<module>.gateways.service` | Puertos de salida hacia otros servicios (correo, generadores, algoritmos) | `interface` | `Service` | `MailSenderService`, `PasswordHasherService` |

- Un tipo del modelo no vive directamente en `model.<module>` ni en `model.<module>.gateways`.
- Las únicas `class` del modelo son las excepciones, porque Java exige heredar de `Throwable` y un `record` no puede heredar, y los ayudantes `*Utils` de `value.utils`, que no tienen estado ni se pueden crear. Todo lo demás es `record`, `enum` o `interface`, así que el compilador garantiza que el modelo es inmutable.
- Un `record` que guarda un objeto mutable (`List`, `Map`) lo copia en su constructor, como `AuditEntry`.
- Un objeto de valor que guarda un secreto (`RawPasswordValue`, `PasswordLinkTokenValue`) sobrescribe `toString()` para mostrar `***`.

### 2. El sufijo `Service` solo en `gateways.service`

[ADR-004, sección 4](ADR-004-estructura-scaffold-backend.md#4-nombres) prohibía el sufijo `Service` en todo el backend, porque suele terminar mezclando caso de uso, repositorio y utilidades. Esa prohibición se mantiene en todas las capas, con una sola excepción: una interfaz de `model.<module>.gateways.service`. Ahí el nombre dice exactamente qué es, un puerto hacia otro servicio, y no puede tener lógica. El sufijo `Gateway` deja de usarse. Los adaptadores siguen terminando en `Adapter` (`LogMailSenderAdapter` implementa `MailSenderService`).

### 3. El caso de uso solo orquesta

Un `UseCase` coordina el modelo y los gateways, y nada más. No declara tipos internos (`record`, `class` ni `enum`). Tampoco valida datos ni arma textos: validar es trabajo de un objeto de valor, y armar un correo o un enlace es trabajo del modelo. Los métodos privados solo nombran pasos del flujo. Por eso, en `ProvisionInitialAdministratorUseCase`:

- El `record Administrator` interno se reemplaza por los objetos de valor `PersonNameValue` (nombre sin espacios, hasta 150 caracteres, que ahora usa `User`) y `PublicUrlValue` (http o https, sin query ni fragmento y sin la barra final). Se crean antes de escribir nada, así que un dato inválido no deja rastro.
- El texto del correo pasa a `MailMessageValue.createPasswordInvitation`, y el enlace a `PasswordLinkTokenValue.createPasswordLink`.
- La auditoría usa `RecordAuditCommand.creation`, una forma genérica del módulo `audit` para registrar un registro creado.

### 4. Nombres que cambian

| Antes | Ahora |
|---|---|
| `access.User`, `Role`, `PasswordResetToken` | `access.entity.User`, `Role`, `PasswordResetToken` |
| `access.EmailAddress`, `RawPassword`, `PasswordLinkToken`, `MailMessage` | `access.value.EmailAddressValue`, `RawPasswordValue`, `PasswordLinkTokenValue`, `MailMessageValue` |
| `access.UserStatus`, `RoleScope` | `access.enums.UserStatus`, `RoleScope` |
| `access.gateways.UserRepository`, `RoleRepository`, `PasswordResetTokenRepository` | `access.gateways.repository.…` (mismos nombres) |
| `access.gateways.MailSenderGateway`, `PasswordHasherGateway`, `PasswordTokenGateway` | `access.gateways.service.MailSenderService`, `PasswordHasherService`, `PasswordTokenService` |
| `audit.AuditEntry`, `audit.gateways.AuditLogRepository` | `audit.entity.AuditEntry`, `audit.gateways.repository.AuditLogRepository` |
| `idempotency.IdempotencyRecord` | `idempotency.entity.IdempotencyRecord` |
| `idempotency.IdempotencyKey`, `StoredOutcome` | `idempotency.value.IdempotencyKeyValue`, `StoredOutcomeValue` |
| `idempotency.IdempotencyKeyReusedException` | `idempotency.exception.IdempotencyKeyReusedException` |
| `idempotency.gateways.IdempotencyRecordRepository`, `RequestFingerprintGateway` | `idempotency.gateways.repository.IdempotencyRecordRepository`, `idempotency.gateways.service.RequestFingerprintService` |
| `organization.Organization`, `organization.gateways.OrganizationRepository` | `organization.entity.Organization`, `organization.gateways.repository.OrganizationRepository` |
| `shared.Money` (`class`), `BusinessTime` (`class`), `EventTime` | `shared.value.MoneyValue`, `BusinessTimeValue`, `EventTimeValue` (los tres `record`) |
| `shared.ErrorCode`, `SystemActor` (`class` con la constante `ID`) | `shared.enums.ErrorCode`, `SystemActor` (`enum`; el actor es `SystemActor.APPLICATION.id()`) |

- Precisión del 2026-12-18 (`FR-ORG-003`): `RoleAssignmentValue` y `RoleScope` pasan de `access.value` y `access.enums` a `shared.value` y `shared.enums`, porque el solicitante (`RequesterValue`) lleva los roles a todos los módulos ([ADR-009, sección 7](ADR-009-autenticacion-y-sesion.md#7-quién-pide-en-cada-solicitud-fr-org-003)).
| `shared.BusinessRuleException` | `shared.exception.BusinessRuleException` |

*Precisión del 2026-12-16 (`FR-ACC-002`, [ADR-004, sección 4](ADR-004-estructura-scaffold-backend.md#4-nombres)):* los métodos pasan a nombres que dicen qué hacen. `PasswordLinkTokenValue.createPasswordLink` es ahora `buildCreatePasswordLink`, `PublicUrlValue.link` es `buildLink`, `RecordAuditCommand.creation` es `forCreatedRecord` (y el nuevo `forChangedRecord`), `BusinessTimeValue.capture` es `captureEventTime`, `PasswordHasherService.hash` y `matches` son `hashPassword` y `passwordMatchesHash`, e `IdempotencyRecordRepository.claim`, `complete` y `find` son `saveKeyIfAbsent`, `saveResult` y `findStoredOutcome`.

`RawPasswordValue` y `PasswordLinkTokenValue` también pasan de `class` a `record`. Los planes anteriores a esta decisión (`docs/planes/`) conservan los nombres de su momento.

Los esquemas de [OpenAPI](../openapi/hielos-gm.yaml) no cambian: el esquema `Money` y el parámetro `IdempotencyKey` describen el contrato de la API, no las clases de Java.

### 5. Verificación

`LayerNamingRules` (ArchUnit) lo verifica en el build con estas reglas, cada una con muestras inválidas en `conventionsfixture`:

- `layerPackages`: el modelo solo usa los paquetes de la tabla.
- `modelPieces`: `entity` solo tiene `record`; `value`, `record` que terminan en `Value`; `value.utils`, clases `final` que terminan en `Utils`, con constructores privados y solo métodos estáticos (muestras `utilsnotfinal`, `utilswithoutsuffix` y `utilswithinstancemethod`); `enums`, `enum`; y `exception`, subclases de `Throwable`.
- `portNaming`: los puertos son interfaces, que terminan en `Repository` en `gateways.repository` y en `Service` en `gateways.service`.
- `suffixPlacement`: `Repository`, `Service` y `Value` solo se usan en su paquete, y `Gateway` no se usa en ningún lado.
- `referenceNaming` (precisión del 2026-12-16, ADR-004): un campo que guarda un `Repository`, `Service`, `UseCase`, `Adapter`, `Handler` o `RouterRest` termina con ese sufijo (muestra `referencewithoutsuffix`).
- `useCaseNaming`: además de su único `execute`, un `UseCase` no declara tipos internos (muestra `usecasewithnestedtype`). Que un método privado no valide ni arme textos se revisa en la revisión de código, porque una regla automática no distingue un paso del flujo de una validación.

`ScaffoldLocation` reconoce el tipo de pieza. Las reglas entre módulos de `ModuleBoundaryRules` no cambian, porque la capa (`model` o `gateways`) y el módulo se leen igual que antes.

## Alternativas consideradas

| Alternativa | Por qué no |
|---|---|
| Dejar el modelo plano, como en el scaffold | Es lo que confundía: entidades, valores, enums y puertos mezclados, sin una regla de `record` o `class`. |
| Mantener el sufijo `Gateway` para otros servicios | El responsable prefiere `Service`. Dentro de `gateways.service` el nombre no es ambiguo y la regla lo limita a interfaces. |
| Sufijo `Vo` o `ValueObject` para los objetos de valor | `Vo` es una sigla que hay que conocer, y `ValueObject` alarga mucho los nombres (`EmailAddressValueObject`). |
| Llamar `validators` a los objetos de valor | Un validador revisa un dato ajeno y no lo guarda; estos objetos son el dato. Además, `Validator` ya es el nombre de Bean Validation en Spring. |
| Sufijo `Entity` en las entidades | En el scaffold, `*Entity` suele ser la clase de la tabla en el adaptador. Usarlo en el modelo confundiría las dos cosas. |
| Dejar `BusinessTime` como `class` en un paquete propio | Rompe la regla de "solo `record`, `enum`, `interface` y excepciones". Como `record`, el reloj es su único componente y sigue inyectándose igual. |

## Consecuencias

- Al abrir `model/<module>/` se ve el papel de cada pieza por su carpeta, y el nombre lo repite para `Value`, `Repository`, `Service` y `Exception`.
- Los `import` son más largos, porque el paquete tiene un segmento más.
- `PasswordLinkTokenValue.isHash` pasa a ser público, porque `PasswordResetToken` (en `entity`) ya no está en su paquete.
- `MoneyValue` y `BusinessTimeValue` exponen su componente (`amount()` y `clock()`) como todo `record`.

## Seguimiento

- Plan: [Segmentar el modelo por tipo de pieza](../planes/REFACTOR-backend-model-layout.md).
- Los casos de uso, los adaptadores y los puntos de entrada no cambian de estructura.
