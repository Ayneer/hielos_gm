# Comercial y comprobantes

Prioridad de todos: `MVP`. Convenciones y orden: [README](README.md).

## FR-COM-007 · Folios

Orden: 59 · Depende de: FR-ORG-002, NFR-DATA-003

**Criterio de aceptación:** Series `COT-`, `OP-` y `DOC-` por organización, desde `000001`, sin reutilizar; pedido y venta comparten `OP-`.

**Backend** · [ ] pendiente
- Numeración sin repeticiones.
- Pruebas: Creación concurrente.

**Frontend** · [ ] pendiente
- Muestra el folio.
- Pruebas: Folio visible.

## FR-COM-006 · Pedidos y ventas inmediatas

Orden: 60 · Depende de: FR-COM-007, FR-COST-004, FR-INV-003, FR-CRM-001

**Criterio de aceptación:** Sin cotización previa. Pedido programado exige fecha (hora opcional). La venta inmediata exige existencias completas y crea su entrega.

**Backend** · [ ] pendiente
- Operación con tipo de venta.
- Pruebas: Pedido, venta y falta de stock.

**Frontend** · [ ] pendiente
- Formularios de pedido y venta.
- Pruebas: Flujo de principio a fin con Playwright ([NFR-TST-002](00-no-funcionales.md#nfr-tst-002--pruebas-del-frontend)).

## FR-COM-009 · Entregas totales y parciales

Orden: 61 · Depende de: FR-COM-006, FR-COST-003

**Criterio de aceptación:** Mismo folio; FIFO entre almacenamientos compatibles; actualiza entregado y pendiente; si no alcanza no cambia nada. Se registra lo realmente entregado si el cliente acepta sustituir.

**Backend** · [ ] pendiente
- Entregas atómicas.
- Pruebas: Parcial, sustitución y stock insuficiente.

**Frontend** · [ ] pendiente
- Registro de entrega.
- Pruebas: Pendientes y sustitución.

## FR-COM-008 · Reserva de inventario

Orden: 65 · Depende de: FR-COM-006, FR-INV-004

**Criterio de aceptación:** Casilla desmarcada por defecto; reserva lo disponible, muestra faltante y las entradas la completan por fecha de entrega y antigüedad.

**Backend** · [ ] pendiente
- Reservas y prioridad.
- Pruebas: Parcial y reposición.

**Frontend** · [ ] pendiente
- Casilla y faltantes.
- Pruebas: Aviso de faltante.

## FR-COM-012 · Vender inventario apartado

Orden: 66 · Depende de: FR-COM-008, FR-COM-009

**Criterio de aceptación:** Con permiso y advertencia: se toma del pedido de entrega más lejana y, en empate, del más reciente, que vuelve a quedar pendiente.

**Backend** · [ ] pendiente
- Reasignación de reservas.
- Pruebas: Orden de prioridad y permiso.

**Frontend** · [ ] pendiente
- Advertencia con el pedido afectado.
- Pruebas: Confirmación.

## FR-COM-015 · Venta inmediata con producción en el momento

Orden: 68 · Depende de: FR-INV-001, FR-INV-007, FR-COM-006

**Criterio de aceptación:** En una venta inmediata de una presentación estándar sin existencias suficientes, el sistema muestra el faltante y ofrece producirlo en ese momento. Producción del faltante (receta, bolsa elegida, lote y costos como en FR-INV-001), venta y entrega se registran en un solo paso: la entrega sale del lote recién producido y conserva su costo. Si faltan insumos, no se guarda nada e informa lo que falta; si se supera la capacidad, se advierte como en [FR-INV-007](04-inventario-produccion.md#fr-inv-007--advertencia-por-capacidad) (decisión del responsable, 2026-12-19). No se vende sin existencias ni queda inventario en negativo fuera de migración.

**Backend** · [ ] pendiente
- Producción, venta y entrega en una transacción.
- Pruebas: Sin existencias, existencias parciales, insumos insuficientes, advertencia de capacidad y paso único atómico.

**Frontend** · [ ] pendiente
- Opción de producir el faltante dentro del formulario de venta.
- Pruebas: Faltante mostrado, bolsa sugerida y elegida; flujo de principio a fin con Playwright ([NFR-TST-002](00-no-funcionales.md#nfr-tst-002--pruebas-del-frontend)).

## FR-COM-010 · Editar pedido y cancelar saldo

Orden: 71 · Depende de: FR-COM-009, FR-FIN-016

**Criterio de aceptación:** Editable antes de la primera entrega; después el precio queda fijo, sin productos nuevos, y la presentación del saldo cambia con los mismos kg y precio por kg. Cancelar con motivo libera reserva: 6 de 10 entregadas a $12.000 = $72.000 y `COMPLETED_PARTIALLY`; sin entregas, `CANCELLED`.

**Backend** · [ ] pendiente
- Reglas de edición, líneas sustitutas y estados.
- Pruebas: Cada estado y edición bloqueada.

**Frontend** · [ ] pendiente
- Edición y cancelación con motivo.
- Pruebas: Campos bloqueados.

## FR-COM-001 · Registrar cotización

Orden: 73 · Depende de: FR-COM-007, FR-COST-004, FR-CAT-001

**Criterio de aceptación:** Canal, sede activa, contacto sin exigir ficha, productos y cantidades; calcula total, costo y margen estimado.

**Backend** · [ ] pendiente
- Cotización.
- Pruebas: Sin cliente registrado.

**Frontend** · [ ] pendiente
- Formulario de cotización.
- Pruebas: Cálculo mostrado.

## FR-COM-002 · Disponibilidad al cotizar

Orden: 74 · Depende de: FR-COM-001, FR-INV-004

**Criterio de aceptación:** Advierte si no se puede despachar hoy y puede sugerir fecha no garantizada; no reserva.

**Backend** · [ ] pendiente
- Disponibilidad estimada.
- Pruebas: Con faltante.

**Frontend** · [ ] pendiente
- Aviso y sugerencia.
- Pruebas: Texto de no garantía.

## FR-COM-003 · Vencimiento

Orden: 75 · Depende de: FR-COM-001, NFR-DATA-005

**Criterio de aceptación:** Vence a los 30 días calendario; desde ese día no se convierte.

**Backend** · [ ] pendiente
- Fecha de vencimiento.
- Pruebas: Día 29 y día 30.

**Frontend** · [ ] pendiente
- Muestra el vencimiento.
- Pruebas: Conversión deshabilitada.

## FR-COM-005 · Convertir cotización

Orden: 76 · Depende de: FR-COM-003, FR-COM-006

**Criterio de aceptación:** A pedido o venta, sin reingresar datos, con el precio sugerido vigente (mostrando el cotizado) y ajustable; nunca dos veces.

**Backend** · [ ] pendiente
- Conversión idempotente.
- Pruebas: Vencida y ya convertida.

**Frontend** · [ ] pendiente
- Pantalla de conversión.
- Pruebas: Ambos precios.

## FR-DOC-001 · Emitir comprobantes

Orden: 77 · Depende de: FR-COM-001, FR-COM-006, FR-ORG-004, FR-FIN-003

**Criterio de aceptación:** PDF o imagen descargable y compartible en dispositivos comunes, con folio `DOC-` y folio comercial, estado, detalle, importes, pagos y saldo; no altera la operación.

**Backend** · [ ] pendiente
- Generación y registro de la emisión.
- Pruebas: Contenido y folios.

**Frontend** · [ ] pendiente
- Descargar y compartir.
- Pruebas: Compartir en celular.

## FR-DOC-002 · Regenerar comprobante de pedido

Orden: 78 · Depende de: FR-DOC-001, FR-COM-009

**Criterio de aceptación:** Conserva el folio de operación, nuevo `DOC-`, con solicitado, entregado y pendiente.

**Backend** · [ ] pendiente
- Nueva emisión acumulada.
- Pruebas: Tras entrega parcial.

**Frontend** · [ ] pendiente
- Acción de regenerar.
- Pruebas: Avance mostrado.

## FR-DOC-003 · Soporte no fiscal

Orden: 79 · Depende de: FR-DOC-001

**Criterio de aceptación:** El comprobante se identifica como comercial; no se presenta como factura electrónica ni afirma cumplimiento fiscal.

**Backend** · [ ] pendiente
- Leyenda en todo comprobante.
- Pruebas: Presencia de la leyenda.

**Frontend** · [ ] pendiente
- Textos sin la palabra factura como denominación.
- Pruebas: Vista previa.

## FR-COM-004 · Limpieza diaria de cotizaciones

Orden: 81 · Depende de: FR-COM-003, FR-COM-005, FR-DOC-001

**Criterio de aceptación:** A las 18:00 elimina las vencidas no convertidas y sus comprobantes; conserva las convertidas, registra el resultado y la cantidad sin datos de clientes, y puede repetirse sin errores ni efectos adicionales.

**Backend** · [ ] pendiente
- Tarea programada idempotente.
- Pruebas: Dos ejecuciones seguidas.

**Frontend:** No aplica

## FR-COM-011 · Atención por dos sedes

Orden: 84 · Depende de: FR-COM-009, FR-ORG-002

**Criterio de aceptación:** Cada sede registra su operación, entrega, venta y comprobante; sin operación padre.

**Backend** · [ ] pendiente
- Operaciones independientes.
- Pruebas: Sin duplicar ventas.

**Frontend** · [ ] pendiente
- Registro por sede.
- Pruebas: Dos sedes.

## FR-COM-013 · Devoluciones

Orden: 88 · Depende de: FR-COM-009, FR-FIN-003, FR-FIN-012, FR-INV-008, FR-CRM-001

**Criterio de aceptación:** Con permiso, ligada al lote de origen: vuelve con su fecha y costo o es pérdida (solo bolsa, reempacando el hielo, o bolsa y hielo). Dinero, saldo a favor o reducción de deuda restan el precio y, si vuelve, recuperan el costo. La reposición es una entrega marcada, sin cobro: no resta ventas y suma su costo. Se registra en su periodo.

**Backend** · [ ] pendiente
- Devolución, reposición y efectos.
- Pruebas: Cada destino de producto y dinero.

**Frontend** · [ ] pendiente
- Formulario de devolución.
- Pruebas: Opciones y confirmación.

## FR-COM-014 · Anulaciones con reverso

Orden: 90 · Depende de: FR-COM-013, FR-FIN-017, FR-FIN-007, FR-INV-006, FR-INV-008, FR-INV-011

**Criterio de aceptación:** Con permiso, cualquier registro (pagos, gastos, compras, entregas, producciones, pérdidas, ajustes, reempaques, devoluciones, transferencias, aportes, otros ingresos y envíos). Primero lo posterior; sin dejar negativos fuera de migración. La única entrega de una venta inmediata la deja `ANNULLED`; una de pedido vuelve a pendiente.

**Backend** · [ ] pendiente
- Movimientos inversos enlazados.
- Pruebas: Cada tipo, dependencias y estados.

**Frontend** · [ ] pendiente
- Acción de anular con motivo.
- Pruebas: Rechazo con la causa.
