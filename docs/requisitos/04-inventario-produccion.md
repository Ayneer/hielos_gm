# Inventario y producción

Prioridad de todos: `MVP`. Convenciones y orden: [README](README.md).

## FR-INV-009 · Inventario en bolsas selladas

Orden: 48 · Depende de: FR-CAT-001, FR-ORG-001

**Criterio de aceptación:** Se cuenta por número de bolsas de cada peso; los kg se calculan (3 de 12 y 2 de 6 = 48 kg).

**Backend** · [ ] pendiente
- Existencias por peso.
- Pruebas: Total calculado.

**Frontend** · [ ] pendiente
- Vista de existencias.
- Pruebas: Cantidades y kg.

## FR-INV-001 · Producción y consumo de empaque

Orden: 49 · Depende de: FR-CAT-003, FR-PUR-003, FR-INV-009, FR-COST-001

**Criterio de aceptación:** Por sede, almacenamiento, producto, cantidad y fecha. Consume la receta y una bolsa por paquete (la elegida), una sola vez, y guarda su costo FIFO y el costo inicial del lote. Registra quién capturó, no quién fabricó.

**Backend** · [ ] pendiente
- Lote, consumo y costos en una transacción.
- Pruebas: Consumo, insumos insuficientes y costo inicial.

**Frontend** · [ ] pendiente
- Formulario de producción.
- Pruebas: Bolsa sugerida y elegida; flujo de principio a fin con Playwright ([NFR-TST-002](00-no-funcionales.md#nfr-tst-002--pruebas-del-frontend)).

## FR-INV-007 · Advertencia por capacidad

Orden: 50 · Depende de: FR-INV-001, FR-ORG-001

**Criterio de aceptación:** Una entrada que exceda la capacidad se advierte antes de confirmar con lo que quedaría (204 kg de capacidad más 21 kg: quedaría en 225 kg de 204 kg) y se guarda solo si el usuario confirma. Desde la advertencia, quien puede editar almacenamientos actualiza la capacidad. Ya no se bloquea, tampoco fuera de la migración (decisión del responsable, 2026-12-19).

**Backend** · [ ] pendiente
- Advertencia de capacidad y confirmación.
- Pruebas: Límite exacto, exceso sin confirmar, exceso confirmado y entradas simultáneas.

**Frontend** · [ ] pendiente
- Advertencia con lo que quedaría y opción de actualizar la capacidad.
- Pruebas: Advertencia, confirmación y actualización de la capacidad; opción oculta sin permiso.

## FR-INV-004 · Consulta de existencias

Orden: 51 · Depende de: FR-INV-001

**Criterio de aceptación:** Por sede o consolidadas de las sedes autorizadas, con desglose.

**Backend** · [ ] pendiente
- Consulta con filtro.
- Pruebas: Sedes no autorizadas.

**Frontend** · [ ] pendiente
- Vista consolidada.
- Pruebas: Filtro y desglose.

## FR-INV-006 · Traslado de insumos

Orden: 52 · Depende de: FR-PUR-003

**Criterio de aceptación:** Entre sedes, incluidas bolsas vacías, con cantidad, costo, fecha y responsable. No se traslada producto terminado ni entre almacenamientos.

**Backend** · [ ] pendiente
- Salida y entrada conservando capas de costo.
- Pruebas: Cantidades y costos en destino.

**Frontend** · [ ] pendiente
- Formulario de traslado.
- Pruebas: Solo insumos seleccionables.

## FR-INV-003 · Salida FIFO de producto terminado

Orden: 53 · Depende de: FR-INV-001

**Criterio de aceptación:** Sale primero el lote más antiguo y la entrega conserva su costo.

**Backend** · [ ] pendiente
- Asignación por lotes entre almacenamientos.
- Pruebas: Varios lotes y concurrencia.

**Frontend:** No aplica

## FR-INV-005 · Pérdidas y daños

Orden: 54 · Depende de: FR-INV-003, FR-PUR-003

**Criterio de aceptación:** Sede, artículo, cantidad, etapa, fecha, motivo y responsable; el usuario elige los componentes que la valoran. Producto terminado sale del lote más antiguo. Sin venta ni movimiento de dinero. Requiere permiso de inventario.

**Backend** · [ ] pendiente
- Pérdida y valoración histórica.
- Pruebas: Insumo, producto y permiso.

**Frontend** · [ ] pendiente
- Formulario con selección de componentes.
- Pruebas: Cálculo mostrado.

## FR-INV-011 · Ajustes por conteo

Orden: 55 · Depende de: FR-INV-003, FR-PUR-003, FR-ACC-007

**Criterio de aceptación:** Se registra con motivo; el inventario cambia cuando el Administrador decide pérdida o solo cantidades. Sobrante de insumo: a reposición. Bolsas llenas: faltante del lote más antiguo; sobrante crea un lote con costos de la última producción o carga inicial de ese peso.

**Backend** · [ ] pendiente
- Estados pendiente y decidido.
- Pruebas: Faltante, sobrante y decisión no autorizada.

**Frontend** · [ ] pendiente
- Registro y aprobación del conteo.
- Pruebas: Pendientes y decisión.

## FR-INV-008 · Reempacar

Orden: 56 · Depende de: FR-INV-003, FR-INV-005, FR-INV-007

**Criterio de aceptación:** Salen las bolsas originales, entran las nuevas y se consumen bolsas vacías; las anteriores son pérdida y el hielo conserva fecha y costo. En bolsas iniciales la pérdida es el costo FIFO de la vacía más antigua y las resultantes no llevan tarifa.

**Backend** · [ ] pendiente
- Reempaque atómico y lote derivado.
- Pruebas: Lote normal e inicial.

**Frontend** · [ ] pendiente
- Formulario de reempaque.
- Pruebas: Kg de origen y destino.

## FR-INV-010 · Peso personalizado bajo pedido

Orden: 67 · Depende de: FR-INV-001, FR-COM-006, FR-COM-008

**Criterio de aceptación:** Las bolsas quedan apartadas para el pedido; en venta presencial producción y venta son un solo paso.

**Backend** · [ ] pendiente
- Producción ligada al pedido.
- Pruebas: Paso único atómico.

**Frontend** · [ ] pendiente
- Flujo combinado.
- Pruebas: Flujo de principio a fin.
