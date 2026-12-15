# Plan ejecutado — NFR-UX-003 · Diseño para celular y con conexión

**Requisito:** [NFR-UX-003](../requisitos/00-no-funcionales.md#nfr-ux-003--diseño-para-celular-y-con-conexión)  
**Parte:** frontend  
**Fecha:** 2026-12-14  
**Estado:** terminado y ajustado tras la revisión del responsable (2026-12-14); todas las pruebas pasan.

## Criterio de aceptación

Venta, pago y consulta se completan en un celular; sin conexión se informa y no se da por guardado.

Parte frontend: diseño adaptable y estado de conexión. Pruebas: flujos en pantalla de celular y pérdida de red.

## Dependencias

- [NFR-FE-001](../requisitos/00-no-funcionales.md#nfr-fe-001--creación-del-proyecto-frontend), frontend: hecho. Bootstrap 5 da la cuadrícula adaptable y Playwright ya corre cada prueba en escritorio y en celular (Pixel 7).
- [NFR-UX-001](../requisitos/00-no-funcionales.md#nfr-ux-001--interfaz-en-español-y-conceptos-separados), frontend: hecho (PR #19 en `main`). Una solicitud sin respuesta llega como `ApiError` con el código `NETWORK_ERROR` y nunca se presenta como guardada.
- [NFR-DATA-003](../requisitos/00-no-funcionales.md#nfr-data-003--reintentos-sin-duplicados), frontend: hecho. `SaveAttempt` conserva la clave para reintentar los mismos datos.
- Todavía no hay pantallas de venta, pago ni consulta. Este requisito deja la base: el layout adaptable, el estado de conexión y la franja sin conexión. Cada requisito funcional de esas pantallas trae su propia prueba de principio a fin en celular.

## Decisiones aprobadas (responsable, 2026-12-14)

| Tema | Decisión | Motivo |
|---|---|---|
| Nombre | El marco de pantalla se llama layout (`MainLayout`, en `layouts/main.layout.ts`), como en ADR-001; no "shell". | Pedido del responsable; ADR-001 ya preveía `main.layout.ts`. |
| Menú en celular | Por debajo de 768 px (punto de quiebre `md` de Bootstrap), un botón "Menú" en el encabezado despliega la lista de opciones como botones de al menos 48 px de alto. Desde 768 px, el menú es una barra lateral fija. *Cambiado en la revisión: ver abajo.* | Con unos 8 módulos, una barra inferior no alcanza; 48 px es el área táctil mínima que recomiendan las guías de accesibilidad. |
| Estado de conexión | `ConnectionStatusService` (`core/connection`) arranca con `navigator.onLine`, escucha los eventos `online` y `offline` de la ventana y expone `online` como signal de solo lectura. | Una sola fuente del estado para el layout y las páginas. |
| Franja sin conexión | `OfflineNoticeComponent` (`shared/components`) muestra "Sin conexión a internet. Nada se guardará hasta que vuelva la conexión." El layout la muestra, fija arriba, mientras `online()` es falso, dentro de una región `role="status"`. | ADR-001 ya preveía el aviso sin conexión en `shared/components`. |
| Páginas y conexión | Excepción a la tabla de ADR-001: `pages` puede usar `core/connection` (y nada más de `core`), para desactivar Guardar con `!online() \|\| saving`. ESLint lo verifica. | Las páginas no podían importar `core`; el resto de `core` sigue prohibido. |
| Nunca se da por guardado | Si la red falla igual, la solicitud llega como `NETWORK_ERROR` (`NFR-UX-001`), el formulario conserva lo escrito y la pantalla nunca muestra "guardado"; el usuario decide reintentar (`NFR-DATA-003`). | SPEC: el MVP requiere conexión. |
| Sin modo sin conexión | No hay service worker ni manifiesto, y nada se guarda en el navegador para enviarlo después. Una prueba lo verifica. | SPEC deja el trabajo sin conexión fuera del MVP. |

Fuera de alcance: las pantallas de venta, pago y consulta y sus pruebas en celular (con sus requisitos funcionales), el layout de inicio de sesión (`auth.layout.ts`, con `FR-ACC-001`) y las entradas del menú de cada módulo.

## Tareas

1. [x] Registrar este plan.
2. [x] Crear la rama local `feat/NFR-UX-003-frontend` desde `main`.
3. [x] Escribir primero las pruebas y comprobar que fallan: `connection-status.service.spec.ts`, `offline-notice.component.spec.ts`, `main.layout.spec.ts`, `app.spec.ts`, `module-boundaries.spec.ts`, `checks/ux/online-only.spec.ts` y `e2e/mobile-online.e2e.ts`.
4. [x] Implementar `ConnectionStatusService`, `OfflineNoticeComponent` y `MainLayout`; dejar `app.html` solo con `<router-outlet />` y usar `MainLayout` en la ruta `''`.
5. [x] Permitir `pages` → `core/connection` en `eslint.config.js`.
6. [x] Actualizar la ficha, ADR-001 (sección 2, frontend), el glosario, la guía senior y el README del frontend.
7. [x] Ejecutar `npm run verify` completo.

## Diseño

```text
src/app/core/connection/connection-status.service.ts   ConnectionStatusService: online como signal de solo lectura
src/app/shared/components/offline-notice.component.*   OfflineNoticeComponent: franja "Sin conexión a internet…"
src/app/layouts/main.layout.*                          MainLayout: encabezado, menú adaptable, franja y router-outlet
src/app/app.html                                       solo <router-outlet />
src/app/app.routes.ts                                  ruta '' con MainLayout; cada módulo agrega sus rutas hijas
eslint.config.js                                       elemento core-connection; pages → core-connection
src/checks/ux/online-only.spec.ts                      sin service worker ni manifiesto; viewport del dispositivo
e2e/mobile-online.e2e.ts                               menú por tamaño, sin scroll horizontal, pérdida de red
```

## Resultado

`npm run verify` (Node 26.15.0, `CI=1`) con código de salida 0: ESLint sin errores, cspell con 81 archivos y 0 problemas, Prettier y `typecheck` correctos; build de producción correcto (paquete inicial de 486,66 kB, 93,49 kB comprimido); `ng test --coverage` con **37 suites y 531 pruebas** aprobadas y cobertura de **100 %** en sentencias, ramas, funciones y líneas; Playwright con **18 pruebas** aprobadas (9 en escritorio y 9 en celular).

Las pruebas Jest nuevas fallaron antes de implementar (no existían el servicio, el componente ni el layout, y la regla de ESLint rechazaba `pages` → `core/connection`). La prueba que mantiene la franja visible al desplazarse falló en el primer intento porque alargaba el `body` y no el contenido del layout; se corrigió la prueba, no la regla.

Ajuste tras la revisión del responsable (2026-12-14): en computador, la barra lateral terminaba donde terminaba el contenido. Ahora el layout ocupa al menos el alto de la pantalla (`min-height: 100dvh`, con `100vh` de respaldo) y la barra llega hasta abajo. Primero se agregó la comprobación a "shows the menu that fits the screen" y falló (la barra medía 139 px en una pantalla de 720 px). `npm run verify` volvió a pasar con código de salida 0: 37 suites y 531 pruebas, 100 % de cobertura y 18 pruebas de Playwright.

Segundo ajuste del responsable (2026-12-14): el botón "Menú" pasa a ser un ícono de hamburguesa (SVG en línea, con nombre accesible "Abrir menú" o "Cerrar menú") que abre y cierra el menú también en computador; contraído, solo se ve el botón. En computador la barra empieza abierta y sigue abierta al elegir una opción; en celular la lista empieza cerrada y se cierra al elegir (`MainLayout` consulta `matchMedia('(min-width: 768px)')`). Las opciones van en texto oscuro y seminegrita en vez de enlaces azules, con la activa resaltada, y el encabezado, el menú y el contenido (ahora en una tarjeta blanca) tienen sombras suaves sobre un fondo gris. Se reescribieron primero `main.layout.spec.ts` y las pruebas del menú de `mobile-online.e2e.ts`, que agregan el grosor y el color del texto y las sombras. `npm run verify` con código de salida 0: 37 suites y **534 pruebas**, 100 % de cobertura y **24 pruebas de Playwright** (12 por proyecto).

Tercer ajuste del responsable (2026-12-14): cada opción del menú tiene un ícono SVG en línea (trazo de 24 × 24 en `menuItems`, sin dependencia nueva) y su nombre. En computador, la barra contraída ya no se oculta: queda angosta (5 rem) con solo los íconos; el nombre se desvanece pero sigue en el árbol de accesibilidad y aparece como texto emergente (`title`). El ancho cambia con una transición de 0,25 s; los nombres se desvanecen en 0,1 s al contraer y aparecen con 0,1 s de retraso al abrir. En celular la lista aparece con una animación corta. Con `prefers-reduced-motion` no hay transiciones ni animaciones. Se escribieron primero las pruebas: íconos y texto emergente en `main.layout.spec.ts` (fallaron) y, en `mobile-online.e2e.ts`, la barra angosta con íconos y la prueba de animación con y sin menos movimiento. `npm run verify` con código de salida 0: 37 suites y **536 pruebas**, 100 % de cobertura y **26 pruebas de Playwright** (13 por proyecto).

## Criterio de aceptación → pruebas

| Criterio (parte frontend) | Prueba |
|---|---|
| La interfaz se usa en un celular: botón de hamburguesa y opciones con áreas táctiles de 48 px | `e2e/mobile-online.e2e.ts` ("shows a hamburger button of touch size on every screen", "opens and closes the menu as fits the screen", proyecto `mobile`), `main.layout.spec.ts` (empieza cerrado, abre y cierra, cierra al elegir) |
| En computador el menú es una barra lateral que llega hasta abajo y se contrae a una barra angosta con solo los íconos | `e2e/mobile-online.e2e.ts` ("opens and closes the menu as fits the screen", proyecto `desktop`), `main.layout.spec.ts` (empieza abierto, sigue abierto al elegir) |
| Cada opción tiene ícono; contraída, nombre como texto emergente | `main.layout.spec.ts` ("shows an icon and a label for each option…", "names each option with a tooltip…") |
| Transición al abrir y cerrar, sin animación si el sistema pide menos movimiento | `e2e/mobile-online.e2e.ts` ("animates the menu unless the user asks for less motion") |
| Texto del menú más grueso y sin azul; contenedores con sombra | `e2e/mobile-online.e2e.ts` ("shows the menu options in bold dark text…", "lifts the header, the menu and the content with shadows") |
| La página cabe en el ancho del celular | `e2e/mobile-online.e2e.ts` ("fits the width of the screen without horizontal scroll"), `online-only.spec.ts` ("sizes the page to the width of the device") |
| Toda pantalla se muestra dentro del layout | `app.spec.ts` ("shows every page inside the main layout", "leaves only the router outlet in the root component") |
| Sin conexión se informa | `connection-status.service.spec.ts` (5 pruebas), `main.layout.spec.ts` (sin aviso con red, aviso al perderla, aviso desde el inicio), `offline-notice.component.spec.ts`, `e2e/mobile-online.e2e.ts` ("warns while there is no connection…", "keeps the warning at the top of the screen while scrolling") |
| Sin conexión no se da por guardado | `offline-notice.component.spec.ts` ("never says that something was saved…"); la solicitud fallida es `NETWORK_ERROR` y no se presenta como guardada (`api-error.model.spec.ts`, `api-error.interceptor.spec.ts`, de `NFR-UX-001`) |
| No hay modo sin conexión | `online-only.spec.ts` (sin `@angular/service-worker`, sin service worker ni manifiesto, sin registro), `e2e/mobile-online.e2e.ts` ("keeps nothing in the browser to send later") |
| Solo las páginas pueden leer el estado de conexión | `module-boundaries.spec.ts` (acepta `pages` y `layouts`; rechaza otra parte de `core` desde `pages`, y el estado desde presentadores, componentes y `shared`) |

## Pendientes

- Venta, pago y consulta en celular: cada requisito funcional (`FR-COM-*`, `FR-FIN-*`) trae su prueba de principio a fin en el proyecto `mobile` y desactiva Guardar con `!online() || saving`.
- Cada módulo agrega su opción a `menuItems` de `MainLayout` y sus rutas hijas. Si el menú depende de permisos o de la sede activa, se decide con `FR-ACC-007` y `FR-ORG-002`.
- El layout de inicio de sesión (`auth.layout.ts`) llega con `FR-ACC-001`.
- No se probó en un celular físico: solo con la emulación de Pixel 7 de Playwright.
- Fuera de alcance: si una prueba de Playwright falla y deja trazas en `playwright-report/trace/`, `npm run lint` revisa esos archivos y falla. Conviene ignorar `playwright-report/` y `test-results/` en `eslint.config.js`.

## Commit sugerido

```
git add -A frontend docs
git commit -m "feat(NFR-UX-003): add mobile layout and offline notice"
```
