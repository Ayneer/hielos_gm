# Modelo de dominio — Hielos G&M MVP

**Estado:** borrador de dominio para validar antes de arquitectura y API.  
**Propósito:** modelar el negocio completo del MVP, no solo el flujo de pedidos.

## Capacidades del negocio

| Capacidad | Problema que resuelve | Entidades principales |
|---|---|---|
| Organización y acceso | Aislar el negocio, sus sedes, usuarios y permisos | `Organization`, `Site`, `User`, `Role`, `Permission`, `UserSiteRole` |
| Catálogo y costos | Configurar qué se vende y cuánto cuesta producirlo | `Product`, `Recipe`, `CostComponent`, `Input` |
| Abastecimiento e inventario | Registrar compras, proveedores, existencias, producción, pérdidas y despachos por sede | `Purchase`, `PurchaseLine`, `Supplier`, `ProductionBatch`, `InventoryMovement`, `InventoryLoss` |
| Atención comercial | Cotizar, programar pedidos, entregar y registrar ventas | `Quote`, `CommercialOperation`, `Delivery`, `CustomerReceipt`, `ReceiptDistribution` |
| Finanzas | Controlar caja, recaudos, asignaciones, obligaciones y liquidaciones entre sedes, crédito del cliente, gastos, cartera y utilidad | `Account`, `CustomerReceipt`, `ReceiptDistribution`, `InterSiteObligation`, `InterSiteSettlement`, `CustomerCredit`, `MoneyMovement`, `Expense`, `OpeningBalance` |
| Migración inicial | Reconstruir saldos y movimientos desde una fecha elegida | `MigrationBatch`, `OpeningBalance` |
| Clientes y aliados | Consultar historial y referir aliados por zona | `Customer`, `Partner` |
| Comprobantes e informes | Compartir soportes y analizar el negocio por periodo/sedes | `GeneratedDocument`, `MetricQuery` |

## Modelo conceptual

### Organización y seguridad

- Una organización agrupa usuarios, sedes, configuración, operaciones e informes. Cada usuario interno accede con correo y contraseña; la recuperación de contraseña es por correo. La sesión dura al menos 24 horas y un usuario puede tener varias abiertas; cada usuario ve las suyas y cierra cualquiera, y cada nuevo inicio de sesión se le avisa por correo. MFA se deja para una versión futura.
- La base de datos se inicializa con un usuario Administrador y el rol `ADMINISTRATOR`. Para provisionarlo se requieren nombre y correo; la contraseña inicial se crea mediante un enlace enviado al correo; los enlaces de contraseña son de un solo uso y duran 30 minutos. El usuario puede completar después los demás datos de perfil. El administrador crea roles adicionales eligiendo permisos de un catálogo fijo; no crea permisos arbitrarios.
- El rol Administrador vale para toda la organización, incluidas las sedes futuras; los demás roles se asignan por sede, uno por usuario y sede. Solo el Administrador crea y edita sedes y almacenamientos. Catálogo, costos y precios son del Administrador y se pueden delegar. Clientes y aliados usan el permiso de ventas; los envíos entre sedes, el de movimientos de caja. Vender inventario apartado, aplicar descuento especial, aceptar devoluciones y anular registros tienen permisos propios.
- El administrador puede inhabilitar usuarios. La eliminación conserva historial (baja lógica); la eliminación física solo se permite si no hay operaciones asociadas. Siempre debe quedar un administrador activo.
- Permisos sensibles iniciales: administrar usuarios/roles, cambiar precios/costos, ajustar inventario, cancelar/corregir operaciones y modificar caja/gastos. Se auditan estas acciones. Los clientes externos no inician sesión en el MVP.

### Sedes, productos, costos e inventario

- Cada operación y saldo de inventario pertenece a una sede; reportes pueden sumar todas o una selección. Una sede puede tener varios almacenamientos configurables con nombre, unidad de medida y capacidad propios; el inventario terminado se asigna a un almacenamiento con la misma unidad que el producto.
- La organización mantiene un catálogo de unidades de medida (nombre y símbolo). Almacenamientos, productos e insumos usan una unidad activa de ese catálogo; no hay conversiones en el MVP. Una unidad sin uso se puede eliminar; una en uso solo se inhabilita.
- El producto define nombre, unidad/peso, precio sugerido y receta. Los precios acordados pueden variar por cliente y operación. Antes de la primera entrega puede corregirse el precio del pedido con auditoría; desde la primera entrega queda congelado para el saldo restante. Los productos adicionales requieren una operación/venta nueva.
- Los empaques (bolsas) son insumos distintos. Compatibilidad, cantidades y sugerencia de empaque son configurables. Los insumos se consumen por FIFO en cada sede; además se informa el costo de reposición (última compra no excepcional; sin compra propia, el último traslado recibido o el costo inicial).
- El usuario registra componentes del costo base por kg (agua, energía, depreciación, gasolina) por sede, con nombre, detalle, valor y fecha desde la que rigen (la del registro; en migración, la indicada). Siguen vigentes hasta que se cambien, sin avisos ni recálculo hacia atrás. No hay conciliación con recibos de servicios. El catálogo de productos es común a la organización; los costos conservan decimales y los cobros se redondean al peso, con las mitades hacia el peso siguiente ($12.333,50 → $12.334).
- Las compras reciben insumos en inventario y registran proveedor, fecha, sede, cantidades, costo y pagos. Una compra puede quedar pendiente de recibir y su pago puede ser pendiente, parcial o total.
- Las bolsas son insumos del catálogo. Una `Purchase` aumenta existencias al recibirse; el pago, si se hace, se registra por separado y reduce la cuenta elegida. La `Recipe` del producto empacado sugiere la bolsa; al producir/empacar se consume la que elija el usuario y su costo FIFO se incluye en el lote. Las compras anteriores a la fecha inicial de migración quedan reflejadas en las existencias y saldos de apertura, y las posteriores se cargan como movimientos.
- La producción crea lotes de producto terminado y consume insumos según la receta. El registro identifica al usuario que capturó la producción; no es obligatorio guardar quién fabricó físicamente el producto. El despacho usa FIFO para hielo. El costo FIFO de los insumos físicos consumidos queda asociado al producto al empacarlo; la tarifa por unidad base se aplica según lo vigente en la fecha de entrega, y cada entrega guarda el costo aplicado. Cada lote conserva además su costo inicial; una venta marcada como descuento especial se costea con él, y se puede vender por debajo con advertencia.
- Cada almacenamiento tiene capacidad propia en una unidad; una entrada que la exceda se advierte antes de confirmar, no se bloquea, y desde esa advertencia quien puede editar almacenamientos actualiza la capacidad (decisión del responsable, 2026-12-19). No se puede disminuir la capacidad por debajo de las existencias asignadas a ese almacenamiento. Su unidad se puede cambiar mientras no tenga producto asignado.
- Al registrar un lote de paquetes terminados se consumen las bolsas de empaque y demás insumos asociados; la venta posterior descuenta el producto terminado.
- El hielo terminado existe solo en bolsas selladas y se cuenta por número de bolsas de cada peso; los kg se calculan. Las presentaciones estándar son 2, 6 y 12 kg (15 kg no se usa por ahora); los pesos personalizados se producen bajo pedido y quedan apartados para él. En venta presencial, producción y venta se registran en un solo paso.
- La presentación solicitada puede sustituirse si el cliente lo acepta; la `Delivery` guarda lo realmente entregado. Tras una entrega parcial, la presentación del saldo puede cambiarse con los mismos kg y precio por kg, con auditoría.
- Reempacar cambia bolsas selladas por otras: se consumen bolsas vacías nuevas y las anteriores quedan como pérdida, sin contar producción de hielo nuevo. El hielo conserva la fecha y el costo del lote original; en bolsas del inventario inicial, la pérdida es el costo FIFO de la bolsa vacía más antigua y las resultantes no llevan tarifa.
- Entre sedes se trasladan insumos, incluidas bolsas vacías, pero no producto terminado. Tampoco se registran movimientos de bolsas entre almacenamientos de una misma sede.
- Las pérdidas y daños se registran para cualquier insumo o producto terminado, con sede, almacenamiento si aplica, cantidad, fecha, etapa, motivo y responsable. El usuario decide qué componentes sumar para valorarla; la selección y el costo aplicado quedan históricos. Reducen inventario y se reportan como costo de pérdida, no como venta ni movimiento de caja. Ejemplos genéricos: bolsa dañada al sellar, producto caído o mercancía deteriorada.
- El inventario inicia en cero salvo que el usuario cargue un saldo inicial. Los movimientos identifican tipo, referencia, sede, cantidad, fecha y responsable; no se corrigen borrando el historial.
- Apartar inventario es opcional por operación mediante checkbox, desmarcado por defecto. Si el stock es parcial, se reserva lo disponible y el faltante de esa línea queda Pendiente de disponibilidad; las existencias nuevas completan la reserva. La marca es por cantidad de la operación, no global para el producto. Con permiso y advertencia se puede vender lo apartado, quitándolo primero al pedido de entrega más lejana y más reciente. No se confirma una entrega ni una venta inmediata si el inventario disponible no cubre toda la cantidad que se intenta despachar.

### Cotización, operación, entrega y pagos

- Una `Quote` pertenece a la sede activa de la sesión. Vence al cumplirse 30 días calendario desde su fecha de creación, según `America/Bogota`, sin considerar la hora; desde el inicio de la fecha de vencimiento no puede convertirse. Una tarea diaria elimina cotizaciones vencidas no convertidas y sus comprobantes a las 6:00 p. m. Si el cliente acepta antes del vencimiento y la entrega es futura/programada, crea una `CommercialOperation` en la misma sede que se muestra como pedido; si es inmediata, crea una operación completada que se muestra como venta. La cotización conserva la referencia de origen y folio propio. Al convertir se aplica el precio sugerido vigente, ajustable. Un pedido programado exige fecha de entrega.
- Pedido y Venta son vistas/etapas de una sola `CommercialOperation`. Tiene ID técnico y folio comercial desde la creación. Las entregas pendientes se muestran como pedido; cuando se completan o se cierra un saldo pendiente por cancelación, la operación se muestra como venta. Una sede por operación. Si el cliente recibe producto de dos sedes, cada sede registra su operación, venta y comprobante por lo que entrega. Si el cliente paga todo a la sede 1, esta registra el recaudo total y solo su propia venta; la distribución clasifica la parte de la sede 2 como `INTERSITE_BALANCE`. Al entregar ese dinero, alguien de la sede 1 registra el envío y cierra su parte. Luego una persona autorizada de la sede 2 confirma la recepción desde su operación y la marca pagada. Ambos pasos quedan vinculados y no crean otro cobro al cliente.
- Toda salida genera una `Delivery` con cantidades, fecha/hora, sede y responsable. Una operación programada puede tener una o varias entregas. Una venta inmediata también crea su entrega automáticamente.
- El usuario puede recibir un anticipo o no. Cada `CustomerReceipt` se registra una sola vez en la sede/cuenta que recibe el dinero. Su `ReceiptDistribution` clasifica el total entre pago de operación, cartera de apertura (`RECEIVABLE_PAYMENT`), saldo a otras sedes (`INTERSITE_BALANCE`), crédito del cliente (`CUSTOMER_CREDIT`) y gratificación confirmada (`OTHER_INCOME`). En pagos compartidos, la parte de la sede 2 crea una obligación interna; no se considera excedente ni crédito del cliente. La sede 1 registra la entrega del dinero como envío y cierra su tarea; la sede 2 confirma después la recepción desde su operación, lo que acredita su cuenta y actualiza el pago, sin un segundo `CustomerReceipt`.
- En una venta a crédito se establece una fecha prevista para pagar el saldo completo. La fecha es una referencia de vencimiento, no impide hacer varios abonos antes o después de ella. Cada abono se registra como recaudo y aplicación independiente; si al llegar la fecha queda saldo, la cuenta por cobrar se marca vencida y sigue aceptando abonos. La venta a crédito, y toda deuda o saldo a favor del cliente, exigen cliente registrado; los pagos se aplican primero a lo entregado. El sobrante de un anticipo se devuelve o queda como saldo a favor.
- Cada entrega descuenta existencias. Desde la primera entrega el precio acordado queda congelado para el saldo; los productos nuevos requieren otra operación. La venta y su costo se reconocen en la fecha de cada entrega, aunque el pedido siga abierto; el recaudo se refleja como caja en su fecha de recepción. El costo de insumos físicos queda ligado al producto empacado y el componente por unidad base usa la tarifa vigente al entregar, salvo descuento especial. Si se cancela parte del saldo tras entregas, la operación se cierra como `COMPLETED_PARTIALLY`: el saldo cancelado no genera venta.
- Cada organización usa tres series que comienzan en `000001` y no reutilizan números: `COT-` para cotizaciones, `OP-` para operaciones y `DOC-` para emisiones de comprobantes. Pedido y venta comparten la serie `OP-`; cada emisión documental enlaza el folio comercial de origen.
- Una devolución se acepta o no con permiso: la bolsa vuelve con su fecha y costo originales o es pérdida; el dinero se devuelve, queda como saldo a favor o se repone el producto, reduciendo primero lo no pagado. Se registra en su periodo: resta el precio salvo en reposición (entrega marcada en la misma venta, sin cobro, que suma su costo) y recupera el costo si la bolsa vuelve; en pérdida se decide si es solo la bolsa o bolsa y hielo. Cualquier registro, incluidos pagos, gastos y compras, se puede anular con reverso, sin dejar caja o inventario en negativo fuera de la migración, empezando por lo posterior; anular la única entrega de una venta inmediata la deja `ANNULLED`. Pagos, gastos y compras se pueden editar con auditoría en cualquier momento; se bloquea una edición que deje caja o inventario en negativo y, con la migración cerrada, no se recalculan ventas ya costeadas ni lotes ya producidos.
- Si la sede 2 recibe menos de lo enviado, confirma lo que llegó; la diferencia sigue en tránsito hasta registrarse como pérdida con motivo o reponerse.
- Un dinero en tránsito dado por perdido lo asume la sede 1, reduce su utilidad y la operación de la sede 2 queda pagada, porque el cliente sí pagó.
- Si el conteo físico difiere, se registra un ajuste con motivo y el inventario cambia cuando el Administrador decide si el faltante es pérdida o solo cambio de cantidades; un sobrante entra al costo vigente.
- El descuento especial respeta FIFO y aplica a las unidades que tengan un costo de producción menor; si alcanzan para toda la compra, aplica a toda la venta, y si no, las demás van a precio y costo normales.

### Caja, gastos e informes

- Cada sede tiene una cuenta lógica de efectivo y otra de transferencias. Pueden representar por separado el mismo banco físico mientras así opere el negocio.
- Los saldos de efectivo y transferencias se consultan por separado; el total de caja es su suma. Los mismos tres valores se pueden consultar consolidados para todas las sedes o para la selección autorizada.
- El sistema bloquea una salida superior al saldo disponible de la cuenta/medio seleccionado y muestra el saldo disponible y el faltante. Para usar dinero guardado en otra cuenta/medio, primero se registra una transferencia válida. Los saldos de caja y cuentas no quedan negativos; la utilidad estimada sí puede ser negativa.
- Cada recaudo, compra pagada, gasto, saldo inicial, transferencia, devolución de dinero o ajuste de caja genera un movimiento de dinero trazable. La distribución del recaudo distingue pago de operación, abono a cartera de apertura, saldo a favor del cliente, gratificación confirmada y saldo a otras sedes. En una operación compartida, la sede 1 recibe el total y crea una obligación por la parte de la sede 2. Al entregar el dinero, registra el envío y cierra su tarea; el monto queda identificado como dinero en tránsito. La persona autorizada de la sede 2 abre su operación y confirma la recepción, lo que registra el ingreso en su cuenta y cierra el saldo. Ambos pasos se vinculan, sin un segundo cobro al cliente; una liquidación ya recibida no es venta, gasto ni utilidad. Una venta a crédito no es entrada de efectivo; sus recaudos sí. El conteo físico quincenal de caja se realiza fuera del sistema y no requiere registro obligatorio.
- Un aporte voluntario del propietario o una gratificación confirmada se registra como `OWNER_CONTRIBUTION` u `OTHER_INCOME`, respectivamente. Ambos aumentan el saldo real de la cuenta que recibe el dinero y se muestran separados de ventas y margen de producto. Un sobrepago de una venta se registra como crédito del cliente, salvo que se confirme que es una gratificación sin devolución esperada.
- Una compra pagada de insumos baja caja y aumenta existencias, pero no baja por sí sola la utilidad. Su costo físico pasa al producto al consumirse; la tarifa por unidad base se aplica y guarda al entregar/vender.
- Las compras de bolsas/insumos se registran en Compras y afectan existencias; el costo se reconoce al incorporarse a productos vendidos. En Gastos, el usuario clasifica cada registro como costo del producto o gasto operativo. El costo del producto guarda nombre, detalle, fecha desde la que rige y aporte manual COP/kg; si hay factura pagada, su desembolso se vincula para afectar caja una sola vez. El gasto operativo reduce caja y utilidad al pagarse. Agua y energía no pueden contarse en ambas categorías.
- El tablero distingue **utilidad de ventas entregadas** y **utilidad cobrada**. La utilidad de ventas entregadas se calcula por fecha de cada entrega: ventas menos devoluciones, costo de productos entregados, costo de pérdidas/daños, dinero perdido en tránsito y gastos operativos pagados no incluidos en esos costos. La utilidad cobrada asigna a cada pago la proporción del margen de la venta entregada que representa; un anticipo anterior a la entrega no genera utilidad cobrada hasta que se entregue el producto. Las pérdidas (incluido el dinero perdido en tránsito) y los gastos operativos pagados reducen ambas utilidades. Una venta cobrada por otra sede cuenta como cobrada al confirmar la recepción. Ejemplo: una venta a crédito de $100.000, con costo de $60.000, entregada en enero y pagada en febrero genera $40.000 de utilidad de ventas entregadas y $0 de utilidad cobrada en enero; en febrero se registran el cobro y $40.000 de utilidad cobrada. Los otros ingresos se muestran aparte y no modifican el margen ni la utilidad del producto.
- Métricas tienen filtros de semana, mes, año, rango y todas/selección de sedes. Incluyen cantidades/kg, productos, clientes, cobros, gastos, otros ingresos, utilidad de ventas entregadas, utilidad cobrada y cuentas por cobrar; se puede navegar desde total al detalle.

### Clientes, aliados y documentos

- Cliente guarda identidad/contacto e historial; no es obligatorio crear su ficha para cotizar.
- Aliado/revendedor guarda contacto, zona, productos y estado para referir clientes.
- Comprobantes PDF/imagen muestran estado, folio, cantidades, importes, pagos/saldo y avance de entrega. Son soportes comerciales, no factura fiscal.
- Todos los días a las 6:00 p. m. de `America/Bogota`, una tarea elimina cotizaciones vencidas no convertidas. Las convertidas se conservan. La tarea puede reintentarse y registra su resultado; EventBridge Scheduler con Lambda es la implementación AWS recomendada.

### Migración inicial e historial

- El usuario elige como fecha inicial la de la venta más antigua que quiera registrar y digita uno por uno los movimientos en el MVP. Las cifras se actualizan al guardar y las ventas descuentan inventario. La importación masiva desde Excel queda para una versión futura.
- La reconstrucción incluye, inmediatamente antes de la fecha inicial, los saldos de efectivo/transferencias por sede, inventario, créditos de clientes, cuentas por cobrar (sin productos; sus abonos no afectan utilidad), cuentas por pagar y obligaciones entre sedes (sede deudora, acreedora y saldo). Después se ingresan tarifas, compras, producciones, ventas/entregas, recaudos, gastos, transferencias, devoluciones y movimientos de inventario. Cada hecho previo va como apertura o como movimiento, nunca en ambos.
- Cada dato conserva la fecha efectiva en que ocurrió y la fecha en que se registró en la aplicación. Los registros migrados alimentan métricas y reconstruyen los saldos; las ventas requieren productos configurados y el sistema calcula su costo con las tarifas y compras de sus fechas. Antes de la primera venta migrada se registran los costos iniciales, y los insumos de apertura llevan costo unitario. Mientras la migración está abierta se registra en cualquier orden, con negativos advertidos y recálculo; para cerrarla todo debe cuadrar (la operación diaria empieza entonces), y después los costos quedan fijos.
- Si el historial previo no es confiable, el usuario puede iniciar la migración en la fecha de puesta en marcha e ingresar los saldos reales actuales. No debe registrar simultáneamente movimientos anteriores que ya estén representados en ese saldo de apertura.
- El saldo de apertura se separa por sede y cuenta/medio (efectivo y transferencia), y puede incluir existencias de inventario. No es una venta, ingreso ni utilidad. No se divide el dinero de caja entre costos y utilidad: esta se calcula por periodo a partir de ventas, costo de productos vendidos y gastos operativos. Una reserva de efectivo para compras futuras es una planificación separada, no una clasificación contable. Los costos y gastos reconocidos pueden superar las ventas y producir utilidad estimada negativa, aunque la caja nunca sea negativa fuera de la migración abierta.
- Las bolsas terminadas existentes al iniciar se cargan como producto, por peso y cantidad, con el costo total por bolsa (hielo y empaque). Al venderlas no se suma la tarifa por kg. Salen primero en FIFO.
- Caja y utilidad no son compartimentos del mismo saldo. Una salida reduce la cuenta de dinero elegida; solo reduce utilidad en el periodo cuando su naturaleza y clasificación contable corresponden a un gasto reconocido. Pagar insumos para inventario o una deuda pendiente reduce caja, pero no utilidad de forma inmediata.
- Todo dinero que el propietario aporta al negocio puede registrarse como `OWNER_CONTRIBUTION`, incluso si ocurre antes de la primera venta. Aumenta caja/cuenta, pero no es ingreso por venta ni utilidad. Si ocurrió antes de la fecha inicial elegida y ya está incluido en el saldo de apertura, no se debe volver a registrar; para conservar la trazabilidad como movimiento, se debe iniciar la reconstrucción en esa fecha o antes.

### Operación y continuidad

- Uso principal desde celular, con conexión; de 10 a 30 usuarios por organización, con posibilidad de crecer.
- Disponibilidad las 24 horas con máximo 4 horas de interrupción al mes; guardar una venta en hasta 3 segundos y ver el tablero anual en hasta 5.
- La impresión térmica queda prevista para la versión 2.0.
- Pérdida máxima de 1 hora ante una falla grave y recuperación el mismo día, con copias y registro de cambios guardados aparte y aviso por correo.
- El historial se conserva indefinidamente. Durante la migración abierta se admiten, con advertencia, saldos negativos; para cerrarla deben cuadrar. Superar la capacidad se advierte siempre y no impide cerrarla.

## Límites y conceptos que no son entidades

- **Pedido** y **Venta** son estados/presentaciones de `CommercialOperation`, no dos entidades persistidas.
- **Anticipo** y **abono** son tipos de pago; no estados de venta.
- `PENDING` significa que no hay entregas y queda saldo abierto; `PARTIALLY_DELIVERED` significa que hubo entregas y el saldo sigue abierto; `COMPLETED` significa que se entregó todo; `COMPLETED_PARTIALLY` significa que se entregó una parte y se canceló formalmente el saldo; `CANCELLED` significa cancelación antes de entregar; `ANNULLED`, una venta inmediata anulada. Los dos estados `COMPLETED*` aparecen como ventas; los dos estados de entrega pendiente aparecen como pedidos.
- **Folio** es una referencia comercial; el ID técnico interno es otra clave, no visible en interfaz.
- **Reserva** puede representarse con cantidades dentro de las líneas de la operación; no requiere entidad separada en el MVP.
- **Compra de insumos** es una entidad distinta de la venta al cliente.

## Diagrama de contexto del dominio

```mermaid
flowchart LR
    USER[Usuario autenticado] --> ACCESS[Organización, roles y permisos]
    ACCESS --> SITE[Sedes]
    SITE --> CATALOG[Productos, recetas, insumos y costos]
    SITE --> SUPPLY[Compras, producción e inventario]
    SITE --> COMM[Cotizaciones, operaciones y entregas]
    COMM --> CASH[Pagos, caja, gastos y cartera]
    COMM --> DOCS[Comprobantes]
    CASH --> REPORTS[Métricas y utilidad]
    SUPPLY --> REPORTS
    COMM --> REPORTS
    CUSTOMER[Clientes y aliados] --> COMM
```

## Prioridad de nuevas existencias

- Las nuevas existencias se asignan primero al pedido con fecha de entrega más cercana y, en empate, al pedido más antiguo.

## Siguiente paso

Las reglas del dominio se convierten en requisitos funcionales y no funcionales verificables. Una vez revisados y aceptados, se congelan los contratos OpenAPI y luego se registran en ADR las decisiones de arquitectura y despliegue.









