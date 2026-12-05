# Catálogo y clientes

Prioridad de todos: `MVP`. Convenciones y orden: [README](README.md).

## FR-CAT-001 · Productos y presentaciones

Orden: 31 · Depende de: FR-ACC-007, FR-ACC-008

**Criterio de aceptación:** Productos, unidad base, presentaciones (2, 6 y 12 kg; 15 kg sin uso), precio sugerido y estado. Un producto inactivo no entra en operaciones nuevas y sigue en el historial.

**Backend** · [ ] pendiente
- Catálogo común a la organización.
- Pruebas: Producto inactivo.

**Frontend** · [ ] pendiente
- Pantallas de productos.
- Pruebas: Alta, edición e inactivación.

## FR-CAT-002 · Insumos, empaques y compatibilidad

Orden: 32 · Depende de: FR-CAT-001

**Criterio de aceptación:** Insumos, bolsas, unidades y rangos de compatibilidad (1–3, 4–6 y 7–15 kg). La bolsa se sugiere; se puede elegir otra, con advertencia si excede el rango.

**Backend** · [ ] pendiente
- Insumos y reglas de compatibilidad.
- Pruebas: Límites de cada rango.

**Frontend** · [ ] pendiente
- Gestión de insumos y sugerencia.
- Pruebas: Sugerencia y advertencia.

## FR-CAT-003 · Recetas

Orden: 33 · Depende de: FR-CAT-001, FR-CAT-002

**Criterio de aceptación:** Insumos y cantidades por producto, con versión.

**Backend** · [ ] pendiente
- Recetas versionadas.
- Pruebas: Versión aplicada.

**Frontend** · [ ] pendiente
- Editor de receta.
- Pruebas: Cantidades inválidas.

## FR-CRM-001 · Clientes

Orden: 36 · Depende de: FR-ACC-007

**Criterio de aceptación:** Registro y consulta de operaciones, pagos, crédito y cartera; el cliente no accede a la plataforma. Lo registra quien tiene permiso de ventas.

**Backend** · [ ] pendiente
- Clientes e historial.
- Pruebas: Permisos y saldos.

**Frontend** · [ ] pendiente
- Ficha del cliente.
- Pruebas: Alta e historial.

## FR-CRM-002 · Aliados y revendedores

Orden: 37 · Depende de: FR-ACC-007, FR-CAT-001

**Criterio de aceptación:** Contacto, zona, productos y estado; búsqueda de activos por zona.

**Backend** · [ ] pendiente
- Directorio y búsqueda.
- Pruebas: Filtro por zona y estado.

**Frontend** · [ ] pendiente
- Pantalla de aliados.
- Pruebas: Búsqueda sin resultados.
