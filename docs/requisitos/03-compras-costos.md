# Compras y costos

Prioridad de todos: `MVP`. Convenciones y orden: [README](README.md).

## FR-COST-001 · Tarifas por sede

Orden: 34 · Depende de: FR-ORG-003, FR-ACC-008, NFR-DATA-001

**Criterio de aceptación:** El Administrador o su delegado registra componentes en COP por unidad base (uno agregado o varios). Cada componente tiene identidad y versiones con fecha y hora: rige desde su registro (en migración, desde la fecha indicada), la nueva reemplaza a la anterior y $0 lo retira. Sin avisos ni recálculo de entregas ya costeadas.

**Backend** · [ ] pendiente
- Componentes versionados y tarifa vigente.
- Pruebas: Reemplazo, retiro y cambio en el mismo día.

**Frontend** · [ ] pendiente
- Formulario e historial de tarifas.
- Pruebas: Suma de componentes.

## FR-COST-006 · Decimales y redondeo

Orden: 35 · Depende de: NFR-DATA-001

**Criterio de aceptación:** Los costos conservan decimales; lo cobrado se redondea al peso ($12.333,33 → $12.333) y las mitades suben al peso siguiente ($12.333,50 → $12.334). El tipo `Money` de [NFR-DATA-001](00-no-funcionales.md#nfr-data-001--importes-en-cop-con-decimales) ofrece este redondeo (`roundToPeso()`); este requisito decide cuándo se aplica.

**Backend** · [ ] pendiente
- Redondeo único al cobrar.
- Pruebas: Casos de redondeo.

**Frontend** · [ ] pendiente
- Muestra el valor a cobrar.
- Pruebas: Total mostrado.

## FR-PUR-001 · Compras y recepción

Orden: 43 · Depende de: FR-CAT-002, FR-ORG-002

**Criterio de aceptación:** Sede, fecha, proveedor opcional, insumo, cantidad y costo unitario. La recepción es completa y única y aumenta inventario; el pago es independiente.

**Backend** · [ ] pendiente
- Compra y recepción.
- Pruebas: Pendiente, recibida y doble recepción.

**Frontend** · [ ] pendiente
- Formulario y recepción.
- Pruebas: Estados visibles.

## FR-PUR-002 · Pagos de compras

Orden: 44 · Depende de: FR-PUR-001, FR-FIN-012

**Criterio de aceptación:** Pagos parciales o totales desde la cuenta elegida; no son gasto de producto.

**Backend** · [ ] pendiente
- Pagos y saldo por pagar.
- Pruebas: Pago parcial y sin saldo.

**Frontend** · [ ] pendiente
- Registro del pago.
- Pruebas: Saldo pendiente.

## FR-PUR-003 · FIFO de insumos y costo de reposición

Orden: 45 · Depende de: FR-PUR-001

**Criterio de aceptación:** Insumos consumidos por FIFO en cada sede (50 a $60 y luego 50 a $80: las primeras 50 cuestan $60). Reposición: última compra recibida no excepcional ($80); una excepcional a $150 no la cambia y se consume a $150. Sin compra propia: último traslado recibido o costo inicial.

**Backend** · [ ] pendiente
- Capas de costo y cálculo de reposición.
- Pruebas: Cada caso del criterio y consumo concurrente.

**Frontend** · [ ] pendiente
- Marca «excepcional» en la compra.
- Pruebas: Marca y reposición mostrada.

## FR-COST-003 · Costo de cada entrega

Orden: 55 · Depende de: FR-COST-001, FR-PUR-003, FR-INV-003

**Criterio de aceptación:** Tarifa vigente al entregar más el costo FIFO de insumos consumidos al empacar, sin duplicar; queda histórico. Bolsas iniciales: su costo total sin tarifa. Descuento especial: costo inicial.

**Backend** · [ ] pendiente
- Cálculo y fotografía del costo aplicado.
- Pruebas: Cada tipo de lote y cambio de tarifa.

**Frontend:** No aplica

## FR-COST-004 · Costos y márgenes al vender

Orden: 56 · Depende de: FR-COST-003, FR-PUR-003, FR-CAT-001

**Criterio de aceptación:** Antes de confirmar se ven costo real, de reposición y de fabricación, y margen real y de reposición (bolsa de 12 kg: $3.060, $3.080 y $2.460). Margen negativo advierte sin bloquear. Sin existencias: solo reposición, marcada como estimada. El precio es ajustable.

**Backend** · [ ] pendiente
- Simulación de costos sin guardar.
- Pruebas: Ejemplo del criterio y sin existencias.

**Frontend** · [ ] pendiente
- Panel de costos que se recalcula con el precio.
- Pruebas: Advertencias y estimado.

## FR-COST-005 · Descuento especial

Orden: 67 · Depende de: FR-COM-009, FR-COST-004

**Criterio de aceptación:** Con permiso, se costea con el costo inicial de cada lote, respetando FIFO (inicial $2.500 y venta a $2.500: utilidad $0; por debajo advierte). Aplica solo a las unidades con menor costo de producción: si son 10 de 15, a esas 10.

**Backend** · [ ] pendiente
- Costeo por unidad.
- Pruebas: Casos del criterio y permiso.

**Frontend** · [ ] pendiente
- Marca y detalle de unidades.
- Pruebas: Advertencia.

## FR-PUR-004 · Saldos por pagar a proveedores

Orden: 101 · Depende de: FR-MIG-002

**Criterio de aceptación:** Proveedor, referencia, saldo y vencimiento opcional, sin exigir la compra anterior ni duplicar pagos.

**Backend** · [ ] pendiente
- Saldo de apertura por pagar.
- Pruebas: Pago posterior.

**Frontend** · [ ] pendiente
- Formulario.
- Pruebas: Validaciones.
