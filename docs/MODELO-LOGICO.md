# Modelo lógico y contratos API — Hielos G&M MVP

**Estado:** borrador SDD; requiere validación de reglas de dominio antes de congelar OpenAPI.  
**Alcance:** modelo lógico de acceso, sedes, catálogo, compras/costos, inventario, operación comercial, caja, migración inicial y métricas.

## Decisión de modelado

Pedido y Venta son presentaciones/estados de una sola entidad persistida, `CommercialOperation`. Tiene un `id` técnico y un `operationNumber` interno que se presenta como folio en español. Por organización, las series `COT-`, `OP-` y `DOC-` son independientes, comienzan en `000001` y nunca reutilizan números; Pedido y Venta comparten `OP-`. El folio de operación es único por organización. Se muestra como pedido hasta completar entregas; al completarse o cerrarse por cancelación del saldo, pasa a mostrarse como venta. Una operación inmediata nace completada solo si hay inventario suficiente para despachar toda la cantidad; si no, se bloquea sin cambios. Una cotización sigue siendo entidad propia y puede originar una operación.

## Relaciones principales

```mermaid
erDiagram
    ORGANIZATION ||--o{ SITE : groups
    ORGANIZATION ||--o{ USER : authenticates
    ORGANIZATION ||--o{ ROLE : defines
    ROLE }o--o{ PERMISSION : contains
    USER ||--o{ USER_SITE_ROLE : assigned
    SITE ||--o{ USER_SITE_ROLE : scopes
    ROLE ||--o{ USER_SITE_ROLE : grants
    SITE ||--o{ COMMERCIAL_OPERATION : handles
    SITE ||--o{ STORAGE_LOCATION : contains
    CUSTOMER o|--o{ COMMERCIAL_OPERATION : identifies
    QUOTE o|--o| COMMERCIAL_OPERATION : originates
    QUOTE ||--|{ QUOTE_LINE : includes
    INPUT ||--o{ QUOTE_LINE : packages
    COMMERCIAL_OPERATION ||--|{ OPERATION_LINE : includes
    INPUT ||--o{ OPERATION_LINE : packages
    COMMERCIAL_OPERATION ||--o{ DELIVERY : fulfilled_by
    MIGRATION_BATCH ||--o{ DELIVERY : imports
    DELIVERY ||--|{ DELIVERY_LINE : details
    DELIVERY_LINE ||--|{ DELIVERY_INVENTORY_ALLOCATION : draws_from
    STORAGE_LOCATION ||--o{ DELIVERY_INVENTORY_ALLOCATION : supplies
    PRODUCTION_BATCH ||--o{ DELIVERY_INVENTORY_ALLOCATION : valued_from
    SITE ||--o{ CUSTOMER_RECEIPT : receives
    MIGRATION_BATCH ||--o{ CUSTOMER_RECEIPT : imports
    CUSTOMER_RECEIPT ||--|{ RECEIPT_DISTRIBUTION : classified_as
    COMMERCIAL_OPERATION ||--o{ RECEIPT_DISTRIBUTION : paid_by
    RECEIPT_DISTRIBUTION ||--o| CUSTOMER_CREDIT : may_create
    RECEIPT_DISTRIBUTION ||--o| INTERSITE_OBLIGATION : may_create
    COMMERCIAL_OPERATION ||--o| INTERSITE_OBLIGATION : funded_for
    INTERSITE_OBLIGATION ||--o{ INTERSITE_SETTLEMENT : settled_by
    INTERSITE_SETTLEMENT ||--|{ MONEY_MOVEMENT : posts
    CUSTOMER_RECEIPT ||--|| MONEY_MOVEMENT : posts
    CUSTOMER ||--o{ CUSTOMER_CREDIT : holds
    CUSTOMER_CREDIT ||--o{ CUSTOMER_CREDIT_APPLICATION : applies
    COMMERCIAL_OPERATION ||--o{ CUSTOMER_CREDIT_APPLICATION : receives
    ORGANIZATION ||--o{ PRODUCT : configures
    DELIVERY_LINE ||--o{ PRODUCT_RETURN : returned_by
    PRODUCT ||--|{ RECIPE_COMPONENT : consumes
    INPUT ||--o{ RECIPE_COMPONENT : used_by
    SITE ||--o{ PURCHASE : receives
    MIGRATION_BATCH ||--o{ PURCHASE : imports
    SUPPLIER o|--o{ PURCHASE : supplies
    PURCHASE ||--|{ PURCHASE_LINE : includes
    SITE ||--o{ PRODUCTION_BATCH : produces
    STORAGE_LOCATION ||--o{ PRODUCTION_BATCH : stores
    INPUT ||--o{ PRODUCTION_BATCH : packages
    MIGRATION_BATCH ||--o{ PRODUCTION_BATCH : imports
    SITE ||--o{ INVENTORY_LOSS : records
    INPUT ||--o{ INVENTORY_LOSS : may_be_lost
    PRODUCT ||--o{ INVENTORY_LOSS : may_be_lost
    INVENTORY_LOSS ||--|| INVENTORY_MOVEMENT : posts
    PRODUCTION_BATCH o|--o{ INVENTORY_LOSS : may_cause
    PRODUCTION_BATCH ||--o{ INVENTORY_MOVEMENT : creates
    SITE ||--o{ ACCOUNT : manages
    ACCOUNT ||--o{ MONEY_MOVEMENT : records
    MIGRATION_BATCH ||--o{ MONEY_MOVEMENT : imports
    MIGRATION_BATCH ||--o{ INVENTORY_MOVEMENT : imports
    MIGRATION_BATCH ||--o{ COMMERCIAL_OPERATION : imports
    MIGRATION_BATCH ||--o{ EXPENSE : imports
    SITE ||--o{ OPENING_BALANCE : starts_with
    MIGRATION_BATCH ||--o{ OPENING_BALANCE : initializes
    COMMERCIAL_OPERATION ||--o{ AUDIT_LOG : audited_by
```

## Entidades lógicas

### Organización, acceso y sedes

| Entidad | Campos principales | Reglas |
|---|---|---|
| `Organization` | `id`, `name?`, `settings` (perfil y datos adicionales de comprobantes), `status` | Una organización inicial; preparada para aislar futuros clientes si se decide ofrecer el producto como SaaS. La instalación la crea sin nombre; el nombre llega con el perfil del negocio. |
| `Site` | `id`, `organizationId`, `name`, `status` (`ACTIVE`), `version` | Cada operación y movimiento pertenece a una sede; los informes agregan sedes seleccionadas. Una sede puede tener varios almacenamientos configurables. Solo el Administrador la crea y edita. El nombre es único en la organización sin distinguir mayúsculas; `version` es el bloqueo optimista de su edición (`FR-ORG-003`). |
| `StorageLocation` | `id`, `organizationId`, `siteId`, `name`, `unitId`, `capacity`, `status` (`ACTIVE`), `version` | Almacenamiento físico dentro de una sede, con unidad de medida (`MeasurementUnit`) y capacidad propias. Solo admite inventario de productos de su misma unidad; su unidad se cambia por otra activa mientras no tenga inventario asignado; superar su capacidad se advierte, no se bloquea; no se puede reducir su capacidad por debajo de las existencias asignadas. Se lee, se crea y se edita solo desde la sede activa; `version` es el bloqueo optimista de su edición; desde otra sede no existe (`FR-ORG-002`, [ADR-011](adr/ADR-011-sede-activa.md)). |
| `User` | `id`, `organizationId`, `name`, `email`, `passwordHash?`, `status` (`PENDING_PASSWORD`/`ACTIVE`), `createdAt` | El Administrador inicial se provisiona con nombre y correo obligatorios y crea su contraseña mediante un enlace enviado al correo. Sin contraseña el usuario queda `PENDING_PASSWORD` y no puede iniciar sesión; al crearla pasa a `ACTIVE`. El correo es único. Nunca almacenar contraseñas en texto plano. La baja lógica conserva auditoría e historial. |
| `Role` | `id`, `organizationId`, `name`, `scope` (`ORGANIZATION`/`SITE`), `status` | El rol Administrador tiene alcance de organización, incluidas sedes futuras; los roles adicionales son de sede. |
| `Permission` | `code`, `name`, `description` | Catálogo fijo de la aplicación; no se crean permisos arbitrarios. |
| `RolePermission` | `roleId`, `permissionCode` | Asigna permisos predefinidos a un rol; cambios auditados. |
| `UserSiteRole` | `userId`, `siteId?`, `roleId`, `status` | `siteId` vacío solo para el rol Administrador. Máximo un rol activo por (`userId`, `siteId`). Siempre queda un administrador activo. |
| `Session` | `id`, `userId`, `tokenHash`, `userAgent?`, `createdAt`, `expiresAt`, `revokedAt?` | Vigencia mínima de 24 horas, hoy fija y sin renovación; cerrar sesión o restablecer la contraseña revoca el token, y una sesión revocada o vencida no sirve. Un usuario puede tener varias abiertas, ve solo las suyas y cierra cualquiera (`FR-ACC-011`). `userAgent` guarda el navegador y el sistema que abrieron la sesión, para mostrarlos y para el aviso por correo de cada nuevo ingreso (`FR-ACC-012`); llega con esos requisitos. No se guarda la IP. Solo se guarda el SHA-256 del token opaco, que viaja en una cookie `HttpOnly` ([ADR-009](adr/ADR-009-autenticacion-y-sesion.md)). |
| `PasswordResetToken` | `userId`, `tokenHash`, `expiresAt`, `usedAt?` | Enlace de un solo uso, válido 30 minutos, para recuperar la contraseña; también sirve para crear la inicial. MFA queda para el futuro. |

### Catálogo, costos, compras e inventario

| Entidad | Campos principales | Reglas |
|---|---|---|
| `MeasurementUnit` | `id`, `organizationId`, `name`, `symbol`, `status` (`ACTIVE`/`INACTIVE`), `version` | Unidad de medida de la organización. Nombre y símbolo únicos en la organización sin distinguir mayúsculas. Una inhabilitada no se usa en registros nuevos y la conservan los existentes; una en uso no se borra (`MEASUREMENT_UNIT_IN_USE`) y una sin uso sí, con auditoría. Dos unidades son compatibles solo si son la misma; no hay conversiones en el MVP (`FR-CAT-004`). |
| `Product` | `id`, `organizationId`, `name`, `baseUnitId`, `defaultPackageQuantity?`, `suggestedPricePerBaseUnit`, `active` | Producto configurable. En Hielos G&M la unidad base es kg, las cantidades vendidas son enteras y cada paquete usa un insumo de empaque. |
| `Input` | `id`, `organizationId`, `name`, `unitId`, `type`, `isPackaging`, `packageCapacity?`, `capacityUnitId?`, `compatibleMinQuantity?`, `compatibleMaxQuantity?`, `active` | Incluye bolsas y otros insumos. Para Hielos G&M, los rangos iniciales son 2 kg: 1–3 kg; 6 kg: 4–6 kg; 12 kg: 7–15 kg. Los límites permiten sugerir empaques; por encima del rango el usuario puede elegir manualmente con advertencia, sin bloqueo. |
| `InputCostLayer` | `id`, `siteId`, `inputId`, `sourceType` (`PURCHASE`/`OPENING`/`TRANSFER`/`ADJUSTMENT`), `sourceId`, `unitCost`, `quantity`, `remainingQuantity`, `effectiveAt` | Capa de costo para consumir insumos por FIFO en cada sede. Una transferencia conserva el costo de las capas que salen. |
| `Recipe` / `RecipeComponent` | `productId`, `version`, `validFrom`, `inputId`, `quantity` | Define insumos consumidos por unidad o lote de producto; se conserva la versión aplicada. |
| `CostComponent` | `id`, `componentKey`, `siteId`, `validFrom` (fecha y hora), `name`, `details`, `costPerBaseUnit`, `paidExpenseId?` | Componentes manuales por sede (agua, energía, gasolina, depreciación). `validFrom` es la fecha de registro (en migración, la indicada). Cada uno rige desde `validFrom` hasta que se registre un cambio. Se aplica la tarifa vigente en la fecha de entrega. El pago de un recibo afecta caja, no utilidad. Cada fila es una versión de `componentKey`: reemplaza la anterior y con valor 0 lo retira. |
| `Purchase` / `PurchaseLine` | `id`, `siteId`, `effectiveAt`, `supplierId?`, `receiptStatus` (`PENDING`/`RECEIVED`), `receivedAt?`, `paymentStatus` (`UNPAID`/`PARTIALLY_PAID`/`PAID`), `inputId`, `quantity`, `unitCost`, `excludedFromReplacementCost`, `migrationBatchId?` | La recepción, completa y única, aumenta inventario, crea una `InputCostLayer` y, salvo compra excepcional, actualiza el costo de reposición; cada pago genera su movimiento de dinero. Las compras conservan costos históricos. |
| `Supplier` | `id`, `organizationId`, `name`, `contact`, `status` | Directorio opcional de proveedores usado por compras y saldos por pagar. |
| `ProductionBatch` | `id`, `siteId`, `storageLocationId`, `origin` (`PRODUCTION`/`OPENING`/`REPACK`/`ADJUSTMENT`), `sourceBatchId?`, `productId`, `packageInputId`, `packageCount`, `remainingPackageCount`, `quantityPerPackage`, `totalQuantity`, `effectiveAt`, `createdBy`, `recipeSnapshot?`, `inputCostSnapshot?`, `openingUnitTotalCost?`, `initialUnitCost`, `excludesRate`, `migrationBatchId?` | `createdBy` identifica a quien registra el lote; no se necesita un campo para el fabricante físico. Cada lote consume insumos y una bolsa por paquete, y agrega producto terminado al almacenamiento indicado; si supera su capacidad, se advierte antes de confirmar. Los insumos se valoran al costo FIFO de las capas consumidas; la tarifa por unidad base se aplicará al entregar/vender; `initialUnitCost` guarda el costo por bolsa al producirse, usado en descuento especial. El despacho usa FIFO. `totalQuantity` se calcula como paquetes por cantidad por paquete. La bolsa consumida es la que elige el usuario. Un lote `OPENING` representa inventario inicial: no consume insumos y usa `openingUnitTotalCost` (hielo y empaque). Un lote `REPACK` referencia en `sourceBatchId` el lote del que provienen las bolsas. `excludesRate` es verdadero en `OPENING` y lo heredan sus lotes derivados. Un lote `ADJUSTMENT` copia los costos de la última producción o carga inicial de ese peso. |
| `InventoryBalance` | `siteId`, `storageLocationId?`, `itemId`, `quantityPerPackage?`, `currentQuantity` | Proyección derivable de movimientos; el producto terminado se asigna a un almacenamiento, se lleva en número de bolsas selladas por peso (`quantityPerPackage`) y se actualiza en la misma transacción que cada movimiento. |
| `InventoryMovement` | `id`, `siteId`, `storageLocationId?`, `itemId`, `quantityPerPackage?`, `quantity`, `movementType`, `referenceId?`, `effectiveAt`, `recordedAt`, `createdBy`, `migrationBatchId?` | Libro de inventario para compras, producción, reempaques, entregas, traslados de insumos entre sedes, saldos iniciales, pérdidas y ajustes. Para producto terminado, `quantity` es número de bolsas. En la migración conserva la fecha efectiva y la fecha de captura. |
| `InventoryLoss` | `id`, `siteId`, `storageLocationId?`, `itemId`, `itemType`, `quantity`, `stage`, `reasonCode`, `notes?`, `effectiveAt`, `createdBy`, `selectedCostComponents`, `appliedUnitCost`, `totalCost`, `productionBatchId?`, `migrationBatchId?` | Registra insumos o productos dañados/perdidos. El usuario elige los componentes que entran al cálculo y el sistema guarda selección y costo aplicado como historial. Crea un movimiento negativo de inventario y reconoce el costo una vez, sin generar venta ni movimiento de dinero. Tipos sugeridos: `DAMAGED`, `DROPPED`, `SPOILED`, `PROCESS_FAILURE`, `OTHER`. |
| `InventoryAdjustment` | `id`, `siteId`, `itemId`, `quantityPerPackage?`, `quantityDifference`, `reason`, `status` (`PENDING`/`DECIDED`), `treatment?` (`LOSS`/`QUANTITY_ONLY`), `surplusUnitCost?`, `effectiveAt`, `createdBy` | Ajuste por conteo físico. El inventario cambia al decidir el Administrador; `LOSS` reconoce el costo del faltante y un sobrante entra al costo vigente. |

### Cotizaciones y operación comercial

| Entidad | Campos principales | Reglas |
|---|---|---|
| `Quote` / `QuoteLine` | `id`, `organizationId`, `quoteNumber`, `siteId`, `requestChannel`, `customerContact`, `createdAt`, `expiresOn`, `convertedAt?`, `productId`, `packageInputId?`, `packageCount`, `quantityPerPackage`, `quotedPricePerBaseUnit`, `estimatedCostPerBaseUnit?` | La cotización hereda la sede activa de la sesión y conserva esa sede. `expiresOn` es la fecha calendario 30 días después de `createdAt` en `America/Bogota`; no se convierte desde el inicio de ese día. Una tarea diaria a las 18:00 elimina cotizaciones vencidas no convertidas y sus comprobantes, y registra la cantidad eliminada. El empaque puede sugerirse y el usuario lo elige. Las convertidas conservan el vínculo con su operación. |
| `CommercialOperation` | `id`, `organizationId`, `siteId`, `operationNumber`, `origin` (`QUOTE`/`DIRECT`/`MIGRATED`), `saleType` (`IMMEDIATE`/`ORDER`), `quoteId?`, `customerId?`, `effectiveAt`, `scheduledDeliveryDate?`, `scheduledDeliveryTime?`, `specialDiscount`, `deliveryStatus`, `paymentTerms` (`DUE_ON_RECEIPT`/`CREDIT`), `paymentStatus`, `creditDueDate?`, `createdBy`, `createdAt`, `migrationBatchId?`, `completedAt?` | Un registro para pedido/venta. `operationNumber` es el folio mostrado al usuario. `scheduledDeliveryDate` es obligatoria en pedidos programados. En operaciones a crédito, `customerId` y `creditDueDate` son obligatorios; la fecha aplica al saldo total; se permiten uno o varios abonos antes o después. Si queda saldo tras esa fecha, se muestra vencida y se siguen aceptando abonos. Toda deuda del cliente o saldo a favor exige `customerId`; el saldo entre sedes pendiente no es deuda del cliente. |
| `OperationLine` | `operationId`, `productId`, `packageInputId`, `requestedPackageCount`, `quantityPerPackage`, `totalQuantity`, `cancelledPackageCount`, `substitutedPackageCount`, `replacesLineId?`, `agreedPricePerBaseUnit` | Guarda cantidad, empaque y precio acordado. Antes de la primera entrega pueden editarse con auditoría; después quedan congelados, salvo el cambio de presentación del saldo con los mismos kg y precio por kg, también auditado: la línea original registra lo sustituido y se crea una línea nueva con `replacesLineId`. No congela la tarifa por kg; esta se aplica al entregar. El total se calcula a partir de paquetes por cantidad por paquete. |
| `Delivery` / `DeliveryLine` | `id`, `operationId`, `effectiveAt`, `createdBy`, `productId`, `operationLineId`, `packageInputId`, `deliveredPackageCount`, `quantityPerPackage`, `deliveredQuantity`, `appliedPricePerBaseUnit`, `appliedRateCostPerBaseUnit`, `appliedInputCost`, `totalAppliedCost`, `replacementForReturnId?`, `migrationBatchId?` | Cada despacho queda en una entrega; puede ser inmediato o parcial. El sistema descuenta automáticamente por FIFO entre los lotes de los almacenamientos compatibles de esa sede. El precio acordado queda bloqueado desde la primera entrega; cada línea guarda precio, tarifa vigente (o costo inicial si hay descuento especial), costo físico asociado y origen de inventario para preservar el cálculo histórico. Una entrega de reposición referencia la devolución, tiene precio cero y suma su costo. La línea registra la presentación realmente entregada, que puede diferir de la solicitada si el cliente acepta. |
| `DeliveryInventoryAllocation` | `id`, `deliveryLineId`, `productionBatchId`, `storageLocationId`, `quantity`, `appliedInputUnitCost?`, `appliedUnitTotalCost?` | Desglosa de qué lotes y almacenamientos salió cada entrega, permitiendo combinar varias ubicaciones en una misma línea y conservar costo por lote. Si el lote tiene `excludesRate`, aplica `appliedUnitTotalCost` sin sumar la tarifa por kg. |
| `CustomerReceipt` | `id`, `customerId?`, `receivingSiteId`, `effectiveAt`, `recordedAt`, `totalAmount`, `paymentMethod`, `accountId`, `createdBy`, `reference`, `migrationBatchId?` | Captura una sola vez el dinero total que recibió la sede 1. En un pedido compartido, una parte se aplica a su venta y otra genera una obligación interna a favor de la sede 2; no se registra un segundo cobro al cliente. |
| `ReceiptDistribution` | `id`, `customerReceiptId`, `type` (`OPERATION_PAYMENT`/`RECEIVABLE_PAYMENT`/`INTERSITE_BALANCE`/`CUSTOMER_CREDIT`/`OTHER_INCOME`), `amount`, `operationId?`, `openingBalanceId?` | Clasifica cada parte del dinero recibido. `OPERATION_PAYMENT` aplica a una operación, primero a lo entregado; `RECEIVABLE_PAYMENT` a una cartera de apertura, sin afectar utilidad; `INTERSITE_BALANCE` crea una obligación para otra sede; `CUSTOMER_CREDIT` conserva un saldo a favor; `OTHER_INCOME` es una gratificación confirmada. La suma debe igualar el recaudo total. |
| `InterSiteObligation` | `id`, `debtorSiteId`, `creditorSiteId`, `receiptDistributionId?`, `creditorOperationId?`, `openingBalanceId?`, `amount`, `settledAmount`, `inTransitAmount`, `status`, `createdAt` | Representa el importe recibido por la sede 1 que corresponde a la operación de la sede 2. La sede 2 mantiene abierta la cuenta de pago de su operación hasta confirmar el total. Saldo aún no enviado = `amount - settledAmount - inTransitAmount`. Una obligación de apertura usa `openingBalanceId` y no requiere recaudo ni operación. |
| `InterSiteSettlement` | `id`, `obligationId`, `sourceAccountId`, `destinationAccountId?`, `amount`, `receivedAmount?`, `status` (`SENT`/`PARTIALLY_RECEIVED`/`RECEIVED`/`CLOSED_WITH_DIFFERENCE`), `differenceResolution?` (`LOSS`/`REPLACED`), `resolutionReason?`, `sentAt`, `sentBy`, `receivedAt?`, `receivedBy?`, `reason` | Cada abono sale de la cuenta de sede 1 y queda en tránsito. Sede 2 confirma lo que realmente recibió; la diferencia sigue en tránsito con nota hasta registrarla como pérdida con motivo o reponerla. Lo confirmado reduce el saldo de la operación, sin otro cobro al cliente ni venta. Con `LOSS`, la sede 1 asume la diferencia, que reduce su utilidad y la operación acreedora queda pagada. |
| `CustomerCredit` | `id`, `customerId`, `availableBalance`, `status` | Saldo a favor por sobrepago; requiere identificar al cliente y solo puede aplicarse a productos, no retirarse en efectivo. También puede originarse en un sobrante de anticipo o una devolución. |
| `CustomerCreditApplication` | `id`, `customerCreditId`, `operationId`, `amount`, `appliedAt` | Consume saldo a favor al pagar una operación; puede aplicarse de forma parcial. |
| `InventoryReservation` (campo/proyección) | `operationLineId`, `requestedQuantity`, `reservedQuantity`, `pendingQuantity` | Checkbox desmarcado por defecto. Si se marca, reserva disponibilidad existente; muestra faltantes como `PENDING_AVAILABILITY` y las entradas nuevas completan reservas según prioridad acordada. No requiere tabla propia en el MVP. |
| `ProductReturn` | `id`, `deliveryLineId`, `deliveryInventoryAllocationId`, `packageCount`, `effectiveAt`, `inventoryOutcome` (`RESTOCKED`/`LOSS`), `lossScope?` (`PACKAGE_ONLY`/`PACKAGE_AND_CONTENT`), `moneyOutcome` (`REFUND`/`CUSTOMER_CREDIT`/`REPLACEMENT`/`DEBT_REDUCTION`), `amount`, `reason`, `createdBy` | Devolución aceptada. Resta el precio en su periodo salvo con `REPLACEMENT`; `RESTOCKED` recupera el costo; al volver al inventario conserva fecha y costo del lote original. Con `PACKAGE_ONLY`, el contenido se reempaca automáticamente conservando fecha y costo. |

### Caja, gastos y análisis

| Entidad | Campos principales | Reglas |
|---|---|---|
| `Account` | `id`, `siteId`, `type` (`CASH`/`TRANSFER`), `name`, `status` | Una cuenta lógica por medio/sede, aunque el banco físico coincida. |
| `MoneyMovement` | `id`, `accountId?`, `effectiveAt`, `recordedAt`, `amount`, `movementType`, `category?`, `referenceType?`, `referenceId?`, `createdBy`, `reason`, `migrationBatchId?` | Libro trazable para recaudos, compras pagadas, gastos, saldos iniciales, aportes (`OWNER_CONTRIBUTION`), otros ingresos (`OTHER_INCOME`), transferencias, dinero en tránsito entre sedes (`INTERSITE_TRANSIT`), devoluciones, otras salidas y ajustes. Toda salida se clasifica y lleva motivo. Una salida superior al saldo disponible de la cuenta seleccionada se rechaza y no crea movimiento; si los fondos están en otra cuenta, primero debe registrarse una transferencia válida. Los saldos de cuenta no pueden ser negativos, salvo en migración `OPEN`. Aportes y otros ingresos aumentan caja, pero no son venta ni margen; se reportan por separado. Un sobrepago se registra como `CustomerCredit` salvo confirmación de gratificación. Una transferencia no es ingreso ni gasto. |
| `Expense` | `id`, `siteId`, `effectiveAt`, `type` (`PRODUCT_COST`/`OPERATING_EXPENSE`), `category`, `description`, `amount`, `accountId`, `createdBy`, `costComponentId?`, `migrationBatchId?` | El pago afecta caja una vez. Los costos de producto aportan al costo por kg; gastos operativos reducen utilidad. Compras de inventario usan `Purchase`, no `Expense`. |
| `OpeningBalance` | `id`, `siteId`, `balanceType`, `accountId?`, `itemId?`, `itemType?`, `quantityPerPackage?`, `unitTotalCost?`, `referenceType?`, `referenceId?`, `effectiveAt`, `dueDate?`, `quantity?`, `amount?`, `createdBy`, `createdAt`, `migrationBatchId?` | Fija saldos inmediatamente antes de la fecha inicial. `balanceType`: `CASH_ACCOUNT`, `INVENTORY`, `CUSTOMER_RECEIVABLE`, `CUSTOMER_CREDIT`, `SUPPLIER_PAYABLE` o `INTERSITE_OBLIGATION`. Cada `CUSTOMER_RECEIVABLE` es independiente de las operaciones, sin productos, e incluye cliente, referencia, saldo y vencimiento; cada `SUPPLIER_PAYABLE` no exige registrar la compra anterior e incluye proveedor, referencia, saldo y vencimiento. Un hecho previo se representa por movimiento o saldo inicial, nunca ambos. Las bolsas terminadas se cargan por peso, cantidad y `unitTotalCost` (hielo y empaque) y generan un lote `OPENING`; los insumos exigen costo unitario (`unitTotalCost`) y generan una `InputCostLayer`. No es ingreso ni utilidad. |
| `MigrationBatch` | `id`, `startDate`, `endDate`, `inputType` (`MANUAL`/`EXCEL`), `status` (`OPEN`/`CLOSED`), `createdBy`, `createdAt`, `completedAt?` | Agrupa la reconstrucción inicial, permite revisar el avance y ayuda a prevenir duplicados. Abierta, admite cualquier orden, negativos advertidos y recálculo; para cerrarse no puede haber negativos ni ventas sin costo. El MVP captura manualmente; la carga desde Excel es futura. La operación diaria empieza al cerrarla. |
| `Customer` | `id`, `organizationId`, `name`, `contact`, `suggestedPricePerBaseUnit?`, `defaultCreditTermDays?` | Puede existir como texto de contacto en una cotización; el registro de cliente es opcional para cotizar. |
| `Partner` | `id`, `name`, `contact`, `coverageArea`, `products`, `status` | Directorio de revendedores/aliados por zona. |
| `GeneratedDocument` | `id`, `operationId?`, `quoteId?`, `documentNumber`, `format`, `createdAt`, `location?` | Cada emisión PDF/PNG tiene folio documental único y referencia el folio comercial de la cotización u operación. Regenerar crea una nueva emisión documental, sin cambiar el folio comercial ni alterar la operación. Los comprobantes de una cotización eliminada se eliminan con ella. |
| `AuditLog` | `id`, `entityType`, `entityId`, `action`, `previousValue`, `newValue`, `createdBy`, `createdAt`, `reason?` | Inmutable; conserva quién, cuándo y qué cambió en acciones sensibles. `previousValue` y `newValue` guardan solo los campos que cambiaron, nunca la entidad completa ni contraseñas u otros datos sensibles. |

## Catálogo inicial de permisos

El sistema inicia con el rol `ADMINISTRATOR`, que recibe todos los permisos del catálogo. El administrador puede crear roles adicionales y combinar estos permisos por sede. No se crean códigos de permiso en tiempo de ejecución.

| Código | Alcance |
|---|---|
| `ACCESS_MANAGE` | Crear, inhabilitar y asignar usuarios; administrar roles y permisos. |
| `CATALOG_MANAGE` | Crear productos, insumos, empaques y recetas. Delegable por el Administrador. |
| `COSTS_MANAGE` | Registrar y actualizar costos y precios sugeridos. |
| `PURCHASES_MANAGE` | Registrar compras, recepciones y pagos a proveedores. |
| `PRODUCTION_MANAGE` | Registrar lotes de producción, reempaques y responsables. |
| `INVENTORY_MANAGE` | Consultar existencias, apartar inventario, registrar pérdidas y conteos, y transferir insumos entre sedes. |
| `COMMERCIAL_MANAGE` | Crear y editar cotizaciones, pedidos y ventas; registrar clientes y aliados. |
| `DELIVERIES_MANAGE` | Registrar entregas y cierre de saldos pendientes. |
| `RECEIPTS_MANAGE` | Registrar recaudos, abonos, aplicaciones y créditos de clientes. |
| `EXPENSES_MANAGE` | Registrar gastos y desembolsos vinculados a costos. |
| `CASH_MOVEMENTS_MANAGE` | Registrar aportes, transferencias, devoluciones de dinero, ajustes, y envíos y confirmaciones entre sedes. |
| `REPORTS_VIEW` | Consultar métricas y reportes de sedes autorizadas. |
| `DOCUMENTS_GENERATE` | Generar y descargar comprobantes comerciales. |
| `MIGRATION_MANAGE` | Registrar saldos de apertura y movimientos de la migración inicial. |
| `RESERVATION_OVERRIDE` | Vender inventario apartado para otro pedido. |
| `SPECIAL_DISCOUNT_APPLY` | Aplicar descuento especial. |
| `RETURNS_MANAGE` | Aceptar devoluciones. |
| `REVERSALS_MANAGE` | Anular con reverso cualquier registro, incluidos pagos, gastos y compras. |

Crear y editar sedes y almacenamientos, decidir un ajuste por conteo y resolver un dinero perdido en tránsito es exclusivo del rol `ADMINISTRATOR`.

## Estados de operación

| Estado | Significado | Se muestra en |
|---|---|---|
| `PENDING` | No hay entregas y queda cantidad pendiente | Pedidos |
| `PARTIALLY_DELIVERED` | Hay entregas, pero el saldo sigue pendiente y no se ha cancelado | Pedidos |
| `COMPLETED` | Se entregó toda la cantidad acordada | Ventas |
| `COMPLETED_PARTIALLY` | Se entregó una parte y el saldo restante se canceló formalmente; cada entrega ya contó como venta, al precio congelado desde la primera | Ventas |
| `CANCELLED` | Cancelada antes de cualquier entrega | Pedidos cancelados/historial |
| `ANNULLED` | Venta inmediata cuya única entrega se anuló | Historial |

El pago usa estado independiente: `UNPAID`, `PARTIALLY_PAID` o `PAID`. Para una operación de la sede que recibió el dinero del cliente, se calcula con sus distribuciones `OPERATION_PAYMENT` y aplicaciones de créditos del cliente. Para una operación acreedora de otra sede, también cuentan las liquidaciones internas vinculadas a su `InterSiteObligation`; esas liquidaciones no son otro cobro al cliente. La obligación aún no liquidada no marca pagada la operación acreedora. El indicador `OVERDUE` se deriva cuando `creditDueDate` ya pasó y queda saldo por cobrar al cliente. La fecha prevista no bloquea abonos; un recaudo puede aplicarse parcial o totalmente y repetirse hasta pagar el saldo. El saldo a favor es un crédito del cliente separado, que puede aplicarse a otra operación. La reserva también es independiente: checkbox del usuario, desmarcado por defecto. Si el stock es insuficiente, aparta lo disponible y marca el remanente `PENDING_AVAILABILITY`; nuevas entradas van completando la reserva. No se confirma una entrega ni una venta inmediata por encima de las existencias disponibles.

## Invariantes transaccionales

1. `operationNumber` es único por organización, se asigna una vez al crear una `CommercialOperation` y nunca cambia ni se reutiliza. `quoteNumber` y cada `documentNumber` también son únicos por organización dentro de sus series `COT-` y `DOC-`.
2. Cada `Delivery`, `MoneyMovement`, cambio de estado y `AuditLog` se confirma atómicamente; un reintento no debe duplicar una entrega o recaudo.
3. La cantidad en kg entregada (sin reposiciones) más cancelada y sustituida no puede superar `totalQuantity` de la línea sin una edición auditada; se compara en kg porque la presentación entregada puede cambiar.
4. En una `OperationLine`, `totalQuantity` debe ser igual a `requestedPackageCount × quantityPerPackage`; para productos configurados en kg, las cantidades son números enteros. El usuario puede cambiar el empaque sugerido con advertencia. Una sustitución o cambio de presentación conserva los kg y el precio por kg.
5. Todo despacho descuenta inventario de la sede; reservar inventario solo aparta saldo disponible, no lo reduce físicamente.
6. Registrar una pérdida reduce el inventario del artículo y reconoce su costo una sola vez; no crea venta ni movimiento de caja.
7. La venta y el costo se reconocen en la fecha de cada entrega. El tablero distingue utilidad de ventas entregadas (ventas menos devoluciones, costos aplicados, pérdidas, dinero perdido en tránsito y gastos operativos pagados) y utilidad cobrada (margen proporcional a los pagos aplicados a lo entregado, menos pérdidas, dinero perdido en tránsito y gastos operativos, ajustado por devoluciones según lo ya pagado y por el costo de las reposiciones). Los recaudos se reconocen en caja en su fecha; una venta cobrada por otra sede cuenta como cobrada al confirmar la recepción. Ejemplo: venta de $100.000 con costo de $60.000, entregada en enero y pagada en febrero: enero muestra $40.000 de utilidad de ventas entregadas y $0 cobrada; febrero, $40.000 cobrada.
8. Al cancelar saldo tras entregas, el estado es `COMPLETED_PARTIALLY`; las entregas ya reconocidas no cambian, se libera la reserva restante y el sobrante pagado se devuelve o queda como saldo a favor.
9. En una operación atendida por dos sedes, cada sede registra su propia operación por lo entregado. Si la sede 1 recibe el pago total del cliente, registra su recaudo y crea una obligación por la parte de la sede 2. La sede 1 registra el envío y cierra su tarea; la sede 2 confirma después la recepción desde su operación. El dinero enviado pero no confirmado se identifica como `INTERSITE_TRANSIT`; al confirmar, se registra la entrada en la cuenta de sede 2 y se reduce el tránsito. Se permiten pagos parciales. No se crea un segundo cobro al cliente ni se duplica venta.
10. Una obligación entre sedes no puede enviarse por encima de su saldo aún no enviado (`amount - settledAmount - inTransitAmount`). Un envío solo reduce la cuenta de origen y aumenta el monto en tránsito; la confirmación reduce del tránsito solo lo recibido y aumenta la cuenta de destino. Los dos pasos deben quedar enlazados, ser auditables e idempotentes; al completar la recepción, el saldo transferido entre sedes se conserva en el consolidado.
11. Para reconstruir saldos desde una fecha elegida, se fija la apertura inmediatamente anterior a esa fecha y se aplican los movimientos migrados en adelante. No se suma también un saldo actual que ya incluya esos movimientos.
12. La suma de `ReceiptDistribution.amount` debe ser igual a `CustomerReceipt.totalAmount`. Cada parte se clasifica una sola vez como pago de operación, cartera de apertura, saldo a otras sedes, crédito del cliente o gratificación confirmada. `INTERSITE_BALANCE` se vincula a una obligación y a la operación acreedora correspondiente; no se trata como sobrepago del cliente.
13. Una salida superior al saldo disponible de la cuenta elegida se bloquea, no genera movimiento y muestra cuánto falta. Los saldos de caja/cuentas no pueden ser negativos, salvo durante una migración `OPEN`, donde se advierte. La salida afecta la utilidad solo si su clasificación corresponde a un gasto reconocido en el periodo; el pago de compras de inventario, deudas o transferencias no reduce utilidad por sí solo. La utilidad estimada puede ser negativa.
14. El saldo total de caja de una sede es igual a su saldo de efectivo más su saldo de transferencias. El consolidado suma los saldos de las sedes seleccionadas una sola vez.
15. Una producción, reempaque o entrada de producto terminado que deje las existencias por encima de la capacidad del `StorageLocation` de destino se advierte antes de confirmar y el usuario puede confirmarla; desde la advertencia, quien puede editar almacenamientos actualiza la capacidad (decisión del responsable, 2026-12-19). La configuración de capacidad no puede quedar por debajo de existencias actuales de ese almacenamiento.
16. Mientras la migración esté `OPEN`, los registros y correcciones recalculan costos posteriores; al cerrarse quedan fijos. En ese estado se admiten, con advertencia, saldos de caja e inventario negativos, incluso en entregas y ventas.
17. Una anulación (de cualquier registro, incluidos pagos, gastos y compras) crea movimientos inversos enlazados al original y se rechaza si lo registrado tiene usos posteriores no anulados o si deja caja o inventario en negativo fuera de la migración. Anular una entrega de pedido devuelve la cantidad a pendiente.
18. Pagos, gastos y compras se pueden editar con auditoría en cualquier momento; se bloquea una edición que deje caja o inventario en negativo y, con la migración cerrada, no se recalculan ventas ya costeadas ni lotes ya producidos. También pueden anularse con reverso. La edición conserva los valores anteriores en `AuditLog` y actualiza saldos en la misma transacción.
19. El descuento especial respeta FIFO y aplica a las unidades que tengan un costo de producción menor; si alcanzan para toda la compra, aplica a toda la venta, y si no, las demás van a precio y costo normales.
20. Superar la capacidad se advierte en cualquier estado de la migración y no impide cerrarla.
21. La utilidad usa el costo real (FIFO). El costo de reposición (última compra recibida no excepcional de la sede, o, sin compra propia, el último traslado recibido o el costo inicial) es informativo.
22. Un lote solo se asigna a un `StorageLocation` cuyo `unitId` sea el `baseUnitId` del producto.

## Contratos HTTP preliminares

Rutas sujetas a OpenAPI. Las operaciones que afectan inventario/caja deben ser autorizadas, auditables e idempotentes.

| Área | Operaciones preliminares |
|---|---|
| Autenticación | `POST /auth/login`, `POST /auth/logout`, `GET /auth/session`, `POST /auth/password-recovery`, `POST /auth/password-reset`; sesiones abiertas del usuario (`FR-ACC-011`): `GET /auth/sessions`, `DELETE /auth/sessions/{sessionId}`, `POST /auth/sessions/close-others` |
| Usuarios y roles | `GET/POST /users`, `PATCH /users/{id}/deactivation`, `GET/POST /roles`, `PUT /roles/{id}/permissions`, `PUT /users/{id}/site-roles` |
| Organización | `GET/POST /measurement-units` y `GET/PUT/DELETE /measurement-units/{id}` (`FR-CAT-004`), `GET/PATCH /organization/profile`, `PATCH /sites/{id}`, `GET/POST /storage-locations` y `GET/PUT /storage-locations/{id}` de la sede activa (encabezado `X-Site-Id`, [ADR-011](adr/ADR-011-sede-activa.md)) |
| Clientes, aliados y proveedores | `GET/POST /customers`, `GET/POST /partners`, `GET/POST /suppliers` |
| Sedes y catálogo | `GET/POST /sites`, `GET/POST /products`, `GET/POST /inputs`, `GET/POST /recipes` |
| Costos y compras | `GET/POST /cost-components`, `GET/POST /purchases`, `POST /purchases/{id}/receive`, `POST /purchases/{id}/payments` |
| Inventario/producción | `GET /inventory`, `POST /production-batches`, `POST /inventory/repacks`, `POST /inventory/adjustments`, `POST /inventory/transfers` (solo insumos) |
| Pérdidas de inventario | `POST /inventory/losses` |
| Migración inicial | `GET/POST /migration-batches`, `POST /migration-batches/{id}/opening-balances`, `POST /migration-batches/{id}/close` |
| Comercial | `POST /quotes`, `POST /quotes/{id}/convert`, `POST /operations`, `POST /operations/{id}/deliveries`, `PATCH /operations/{id}`, `POST /deliveries/{id}/returns`, `POST /deliveries/{id}/reversal`, `POST /production-batches/{id}/reversal` (los demás registros anulables siguen el patrón `/{id}/reversal`), `POST /customer-receipts` (aplicado a la operación de la sede que recibe), `POST /operations/{id}/close-balance` |
| Liquidaciones entre sedes | `POST /inter-site-obligations/{id}/settlements` (la sede 1 registra el envío), `POST /inter-site-settlements/{id}/confirm-receipt` (la sede 2 confirma recepción desde su operación), `POST /inter-site-settlements/{id}/resolve-difference` |
| Comprobantes | `POST /operations/{id}/receipts`, `POST /quotes/{id}/receipts` (formato `pdf` o `png` en el cuerpo) |
| Finanzas e informes | `GET/POST /expenses`, `PATCH /expenses/{id}`, `PATCH /purchases/{id}`, `PATCH /customer-receipts/{id}`, `GET/POST /cash-movements` (incluye `OTHER_INCOME`), `POST /account-transfers`, `GET /metrics?from=&to=&siteIds=` |




## Secuencia SDD

1. Revisar y aceptar requisitos funcionales y no funcionales derivados de `SPEC.md` y los modelos.
2. Validar entidades, estados e invariantes del modelo lógico contra esos requisitos.
3. Congelar OpenAPI con esquemas, ejemplos, autorización y errores HTTP.
4. Registrar decisiones de arquitectura (ADR) para módulos, persistencia, Spring/AWS, despliegue y observabilidad.
5. Implementar el flujo vertical prioritario.
6. Ampliar por módulos siguiendo los contratos y reglas acordadas.









