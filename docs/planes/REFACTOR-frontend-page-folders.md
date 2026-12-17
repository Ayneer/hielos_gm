# Plan ejecutado — Módulos del frontend organizados por página

**Tipo:** cambio de estructura del frontend (sin requisito funcional)  
**Parte:** frontend  
**Fecha:** 2026-12-17  
**Estado:** terminado; todas las pruebas pasan.

## Objetivo

Pedido del responsable (2026-12-17): que cada caso de uso de un módulo tenga su propia carpeta con todas sus capas, que los casos de uso y los DTO se separen por carpeta, y que las plantillas no tengan lógica en sus eventos, para probar mejor.

## Decisiones aprobadas (responsable, 2026-12-17)

| Tema | Decisión | Motivo |
|---|---|---|
| Carpeta raíz | Cada página es la carpeta raíz de su caso de uso: `features/<module>/pages/<page>/`, con `<page>.page.ts` y las carpetas `model`, `interfaces`, `mappers`, `services`, `use-cases`, `presenters`, `components/organisms` y `arguments`. | "En teoría cada módulo tiene páginas → `pages/sign-in`." |
| Lo común | `features/<module>/shared/` con `model`, `interfaces`, `mappers`, `services`, `components/organisms` y `arguments`. Una página no importa otra; solo el `shared` de su módulo. | Restablecer y recuperar la contraseña son páginas distintas que comparten `PasswordsService`. |
| Raíz del módulo | `<module>.routes.ts` y `config/` siguen en la raíz. | Enlazan y cargan todas las páginas. |
| Casos de uso | Uno por carpeta: `use-cases/<use-case>/<use-case>.use-case.ts`, con su prueba. | Pedido del responsable. |
| DTO | El contrato del servicio en la raíz de `interfaces`; los DTO en `requests/` (`*-request.dto.ts`, `…RequestDto`) y `responses/` (`*-response.dto.ts`, `…ResponseDto`). | "Separar los request de los responses." |
| `access` | `shared/model` (`RawPassword`, `EmailAddress`, `NewPassword`, `PasswordRule`), `shared/interfaces` (`PasswordsService` y los dos `requests`), `shared/services` (`PasswordsHttpService`); páginas `sign-in`, `reset-password` (también `create-password`) y `forgot-password`. | `NewPassword` y `PasswordRule` suben a `shared` porque el contrato compartido recibe una `NewPassword`. |
| Eventos de las plantillas | Un evento solo llama a un método del componente (`(submit)="submitForm($event)"`); `preventDefault()`, emitir salidas o cambiar un `signal` van en el `.ts`. | "Los HTML deben llamar a una función del `.ts`… esto servirá para hacer mejor los test." |
| Vistas | La interfaz de vista de cada presentador (`*.view.ts`) va en `interfaces` de su página, como elemento aparte de ESLint (`views`): presentador y página la usan sin alcanzar los contratos de servicio. | "Los `SignInView` deben estar en la carpeta de interfaces." |
| Commit | Cambio aparte de FR-ACC-001, con commit `refactor`. | Separar la funcionalidad de la reorganización. |

## Tareas

1. [x] Registrar este plan.
2. [x] Escribir primero las pruebas y comprobar que fallan: `layer-naming.spec.ts` (carpetas de módulo, página y `shared`, casos de uso en su carpeta, `requests` y `responses`, carpetas cerradas con `*`), `module-boundaries.spec.ts` (dependencias dentro de una página, hacia el `shared` del módulo, entre páginas y entre módulos) y `template-events.spec.ts` (nueva). Fallaron 79 de 211 pruebas de convenciones antes del cambio.
3. [x] Cambiar `eslint.config.js` (tabla de capas por página y por `shared` del módulo, elementos y políticas de `eslint-plugin-boundaries`) y `eslint-rules/layer-naming.js` (carpetas cerradas que aceptan cualquier subcarpeta con `*`).
4. [x] Mover los 53 archivos de `access` y reescribir sus imports; actualizar las rutas de ejemplo de `password-handling.spec.ts`.
5. [x] Sacar la lógica de los eventos de 10 plantillas (`ButtonComponent`, `IconButtonComponent`, `TextInputComponent`, `FormFieldComponent`, `PasswordFieldComponent` y los tres formularios de `access`) a métodos del `.ts`, con una prueba nueva por formulario que comprueba `preventDefault()`.
6. [x] Documentar: ADR-001 (árbol y precisión de la sección 2), ADR-008, PROJECT_RULES, guía senior (4.2 y 4.8, más rutas de 2.6, 2.7 y 4.6), glosario (Página y Organismo), README del frontend y NFR-SEC-001.
7. [x] Ejecutar `npm run lint`, el build de producción, `ng test --coverage` y Playwright completos.
8. [x] Segunda indicación del responsable: pruebas primero de la vista en `interfaces` (aceptada ahí; rechazada en `presenters` o en el `shared` del módulo; presentador y página la usan; la vista no usa casos de uso ni contratos de servicio, ni un presentador usa la vista de otra página), elemento `views` en `eslint-plugin-boundaries`, mover las tres vistas de `access` y documentar.

## Diseño

```text
features/access/
├── access.routes.ts
├── config/access.config.ts
├── shared/
│   ├── model/        raw-password, email-address, new-password, password-rule
│   ├── interfaces/   passwords.service.interface.ts
│   │   └── requests/ password-recovery-request.dto.ts, password-reset-request.dto.ts
│   └── services/     passwords-http.service.ts
└── pages/
    ├── sign-in/          sign-in.page.*, arguments/, components/organisms/sign-in-form/,
    │                     interfaces/ (sessions.service.interface.ts, sign-in.view.ts, requests/, responses/),
    │                     model/ (signed-in-session, role-assignment, role-scope),
    │                     presenters/sign-in/, services/sessions-http.service.ts, use-cases/sign-in/
    ├── reset-password/   reset-password.page.*, arguments/, components/organisms/ (password-rules,
    │                     reset-password-form), interfaces/reset-password.view.ts, presenters/reset-password/, use-cases/reset-password/
    └── forgot-password/  forgot-password.page.*, arguments/, components/organisms/forgot-password-form/,
                          interfaces/forgot-password.view.ts, presenters/forgot-password/, use-cases/request-password-recovery/
```

Reglas de dependencias (`eslint-plugin-boundaries`):

- Las capas de una página son elementos con dos capturas, módulo y página; la tabla de ADR-001 se aplica solo dentro de la misma página.
- Las capas del `shared` del módulo (`module-shared-*`) capturan solo el módulo. Cada capa de una página puede usar las mismas capas del `shared` de su módulo que puede usar en su página; el `shared` del módulo sigue la tabla entre sus propias capas y no usa páginas.
- `config` usa los contratos, servicios y casos de uso de todas sus páginas y del `shared` de su módulo; `<module>.routes.ts` usa cualquier página y `config`.
- Una prueba puede usar cualquier capa de su propio módulo, como antes.

## Resultado

En el contenedor de trabajo, con Node 26.15.1:

- `npm run lint`: código de salida 0 (ESLint, cspell con 185 archivos y 0 problemas, Prettier y `typecheck`).
- `ng build --configuration production`: correcto; paquete inicial de 497,80 kB (96,80 kB comprimido), sin cambio, y `access-routes` en un archivo diferido de 24,84 kB.
- `ng test --coverage`: **69 suites y 776 pruebas** aprobadas (709 antes); cobertura de **100 %** en sentencias, ramas, funciones y líneas.
- Playwright: **62 pruebas**, 61 aprobadas y "NFR-UX-003 opens and closes the menu as fits the screen" en escritorio inestable (pasó al reintentar), igual que en `main` en este contenedor. Se ejecutó con el Chromium del entorno.

| Regla | Prueba |
|---|---|
| Un módulo solo tiene rutas, `config`, `shared` y `pages` | `layer-naming.spec.ts` ("rejects features/sales/model/sale.model.ts", "…/use-cases/register-sale.use-case.ts") |
| Cada página en su carpeta, sin archivos sueltos | `layer-naming.spec.ts` ("rejects features/sales/pages/sale-list.page.ts", "…/sale-list/sale-list.ts", "accepts any child folder where the table says *") |
| Un caso de uso por carpeta | `layer-naming.spec.ts` ("rejects …/use-cases/list-sales.use-case.ts") |
| DTO en `requests` y `responses` | `layer-naming.spec.ts` (aceptados y rechazados de `interfaces`) |
| El `shared` del módulo no tiene páginas, presentadores ni casos de uso | `layer-naming.spec.ts` |
| Una página no usa otra; sí el `shared` de su módulo | `module-boundaries.spec.ts` ("a page uses the presenter of another page…", "a use case of a page uses the shared contract…") |
| El `shared` del módulo no usa páginas ni el de otro módulo | `module-boundaries.spec.ts` |
| La vista del presentador vive en `interfaces` y no abre los contratos de servicio | `layer-naming.spec.ts` ("…/interfaces/sale-list.view.ts", "rejects …/presenters/sale-list/sale-list.view.ts"), `module-boundaries.spec.ts` ("a presenter uses the view of its page in interfaces", "a view imports a service contract") |
| Los eventos de las plantillas llaman a un método | `template-events.spec.ts` y las pruebas de `preventDefault()` de los tres formularios |

## Pendientes y riesgos

- Los planes y ADR anteriores conservan las rutas viejas (`features/access/model/…`) como historia.
- `template-events.spec.ts` revisa los `.html` con una expresión regular: acepta una llamada con `$event` o un valor de la plantilla (`open(sale.id)`), y no revisa plantillas en línea, que ya están prohibidas fuera de las pruebas.
- Decidir qué sube a `shared` es criterio del equipo: ESLint solo impide que una página importe otra.

## Commit sugerido

```
git commit -m "refactor(frontend): organize feature modules by page"
```
