# Requisitos del MVP — Hielos G&M

**Versión:** 1.0  
**Estado:** borrador pendiente de revisión del negocio.

Las reglas de negocio están en [SPEC](../SPEC.md); lo que queda fuera del MVP, en sus temas pospuestos y en el alcance. Aquí solo van requisitos verificables.

## Convenciones

- Todos los requisitos listados son `MVP`. La importación desde Excel (`FR-MIG-004`) es `FUTURO`.
- Cada requisito tiene criterio de aceptación, parte de **Backend** y parte de **Frontend**, cada una con sus pruebas y su estado (`[ ] pendiente`, `[x] hecho`). No tienen que construirse al tiempo.
- Cada criterio de aceptación tiene al menos una prueba, identificada con el ID del requisito. Todo el código exige al menos 80 % de líneas y ramas, y el 100 % es la meta (`NFR-TST-001` a `003`). No se excluye código de la cobertura para llegar al umbral.
- Los contratos de la API se definen en OpenAPI y la arquitectura en ADR.
- Antes de implementar una parte se presenta un plan con la lista numerada de tareas, las decisiones, los archivos, las pruebas y los documentos que se tocarán. Se implementa solo tras su aprobación.
- El plan ejecutado de cada parte terminada se guarda en [planes/](../planes/) con el nombre `<ID>-<parte>.md`.
- ID retirados al fusionar (no se reutilizan): `FR-INV-002` → `FR-INV-001`, `FR-COST-002` → `FR-COST-001`, `FR-FIN-006` → `FR-FIN-002`, `FR-FIN-008` → `FR-FIN-007`, `NFR-SEC-003` → `FR-ACC-002`, `NFR-COMP-001` → `FR-DOC-001`, `NFR-COMP-002` → `FR-DOC-003`, `NFR-OPS-001` → `FR-COM-004`.

## Archivos

| Archivo | Contenido | Requisitos |
|---|---|---|
| [00-no-funcionales.md](00-no-funcionales.md) | Requisitos no funcionales | 24 |
| [01-acceso-sedes.md](01-acceso-sedes.md) | Acceso y sedes | 16 |
| [02-catalogo-clientes.md](02-catalogo-clientes.md) | Catálogo y clientes | 6 |
| [03-compras-costos.md](03-compras-costos.md) | Compras y costos | 9 |
| [04-inventario-produccion.md](04-inventario-produccion.md) | Inventario y producción | 10 |
| [05-comercial.md](05-comercial.md) | Comercial y comprobantes | 18 |
| [06-finanzas.md](06-finanzas.md) | Finanzas | 15 |
| [07-migracion.md](07-migracion.md) | Migración inicial | 5 |
| [08-informes.md](08-informes.md) | Informes | 4 |

## Orden de implementación

Cada requisito depende solo de otros con número menor; sus dependencias directas están en su ficha. Las reglas transversales se cumplen desde su posición en adelante, y las excepciones de migración abierta se completan en la última fase.

### Fase 1. Proyectos y base transversal

| Orden | ID | Requisito | Archivo |
|---|---|---|---|
| 1 | `NFR-MNT-001` | Idioma técnico y de documentación | [00](00-no-funcionales.md) |
| 2 | `NFR-BE-001` | Creación del proyecto backend | [00](00-no-funcionales.md) |
| 3 | `NFR-FE-001` | Creación del proyecto frontend | [00](00-no-funcionales.md) |
| 4 | `NFR-TST-001` | Pruebas del backend | [00](00-no-funcionales.md) |
| 5 | `NFR-TST-002` | Pruebas del frontend | [00](00-no-funcionales.md) |
| 6 | `NFR-TST-003` | Integración solo con pruebas aprobadas | [00](00-no-funcionales.md) |
| 7 | `NFR-MNT-002` | Módulos con límites de dominio claros | [00](00-no-funcionales.md) |
| 8 | `NFR-DATA-001` | Importes en COP con decimales | [00](00-no-funcionales.md) |
| 9 | `NFR-DATA-005` | Fechas de negocio en `America/Bogota` | [00](00-no-funcionales.md) |
| 10 | `NFR-DATA-002` | Consistencia transaccional | [00](00-no-funcionales.md) |
| 11 | `NFR-DATA-003` | Reintentos sin duplicados | [00](00-no-funcionales.md) |
| 12 | `NFR-SEC-001` | Almacenamiento seguro de contraseñas | [00](00-no-funcionales.md) |
| 13 | `NFR-SEC-004` | Trazabilidad de acciones | [00](00-no-funcionales.md) |
| 14 | `NFR-UX-001` | Interfaz en español y conceptos separados | [00](00-no-funcionales.md) |
| 15 | `NFR-UX-003` | Diseño para celular y con conexión | [00](00-no-funcionales.md) |

### Fase 2. Acceso, sedes y permisos

| Orden | ID | Requisito | Archivo |
|---|---|---|---|
| 16 | `FR-ACC-009` | Administrador inicial | [01](01-acceso-sedes.md) |
| 17 | `FR-ACC-002` | Crear y recuperar contraseña por correo | [01](01-acceso-sedes.md) |
| 18 | `FR-ACC-001` | Inicio de sesión | [01](01-acceso-sedes.md) |
| 19 | `FR-ACC-003` | Sesión y cierre | [01](01-acceso-sedes.md) |
| 20 | `FR-ORG-003` | Crear y editar sedes | [01](01-acceso-sedes.md) |
| 21 | `FR-ORG-002` | Separación de datos por sede | [01](01-acceso-sedes.md) |
| 22 | `FR-CAT-004` | Unidades de medida | [02](02-catalogo-clientes.md) |
| 23 | `FR-ACC-005` | Roles y catálogo de permisos | [01](01-acceso-sedes.md) |
| 24 | `FR-ACC-006` | Roles por sede | [01](01-acceso-sedes.md) |
| 25 | `FR-ACC-007` | Autorización en cada acción | [01](01-acceso-sedes.md) |
| 26 | `NFR-SEC-002` | Autorización verificada en servidor | [00](00-no-funcionales.md) |
| 27 | `FR-ACC-004` | Inhabilitar usuarios | [01](01-acceso-sedes.md) |
| 28 | `FR-ACC-010` | Al menos un administrador activo | [01](01-acceso-sedes.md) |
| 29 | `FR-ACC-008` | Auditoría de cambios sensibles | [01](01-acceso-sedes.md) |
| 30 | `FR-ACC-011` | Sesiones abiertas | [01](01-acceso-sedes.md) |
| 31 | `FR-ACC-012` | Aviso de nuevo inicio de sesión | [01](01-acceso-sedes.md) |
| 32 | `FR-ORG-004` | Perfil del negocio | [01](01-acceso-sedes.md) |
| 33 | `FR-ORG-001` | Almacenamientos y capacidad | [01](01-acceso-sedes.md) |

### Fase 3. Catálogo, clientes y costos base

| Orden | ID | Requisito | Archivo |
|---|---|---|---|
| 34 | `FR-CAT-001` | Productos y presentaciones | [02](02-catalogo-clientes.md) |
| 35 | `FR-CAT-002` | Insumos, empaques y compatibilidad | [02](02-catalogo-clientes.md) |
| 36 | `FR-CAT-003` | Recetas | [02](02-catalogo-clientes.md) |
| 37 | `FR-COST-001` | Tarifas por sede | [03](03-compras-costos.md) |
| 38 | `FR-COST-006` | Decimales y redondeo | [03](03-compras-costos.md) |
| 39 | `FR-CRM-001` | Clientes | [02](02-catalogo-clientes.md) |
| 40 | `FR-CRM-002` | Aliados y revendedores | [02](02-catalogo-clientes.md) |

### Fase 4. Dinero disponible

| Orden | ID | Requisito | Archivo |
|---|---|---|---|
| 41 | `FR-FIN-001` | Cuentas de efectivo y transferencias | [06](06-finanzas.md) |
| 42 | `FR-FIN-009` | Aportes y otros ingresos | [06](06-finanzas.md) |
| 43 | `FR-FIN-012` | Bloqueo de salidas sin saldo | [06](06-finanzas.md) |
| 44 | `FR-FIN-015` | Transferencias entre medios | [06](06-finanzas.md) |
| 45 | `FR-FIN-014` | Totales de caja | [06](06-finanzas.md) |

### Fase 5. Compras e inventario

| Orden | ID | Requisito | Archivo |
|---|---|---|---|
| 46 | `FR-PUR-001` | Compras y recepción | [03](03-compras-costos.md) |
| 47 | `FR-PUR-002` | Pagos de compras | [03](03-compras-costos.md) |
| 48 | `FR-PUR-003` | FIFO de insumos y costo de reposición | [03](03-compras-costos.md) |
| 49 | `FR-INV-009` | Inventario en bolsas selladas | [04](04-inventario-produccion.md) |
| 50 | `FR-INV-001` | Producción y consumo de empaque | [04](04-inventario-produccion.md) |
| 51 | `FR-INV-007` | Advertencia por capacidad | [04](04-inventario-produccion.md) |
| 52 | `FR-INV-004` | Consulta de existencias | [04](04-inventario-produccion.md) |
| 53 | `FR-INV-006` | Traslado de insumos | [04](04-inventario-produccion.md) |
| 54 | `FR-INV-003` | Salida FIFO de producto terminado | [04](04-inventario-produccion.md) |
| 55 | `FR-INV-005` | Pérdidas y daños | [04](04-inventario-produccion.md) |
| 56 | `FR-INV-011` | Ajustes por conteo | [04](04-inventario-produccion.md) |
| 57 | `FR-INV-008` | Reempacar | [04](04-inventario-produccion.md) |
| 58 | `FR-COST-003` | Costo de cada entrega | [03](03-compras-costos.md) |
| 59 | `FR-COST-004` | Costos y márgenes al vender | [03](03-compras-costos.md) |

### Fase 6. Venta inmediata, pedidos y cobros

| Orden | ID | Requisito | Archivo |
|---|---|---|---|
| 60 | `FR-COM-007` | Folios | [05](05-comercial.md) |
| 61 | `FR-COM-006` | Pedidos y ventas inmediatas | [05](05-comercial.md) |
| 62 | `FR-COM-009` | Entregas totales y parciales | [05](05-comercial.md) |
| 63 | `FR-FIN-003` | Anticipos y abonos | [06](06-finanzas.md) |
| 64 | `FR-FIN-004` | Venta a crédito | [06](06-finanzas.md) |
| 65 | `FR-FIN-005` | Excedentes de pago | [06](06-finanzas.md) |
| 66 | `FR-COM-008` | Reserva de inventario | [05](05-comercial.md) |
| 67 | `FR-COM-012` | Vender inventario apartado | [05](05-comercial.md) |
| 68 | `FR-INV-010` | Peso personalizado bajo pedido | [04](04-inventario-produccion.md) |
| 69 | `FR-COM-015` | Venta inmediata con producción en el momento | [05](05-comercial.md) |
| 70 | `FR-COST-005` | Descuento especial | [03](03-compras-costos.md) |
| 71 | `FR-FIN-016` | Sobrante de anticipo | [06](06-finanzas.md) |
| 72 | `FR-COM-010` | Editar pedido y cancelar saldo | [05](05-comercial.md) |
| 73 | `NFR-UX-002` | Advertencias antes de confirmar | [00](00-no-funcionales.md) |

### Fase 7. Cotizaciones y comprobantes

| Orden | ID | Requisito | Archivo |
|---|---|---|---|
| 74 | `FR-COM-001` | Registrar cotización | [05](05-comercial.md) |
| 75 | `FR-COM-002` | Disponibilidad al cotizar | [05](05-comercial.md) |
| 76 | `FR-COM-003` | Vencimiento | [05](05-comercial.md) |
| 77 | `FR-COM-005` | Convertir cotización | [05](05-comercial.md) |
| 78 | `FR-DOC-001` | Emitir comprobantes | [05](05-comercial.md) |
| 79 | `FR-DOC-002` | Regenerar comprobante de pedido | [05](05-comercial.md) |
| 80 | `FR-DOC-003` | Soporte no fiscal | [05](05-comercial.md) |
| 81 | `NFR-COMP-003` | Contenido independiente del formato | [00](00-no-funcionales.md) |
| 82 | `FR-COM-004` | Limpieza diaria de cotizaciones | [05](05-comercial.md) |

### Fase 8. Gastos y operación entre sedes

| Orden | ID | Requisito | Archivo |
|---|---|---|---|
| 83 | `FR-FIN-010` | Gastos | [06](06-finanzas.md) |
| 84 | `FR-FIN-013` | Efecto en caja y en utilidad | [06](06-finanzas.md) |
| 85 | `FR-COM-011` | Atención por dos sedes | [05](05-comercial.md) |
| 86 | `FR-FIN-002` | Clasificación del recaudo | [06](06-finanzas.md) |
| 87 | `FR-FIN-007` | Liquidación entre sedes | [06](06-finanzas.md) |
| 88 | `FR-FIN-011` | Historial de movimientos | [06](06-finanzas.md) |

### Fase 9. Correcciones

| Orden | ID | Requisito | Archivo |
|---|---|---|---|
| 89 | `FR-COM-013` | Devoluciones | [05](05-comercial.md) |
| 90 | `FR-FIN-017` | Editar pagos, gastos y compras | [06](06-finanzas.md) |
| 91 | `FR-COM-014` | Anulaciones con reverso | [05](05-comercial.md) |

### Fase 10. Informes

| Orden | ID | Requisito | Archivo |
|---|---|---|---|
| 92 | `FR-REP-001` | Filtros por periodo | [08](08-informes.md) |
| 93 | `FR-REP-002` | Consolidado por sedes | [08](08-informes.md) |
| 94 | `FR-REP-004` | Utilidad entregada y cobrada | [08](08-informes.md) |
| 95 | `FR-REP-003` | Tablero con detalle | [08](08-informes.md) |
| 96 | `NFR-DATA-004` | Caja y utilidad separadas | [00](00-no-funcionales.md) |

### Fase 11. Preparación y puesta en marcha

| Orden | ID | Requisito | Archivo |
|---|---|---|---|
| 97 | `NFR-OPS-002` | Copias y restauración | [00](00-no-funcionales.md) |
| 98 | `NFR-OPS-004` | Conservación del historial | [00](00-no-funcionales.md) |
| 99 | `NFR-OPS-005` | Disponibilidad | [00](00-no-funcionales.md) |
| 100 | `NFR-OPS-003` | Concurrencia | [00](00-no-funcionales.md) |
| 101 | `NFR-PERF-001` | Tiempos de respuesta | [00](00-no-funcionales.md) |
| 102 | `FR-MIG-001` | Carga manual del historial | [07](07-migracion.md) |
| 103 | `FR-MIG-002` | Saldos de apertura | [07](07-migracion.md) |
| 104 | `FR-PUR-004` | Saldos por pagar a proveedores | [03](03-compras-costos.md) |
| 105 | `FR-MIG-005` | Registro en cualquier orden | [07](07-migracion.md) |
| 106 | `FR-MIG-003` | Costos de ventas históricas | [07](07-migracion.md) |
| 107 | `FR-MIG-006` | Cerrar la migración | [07](07-migracion.md) |
