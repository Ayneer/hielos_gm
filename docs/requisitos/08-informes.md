# Informes

Prioridad de todos: `MVP`. Convenciones y orden: [README](README.md).

## FR-REP-001 · Filtros por periodo

Orden: 88 · Depende de: FR-COM-009, FR-FIN-011

**Criterio de aceptación:** Semana, mes, año y rango, por fecha efectiva.

**Backend** · [ ] pendiente
- Consultas por periodo.
- Pruebas: Límites del periodo.

**Frontend** · [ ] pendiente
- Selector de periodo.
- Pruebas: Cada filtro.

## FR-REP-002 · Consolidado por sedes

Orden: 89 · Depende de: FR-REP-001, FR-ACC-007

**Criterio de aceptación:** Todas o una selección autorizada, conservando la atribución.

**Backend** · [ ] pendiente
- Agregación por sede.
- Pruebas: Sede no autorizada.

**Frontend** · [ ] pendiente
- Selector de sedes.
- Pruebas: Selección múltiple.

## FR-REP-004 · Utilidad entregada y cobrada

Orden: 90 · Depende de: FR-REP-001, FR-COST-003, FR-COST-005, FR-FIN-004, FR-FIN-007, FR-FIN-010, FR-INV-005, FR-COM-013

**Criterio de aceptación:** Entregada por fecha de entrega; cobrada en proporción a los pagos de lo entregado. Pérdidas, dinero perdido en tránsito y gastos operativos reducen ambas. $100.000 con costo $60.000, entregada en enero y pagada en febrero: $40.000 entregada en enero y $40.000 cobrada en febrero. Entre sedes cuenta al confirmar. Devoluciones y reposiciones ajustan la cobrada en su periodo.

**Backend** · [ ] pendiente
- Cálculo de ambas utilidades.
- Pruebas: Ejemplo, anticipos, devoluciones y entre sedes.

**Frontend** · [ ] pendiente
- Presenta ambas por separado.
- Pruebas: Etiquetas y negativos.

## FR-REP-003 · Tablero con detalle

Orden: 91 · Depende de: FR-REP-002, FR-REP-004, FR-CRM-001

**Criterio de aceptación:** Unidades, kg, bolsas, productos, clientes, ventas, cobros, costos, gastos, otros ingresos, utilidades, devoluciones y cartera, navegable hasta el registro.

**Backend** · [ ] pendiente
- Indicadores y detalle.
- Pruebas: Totales contra detalle.

**Frontend** · [ ] pendiente
- Tablero.
- Pruebas: Navegación al detalle.
