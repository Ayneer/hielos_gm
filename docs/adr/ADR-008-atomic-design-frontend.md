# ADR-008 · Componentes del frontend con atomic design

**Estado:** aceptado  
**Fecha:** 2026-12-15  
**Cambios:** 2026-12-16, cada componente, página, presentador y layout vive en su propia carpeta y tiene su plantilla y sus estilos en archivos aparte (sección 1, revisión del responsable). 2026-12-17, se agrega el átomo `IconButtonComponent`, que `PasswordFieldComponent` usa como ícono de ojo al final del campo (pedido del responsable, plan de [FR-ACC-001, frontend](../planes/FR-ACC-001-frontend.md)). 2026-12-17, los organismos de un módulo viven en la carpeta de su página o en el `shared` del módulo, y los eventos de las plantillas solo llaman a un método del componente (revisión del responsable, [plan del cambio](../planes/REFACTOR-frontend-page-folders.md)). 2026-12-17, nuevo átomo `LoadingOverlayComponent`, y `ButtonComponent` muestra un indicador de carga mientras está ocupado (revisión del responsable, plan de [FR-ACC-003, frontend](../planes/FR-ACC-003-frontend.md)). 2026-12-19, los íconos nuevos vienen de Bootstrap Icons, `ButtonComponent` puede llevar un ícono antes de su texto, se agregan las moléculas `ModalComponent` y `ActionMenuComponent` y los campos y botones miden 48 px solo en pantallas táctiles (ajustes del responsable, plan de [FR-ORG-002, frontend](../planes/FR-ORG-002-frontend.md)).  
**Precisa:** [ADR-001, sección 2, frontend](ADR-001-arquitectura-base.md#frontend): las carpetas `shared/components` y `features/<module>/components`, y la regla de dependencias que las verifica.  
**Requisitos relacionados:** [NFR-MNT-001](../requisitos/00-no-funcionales.md#nfr-mnt-001--idioma-técnico-y-de-documentación), [NFR-MNT-002](../requisitos/00-no-funcionales.md#nfr-mnt-002--módulos-con-límites-de-dominio-claros), [NFR-UX-003](../requisitos/00-no-funcionales.md#nfr-ux-003--diseño-para-celular-y-con-conexión), [FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo)

Los términos técnicos de este documento se definen en el [glosario técnico](../GLOSARIO-TECNICO.md).

## Contexto

Hasta [FR-ACC-002](../requisitos/01-acceso-sedes.md#fr-acc-002--crear-y-recuperar-contraseña-por-correo), el frontend tenía un solo componente compartido, la franja sin conexión. Las pantallas de contraseña son las primeras con formularios, y cada módulo siguiente repetirá campos, botones, avisos y formularios. ADR-001 decía dónde vive un componente (`shared/components` o `features/<module>/components`), pero no de qué tamaño es ni qué otros componentes puede usar. El responsable pidió organizar los componentes con [atomic design](../GLOSARIO-TECNICO.md) (2026-12-15).

## Decisión

### 1. Niveles y carpetas

| Nivel | Qué es | Dónde vive | Ejemplos |
|---|---|---|---|
| [Átomo](../GLOSARIO-TECNICO.md) | La pieza visual mínima, que no se divide más | `shared/components/atoms/` | `AlertComponent`, `ButtonComponent`, `IconButtonComponent`, `LoadingOverlayComponent`, `TextInputComponent` |
| [Molécula](../GLOSARIO-TECNICO.md) | Unos pocos átomos juntos con un propósito | `shared/components/molecules/` | `FormFieldComponent`, `PasswordFieldComponent`, `OfflineNoticeComponent` |
| [Organismo](../GLOSARIO-TECNICO.md) | Una sección completa de una pantalla | `features/<module>/pages/<page>/components/organisms/` si es de una página; `features/<module>/shared/components/organisms/` si lo usan varias páginas del módulo; `shared/components/organisms/` si es genérico | `PasswordRulesComponent`, `ResetPasswordFormComponent`, `ForgotPasswordFormComponent`, `SignInFormComponent` |
| [Plantilla](../GLOSARIO-TECNICO.md) | La estructura de la pantalla, sin datos | `layouts/` (sin cambio de nombre) | `MainLayout`, `AuthLayout` |
| Página | La plantilla con datos reales | `features/<module>/pages/<page>/` | `SignInPage`, `ResetPasswordPage`, `ForgotPasswordPage` |

- **El criterio es de quién sabe la pieza, no solo si se reutiliza.** `shared` no puede depender de `features` (ADR-001). Por eso, átomos y moléculas, que son genéricos, viven **solo en `shared`**. Un organismo que usa el modelo de un módulo (por ejemplo, `PasswordRule`) vive en ese módulo; uno genérico, como un menú o una tabla, vive en `shared`.
- Si algún día una molécula necesita el modelo de un módulo, se trata como organismo de ese módulo.
- Los nombres no cambian: `*.component.ts` con la clase `…Component`, y sus entradas en un objeto `…Args` de `arguments` (`shared/arguments`, o `arguments` de la página o del `shared` del módulo), como pide ADR-001.
- Presentadores, casos de uso, servicios y la configuración no cambian.
- Precisión del 2026-12-16 (revisión del responsable): cada componente vive en una carpeta con su nombre, en su nivel (`atoms/button/button.component.ts`), con su `.html`, su `.scss` si tiene estilos y su prueba. Lo mismo vale para páginas, presentadores y layouts. Ningún componente tiene la plantilla o los estilos dentro del `.ts`.
- Precisión del 2026-12-17 (revisión del responsable): un evento de una plantilla solo llama a un método del componente (`(submit)="submitForm($event)"`, `(valueChange)="changeEmail($event)"`); `$event.preventDefault()`, emitir una salida o cambiar un `signal` van en ese método del `.ts`, que una prueba unitaria alcanza sin depender del HTML.

### 2. Dependencias

Cada nivel usa solo los niveles de abajo:

| Desde | Puede usar |
|---|---|
| Átomo | `shared/arguments`, `shared/helpers`, `shared/model` y paquetes; ningún componente |
| Molécula | átomos, más lo del átomo |
| Organismo de `shared` | moléculas, átomos y otros organismos de `shared`, más lo del átomo |
| Organismo de un módulo | los componentes de `shared`, otros organismos, `arguments` y `model` de su módulo |
| Página | todo lo anterior, sus presentadores y `core/connection` (ADR-001, `NFR-UX-003`) |
| Plantilla (`layouts`) | `layouts`, `core` y todo `shared` |

- `shared/helpers`, `shared/arguments`, `shared/model` y `shared/interfaces` no usan componentes.
- Un organismo puede usar otro organismo, como en atomic design. ESLint verifica las dependencias **entre** niveles; **dentro** de un mismo nivel (un átomo que usa otro átomo, una molécula que usa otra) no lo distingue, porque cada nivel es un solo elemento de `eslint-plugin-boundaries`. La revisión de código cuida ese caso.

### 3. Cómo se verifica

- `local/layer-naming` cierra `shared/components` a `atoms`, `molecules` y `organisms`, y el `components` de cada página y del `shared` de cada módulo a `organisms`. Un componente suelto en `components/` o en otra subcarpeta se rechaza.
- Con la opción `ownFolder`, `local/layer-naming` rechaza un componente, página, presentador o layout cuya carpeta no tenga su nombre (`atoms/button.component.ts` o `atoms/alert/button.component.ts`).
- `@angular-eslint/component-max-inline-declarations`, con límite 0, rechaza `template`, `styles` y `animations` dentro del `.ts`.
- `boundaries/dependencies` tiene un elemento por nivel de `shared` (`shared-atoms`, `shared-molecules`, `shared-organisms`) con la tabla de la sección 2.
- `src/checks/conventions/template-events.spec.ts` revisa que cada evento de los `.html` de `src/app` sea una sola llamada a un método.
- Las pruebas `src/checks/conventions/layer-naming.spec.ts` y `module-boundaries.spec.ts` cubren cada regla con ejemplos aceptados y rechazados.

## Alternativas consideradas

- **Los cinco niveles dentro de cada módulo** (`features/<module>/components/atoms`, `molecules` y `organisms`). Se descartó: los átomos y las moléculas casi nunca conocen un módulo, así que esas carpetas quedarían vacías o duplicarían piezas de `shared`.
- **Renombrar `layouts` a `templates`.** Se descartó: `layouts` ya está en ADR-001, en el código y en las pruebas, y "plantilla" en Angular se confunde con el HTML de un componente.
- **Seguir sin niveles.** Se descartó: sin una regla de tamaño, los componentes de formulario se repetirían en cada pantalla, con estilos y accesibilidad distintos.

## Consecuencias

- Un campo, un botón o un aviso se hace una vez, con su área táctil de 48 px (`NFR-UX-003`) y su accesibilidad, y todas las pantallas lo reutilizan.
- Precisión del 2026-12-19 (ajustes del responsable, plan de [FR-ORG-002, frontend](../planes/FR-ORG-002-frontend.md)):
  - Campos, selectores y botones de Bootstrap (`.form-control`, `.form-select`, `.btn`) tienen la altura de Bootstrap con mouse y 48 px en pantallas táctiles (`@media (pointer: coarse)`, en `src/styles/styles.scss`). Las opciones y el botón del menú siguen midiendo 48 px siempre.
  - Los íconos nuevos se toman de Bootstrap Icons (`bootstrap-icons`, cargado en `angular.json`) con `<i class="bi bi-<nombre>" aria-hidden="true">`. `ButtonArgs.icon` pone uno antes del texto del botón. Los íconos SVG en línea del menú y del ojo de la contraseña se quedan como están.
  - `ModalComponent` (`shared/components/molecules/modal`) es la ventana modal: usa el `<dialog>` del navegador con el aspecto de la modal de Bootstrap, sin el JavaScript de Bootstrap. El padre guarda si está abierta y decide qué pasa con lo escrito; la modal solo avisa (`dismiss`) cuando el usuario la cierra con su X o con Escape. No se cierra al tocar fuera, para no perder lo escrito.
  - `ActionMenuComponent` (`shared/components/molecules/action-menu`) es el menú de tres puntos de una tarjeta, con el aspecto del menú desplegable de Bootstrap y sin su JavaScript. Sigue el patrón de divulgación (*disclosure*): el botón dice con `aria-expanded` si la lista está abierta, y cada acción es un botón al que se llega con Tab. Elegir, Escape, un clic fuera o sacar el foco lo cierran. Solo avisa qué acción se eligió (`choose`); la hace el padre.
- `OfflineNoticeComponent` pasó de `shared/components` a `shared/components/molecules` y ahora usa `AlertComponent`.
- Cada requisito que agregue componentes debe ubicarlos en un nivel. Si duda entre molécula y organismo, la pregunta es si usa el modelo de un módulo.

## Seguimiento

- Si llegan a ser muchos los átomos, evaluar una página de catálogo de componentes (por ejemplo, Storybook) con su propio ADR.
- Revisar en la primera pantalla con tabla si la tabla es un organismo de `shared`.
