# Migración inicial

Prioridad de todos: `MVP`. Convenciones y orden: [README](README.md).

## FR-MIG-001 · Carga manual del historial

Orden: 102 · Depende de: FR-COM-014, FR-REP-003, NFR-OPS-002

**Criterio de aceptación:** El Administrador o quien tenga permiso elige como fecha inicial la de la venta más antigua; las cifras se actualizan al guardar, con fecha efectiva y de captura.

**Backend** · [ ] pendiente
- Registro migrado en todos los flujos.
- Pruebas: Fechas y actualización.

**Frontend** · [ ] pendiente
- Modo de migración visible.
- Pruebas: Fecha efectiva.

## FR-MIG-002 · Saldos de apertura

Orden: 103 · Depende de: FR-MIG-001

**Criterio de aceptación:** Cuentas, inventario, cartera, créditos, por pagar y entre sedes, justo antes de la fecha inicial, sin repetirlos como movimientos. Bolsas llenas con costo total; insumos con costo unitario. La cartera previa no pide productos ni afecta ventas o utilidad.

**Backend** · [ ] pendiente
- Aperturas y lotes o capas iniciales.
- Pruebas: Cada tipo de saldo.

**Frontend** · [ ] pendiente
- Formularios de apertura.
- Pruebas: Costos obligatorios.

## FR-MIG-005 · Registro en cualquier orden

Orden: 105 · Depende de: FR-MIG-001, FR-INV-007, FR-FIN-012

**Criterio de aceptación:** Con la migración abierta, caja e inventario negativos se permiten con advertencia. El exceso de capacidad se advierte siempre ([FR-INV-007](04-inventario-produccion.md#fr-inv-007--advertencia-por-capacidad)).

**Backend** · [ ] pendiente
- Excepciones solo en estado `OPEN`.
- Pruebas: Abierta y cerrada.

**Frontend** · [ ] pendiente
- Advertencias.
- Pruebas: Advertencia sin bloqueo.

## FR-MIG-003 · Costos de ventas históricas

Orden: 106 · Depende de: FR-MIG-002, FR-MIG-005, FR-COST-003

**Criterio de aceptación:** Antes de la primera venta migrada se exigen costos iniciales; se usan tarifas y compras de cada fecha, con recálculo mientras esté abierta. Sin producción, la venta queda sin costo.

**Backend** · [ ] pendiente
- Recálculo por fecha efectiva.
- Pruebas: Registro anterior que cambia costos.

**Frontend** · [ ] pendiente
- Marca ventas sin costo.
- Pruebas: Lista de pendientes.

## FR-MIG-006 · Cerrar la migración

Orden: 107 · Depende de: FR-MIG-003, FR-PUR-004, NFR-OPS-003, NFR-OPS-005, NFR-PERF-001

**Criterio de aceptación:** Se rechaza con negativos o ventas sin costo, mostrándolos; un almacenamiento sobre su capacidad no lo impide. Al cerrar, los costos quedan fijos y empieza la operación diaria.

**Backend** · [ ] pendiente
- Validación y cierre.
- Pruebas: Cada causa de rechazo y cierre.

**Frontend** · [ ] pendiente
- Revisión previa y confirmación.
- Pruebas: Flujo de principio a fin con Playwright ([NFR-TST-002](00-no-funcionales.md#nfr-tst-002--pruebas-del-frontend)).
