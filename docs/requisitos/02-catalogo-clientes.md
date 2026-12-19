# Catálogo y clientes

Prioridad de todos: `MVP`. Convenciones y orden: [README](README.md).

## FR-CAT-004 · Unidades de medida

Orden: 22 · Depende de: FR-ORG-002

**Criterio de aceptación:** El Administrador crea, edita e inhabilita las unidades de medida de la organización, cada una con nombre (por ejemplo, "Kilogramo") y símbolo (por ejemplo, "kg"), únicos en la organización sin distinguir mayúsculas. Almacenamientos, productos e insumos usan una unidad activa del catálogo; una unidad inhabilitada no se ofrece para registros nuevos y los existentes la conservan. Una unidad que ningún registro usa se elimina; una en uso no se elimina. La unidad de un almacenamiento se cambia por otra activa mientras no tenga producto asignado. Dos unidades son compatibles solo si son la misma; no hay conversiones en el MVP (decisiones del responsable, 2026-12-19).

**Backend** · [x] hecho
- Catálogo de unidades por organización, editado con versión y auditado. El código no crea unidades: cada organización configura las suyas. Los almacenamientos pasan del código `KG` a una unidad del catálogo, y la migración convierte los existentes a una unidad "Kilogramo (kg)" de su organización. Eliminar una unidad en uso responde 409 `MEASUREMENT_UNIT_IN_USE`; hoy solo la usan los almacenamientos, y productos e insumos se sumarán con [FR-CAT-001](#fr-cat-001--productos-y-presentaciones) y [FR-CAT-002](#fr-cat-002--insumos-empaques-y-compatibilidad).
- Pruebas: Nombre y símbolo repetidos, unidad inhabilitada al crear o editar un almacenamiento, eliminar una unidad en uso y sin uso, y permiso.
- Nota: rutas `GET/POST /measurement-units` y `GET/PUT/DELETE /measurement-units/{measurementUnitId}`, solo del Administrador; `catalog` pregunta si una unidad está en uso con el puerto `MeasurementUnitUsageService`, que implementa la aplicación ([ADR-004, sección 3](../adr/ADR-004-estructura-scaffold-backend.md#3-capas)). Ver el [plan](../planes/FR-CAT-004-backend.md).

**Frontend** · [ ] pendiente
- Pantalla de unidades de medida y selector de unidad en almacenamientos.
- Pruebas: Alta, edición, inhabilitación y mensajes de validación.

## FR-CAT-001 · Productos y presentaciones

Orden: 34 · Depende de: FR-ACC-007, FR-ACC-008, FR-CAT-004

**Criterio de aceptación:** Productos, unidad base del catálogo de unidades ([FR-CAT-004](#fr-cat-004--unidades-de-medida)) y si sus cantidades son enteras, presentaciones (2, 6 y 12 kg; 15 kg sin uso), precio sugerido y estado. Un producto inactivo no entra en operaciones nuevas y sigue en el historial.

**Backend** · [ ] pendiente
- Catálogo común a la organización.
- Pruebas: Producto inactivo.

**Frontend** · [ ] pendiente
- Pantallas de productos.
- Pruebas: Alta, edición e inactivación.

## FR-CAT-002 · Insumos, empaques y compatibilidad

Orden: 35 · Depende de: FR-CAT-001

**Criterio de aceptación:** Insumos y bolsas, con la unidad del catálogo de cada insumo y de su capacidad, y rangos de compatibilidad (1–3, 4–6 y 7–15 kg). La bolsa se sugiere; se puede elegir otra, con advertencia si excede el rango.

**Backend** · [ ] pendiente
- Insumos y reglas de compatibilidad.
- Pruebas: Límites de cada rango.

**Frontend** · [ ] pendiente
- Gestión de insumos y sugerencia.
- Pruebas: Sugerencia y advertencia.

## FR-CAT-003 · Recetas

Orden: 36 · Depende de: FR-CAT-001, FR-CAT-002

**Criterio de aceptación:** Insumos y cantidades por producto, con versión.

**Backend** · [ ] pendiente
- Recetas versionadas.
- Pruebas: Versión aplicada.

**Frontend** · [ ] pendiente
- Editor de receta.
- Pruebas: Cantidades inválidas.

## FR-CRM-001 · Clientes

Orden: 39 · Depende de: FR-ACC-007

**Criterio de aceptación:** Registro y consulta de operaciones, pagos, crédito y cartera; el cliente no accede a la plataforma. Lo registra quien tiene permiso de ventas.

**Backend** · [ ] pendiente
- Clientes e historial.
- Pruebas: Permisos y saldos.

**Frontend** · [ ] pendiente
- Ficha del cliente.
- Pruebas: Alta e historial.

## FR-CRM-002 · Aliados y revendedores

Orden: 40 · Depende de: FR-ACC-007, FR-CAT-001

**Criterio de aceptación:** Contacto, zona, productos y estado; búsqueda de activos por zona.

**Backend** · [ ] pendiente
- Directorio y búsqueda.
- Pruebas: Filtro por zona y estado.

**Frontend** · [ ] pendiente
- Pantalla de aliados.
- Pruebas: Búsqueda sin resultados.
