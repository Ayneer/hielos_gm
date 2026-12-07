# Finanzas

Prioridad de todos: `MVP`. Convenciones y orden: [README](README.md).

## FR-FIN-001 · Cuentas de efectivo y transferencias

Orden: 38 · Depende de: FR-ORG-002

**Criterio de aceptación:** Cada sede tiene ambas; un movimiento afecta solo la cuenta elegida.

**Backend** · [ ] pendiente
- Cuentas y libro de movimientos.
- Pruebas: Movimiento por cuenta y sede.

**Frontend** · [ ] pendiente
- Selección de cuenta.
- Pruebas: Cuenta obligatoria.

## FR-FIN-009 · Aportes y otros ingresos

Orden: 39 · Depende de: FR-FIN-001, FR-ACC-008

**Criterio de aceptación:** Aumentan la cuenta y se informan aparte de ventas, margen y utilidad.

**Backend** · [ ] pendiente
- Movimientos `OWNER_CONTRIBUTION` y `OTHER_INCOME`.
- Pruebas: No alteran utilidad.

**Frontend** · [ ] pendiente
- Formulario de aporte e ingreso.
- Pruebas: Registro y validaciones.

## FR-FIN-012 · Bloqueo de salidas sin saldo

Orden: 40 · Depende de: FR-FIN-001, FR-FIN-009

**Criterio de aceptación:** Salvo en migración abierta, una salida mayor al saldo se rechaza y muestra disponible y faltante (con $1.000.000, una de $1.100.000 informa $100.000). Se puede transferir antes desde otra cuenta.

**Backend** · [ ] pendiente
- Validación en la misma transacción.
- Pruebas: Saldo exacto, insuficiente y salidas simultáneas.

**Frontend** · [ ] pendiente
- Muestra disponible y faltante sin perder lo digitado.
- Pruebas: Mensaje de rechazo.

## FR-FIN-015 · Transferencias entre medios

Orden: 41 · Depende de: FR-FIN-012

**Criterio de aceptación:** Baja una cuenta y sube la otra, sin ingreso, gasto ni utilidad.

**Backend** · [ ] pendiente
- Movimiento doble atómico.
- Pruebas: Saldo insuficiente.

**Frontend** · [ ] pendiente
- Formulario de transferencia.
- Pruebas: Origen distinto de destino.

## FR-FIN-014 · Totales de caja

Orden: 42 · Depende de: FR-FIN-001

**Criterio de aceptación:** Efectivo, transferencias y total (suma de ambos), por sede o selección autorizada.

**Backend** · [ ] pendiente
- Consulta consolidada.
- Pruebas: Varias sedes sin duplicar.

**Frontend** · [ ] pendiente
- Vista de caja.
- Pruebas: Totales y filtro.

## FR-FIN-003 · Anticipos y abonos

Orden: 60 · Depende de: FR-COM-009, FR-FIN-001

**Criterio de aceptación:** Fecha, monto, cuenta y nota; reducen saldo, suben la cuenta y se aplican primero a lo entregado.

**Backend** · [ ] pendiente
- Recaudos y aplicación.
- Pruebas: Orden de aplicación.

**Frontend** · [ ] pendiente
- Registro de abono.
- Pruebas: Saldo actualizado; flujo de principio a fin con Playwright ([NFR-TST-002](00-no-funcionales.md#nfr-tst-002--pruebas-del-frontend)).

## FR-FIN-004 · Venta a crédito

Orden: 61 · Depende de: FR-FIN-003, FR-CRM-001

**Criterio de aceptación:** Fecha prevista; abonos antes o después; vencida si queda saldo. Exige cliente registrado, igual que toda deuda o saldo a favor.

**Backend** · [ ] pendiente
- Cartera y vencimiento.
- Pruebas: Vencida y venta sin cliente.

**Frontend** · [ ] pendiente
- Condiciones de pago y cartera.
- Pruebas: Cliente obligatorio.

## FR-FIN-005 · Excedentes de pago

Orden: 62 · Depende de: FR-FIN-003, FR-CRM-001, FR-FIN-009

**Criterio de aceptación:** Corregir con auditoría, dejar como crédito (solo para productos, sin retiro) o gratificación confirmada.

**Backend** · [ ] pendiente
- Clasificación del excedente y créditos.
- Pruebas: Cada opción y aplicación del crédito.

**Frontend** · [ ] pendiente
- Elección ante el excedente.
- Pruebas: Confirmación.

## FR-FIN-016 · Sobrante de anticipo

Orden: 67 · Depende de: FR-FIN-003, FR-FIN-012, FR-CRM-001

**Criterio de aceptación:** Por cancelación o baja de precio: devolución o saldo a favor.

**Backend** · [ ] pendiente
- Salida de caja o crédito.
- Pruebas: Ambas opciones.

**Frontend** · [ ] pendiente
- Elección del destino.
- Pruebas: Sin cliente solo devolución.

## FR-FIN-010 · Gastos

Orden: 79 · Depende de: FR-FIN-012, FR-COST-001

**Criterio de aceptación:** Costo del producto o gasto operativo; la caja baja una vez y no se cuenta dos veces. El operativo reduce utilidad.

**Backend** · [ ] pendiente
- Gasto y vínculo con tarifa.
- Pruebas: Ambas clasificaciones.

**Frontend** · [ ] pendiente
- Formulario de gasto.
- Pruebas: Clasificación obligatoria.

## FR-FIN-013 · Efecto en caja y en utilidad

Orden: 80 · Depende de: FR-FIN-010, FR-PUR-002

**Criterio de aceptación:** Pagar insumos baja caja sin reducir utilidad; un gasto operativo reduce ambas.

**Backend** · [ ] pendiente
- Clasificación de cada salida.
- Pruebas: Compra frente a gasto.

**Frontend** · [ ] pendiente
- Muestra el efecto separado.
- Pruebas: Textos del efecto.

## FR-FIN-002 · Clasificación del recaudo

Orden: 82 · Depende de: FR-FIN-003, FR-FIN-005, FR-FIN-009, FR-COM-011

**Criterio de aceptación:** Partes: pago de operación, cartera de apertura, `INTERSITE_BALANCE`, `CUSTOMER_CREDIT` u `OTHER_INCOME`; suman el total. El saldo a otra sede se vincula a la operación acreedora, crea obligación y no es venta, crédito ni gratificación.

**Backend** · [ ] pendiente
- Distribución y obligación entre sedes.
- Pruebas: $100.000 en $60.000 y $40.000.

**Frontend** · [ ] pendiente
- Formulario de clasificación.
- Pruebas: Suma obligatoria.

## FR-FIN-007 · Liquidación entre sedes

Orden: 83 · Depende de: FR-FIN-002, FR-FIN-012

**Criterio de aceptación:** Una sede envía (en tránsito) y la otra confirma lo recibido, en uno o varios abonos, sin otro cobro al cliente; la operación queda parcial hasta cubrir el total ($40.000: $30.000 y luego $10.000). Si llega menos, la diferencia sigue en tránsito; solo el Administrador decide pérdida (la asume la sede 1 y la operación queda pagada) o reposición.

**Backend** · [ ] pendiente
- Envío, confirmación y resolución.
- Pruebas: Abonos, diferencia y permisos.

**Frontend** · [ ] pendiente
- Pantallas de envío y recepción.
- Pruebas: Flujo de ambas sedes.

## FR-FIN-011 · Historial de movimientos

Orden: 84 · Depende de: FR-FIN-007, FR-FIN-010, FR-PUR-002

**Criterio de aceptación:** Fecha, tipo, importe, cuenta, referencia, responsable y estado de liquidaciones, sin contar dos veces.

**Backend** · [ ] pendiente
- Consulta del libro.
- Pruebas: Envíos y recepciones.

**Frontend** · [ ] pendiente
- Tabla de actividad.
- Pruebas: Filtros y estados.

## FR-FIN-017 · Editar pagos, gastos y compras

Orden: 86 · Depende de: FR-FIN-003, FR-FIN-010, FR-PUR-002, FR-INV-003, FR-ACC-008

**Criterio de aceptación:** Con permiso y auditoría; se rechaza si deja caja o inventario negativo; con migración cerrada no recalcula ventas ni lotes ya producidos.

**Backend** · [ ] pendiente
- Edición con recálculo de saldos.
- Pruebas: Rechazos y lotes intactos.

**Frontend** · [ ] pendiente
- Formularios de edición.
- Pruebas: Mensaje de bloqueo.
