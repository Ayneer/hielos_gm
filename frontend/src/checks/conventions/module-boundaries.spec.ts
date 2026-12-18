import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join, posix } from 'node:path';
import { deserialize, serialize } from 'node:v8';
import { ESLint, Linter } from 'eslint';

// ESLint clones rule options with structuredClone, which the jsdom test environment lacks.
globalThis.structuredClone ??= (value) => deserialize(serialize(value));

const projectConfig = require('../../../eslint.config.js') as Linter.Config[];

// The sample project lives in a temporary folder, so the repository holds no file that breaks
// the rules on purpose. Each sample file imports the files listed for it, so linting one file
// checks exactly those dependencies. Paths are under src/app unless they start with src/; a
// target without the .ts extension is a package, `lazy:` marks a dynamic import() and `export:`
// a re-export.
const sampleFiles = new Map<string, string[]>();
let sampleRoot = '';

function fromRoot(path: string): string {
  return path.startsWith('src/') ? path : `src/app/${path}`;
}

function specifier(from: string, target: string): string {
  if (!target.endsWith('.ts')) {
    return target;
  }
  const relative = posix.relative(posix.dirname(fromRoot(from)), fromRoot(target).slice(0, -3));
  return relative.startsWith('.') ? relative : `./${relative}`;
}

function sourceOf(path: string, imports: string[]): string {
  const lines: string[] = [];
  const used: string[] = [];
  imports.forEach((target, index) => {
    if (target.startsWith('export:')) {
      lines.push(`export * from '${specifier(path, target.slice('export:'.length))}';`);
    } else if (target.startsWith('lazy:')) {
      const source = specifier(path, target.slice('lazy:'.length));
      lines.push(`export const load${index} = () => import('${source}');`);
    } else {
      lines.push(`import * as dependency${index} from '${specifier(path, target)}';`);
      used.push(`dependency${index}`);
    }
  });
  lines.push(`export const dependencies = [${used.join(', ')}];`);
  return `${lines.join('\n')}\n`;
}

function writeSample(): string {
  const root = mkdtempSync(join(tmpdir(), 'module-boundaries-'));
  const paths = new Set(sampleFiles.keys());
  for (const imports of sampleFiles.values()) {
    imports
      .map((target) => target.replace(/^(lazy|export):/, ''))
      .filter((target) => target.endsWith('.ts'))
      .forEach((target) => paths.add(target));
  }
  for (const path of paths) {
    const file = join(root, fromRoot(path));
    mkdirSync(dirname(file), { recursive: true });
    writeFileSync(file, sourceOf(path, sampleFiles.get(path) ?? []));
  }
  return root;
}

async function boundaryProblems(path: string): Promise<string[]> {
  const eslint = new ESLint({
    cwd: sampleRoot,
    overrideConfigFile: true,
    overrideConfig: [...projectConfig, { settings: { 'boundaries/root-path': sampleRoot } }],
  });
  const [result] = await eslint.lintFiles([join(sampleRoot, fromRoot(path))]);
  // Only the dependency rules matter here; layer naming has its own tests (NFR-MNT-001).
  return result.messages
    .map((message) => message.ruleId ?? message.message)
    .filter((rule) => rule.startsWith('boundaries/') || !rule.includes('/'));
}

// Layers of a page of a module, as listed in ADR-001, section 2: each page is the root folder of
// its use case (REFACTOR-frontend-page-folders).
const sales = {
  model: 'features/sales/pages/sale-list/model/sale.model.ts',
  interfaces: 'features/sales/pages/sale-list/interfaces/sales.service.interface.ts',
  dto: 'features/sales/pages/sale-list/interfaces/responses/sale-response.dto.ts',
  mappers: 'features/sales/pages/sale-list/mappers/sale.mapper.ts',
  services: 'features/sales/pages/sale-list/services/sales-http.service.ts',
  useCases: 'features/sales/pages/sale-list/use-cases/register-sale.use-case.ts',
  presenters: 'features/sales/pages/sale-list/presenters/sale-list.presenter.ts',
  view: 'features/sales/pages/sale-list/interfaces/sale-list.view.ts',
  pages: 'features/sales/pages/sale-list/sale-list.page.ts',
  components:
    'features/sales/pages/sale-list/components/organisms/sale-card/sale-card.component.ts',
  arguments: 'features/sales/pages/sale-list/arguments/sale-card.args.ts',
  config: 'features/sales/config/sales.config.ts',
  routes: 'features/sales/sales.routes.ts',
};
// What two or more pages of the sales module use.
const salesShared = {
  model: 'features/sales/shared/model/sale-status.model.ts',
  interfaces: 'features/sales/shared/interfaces/sales.service.interface.ts',
  dto: 'features/sales/shared/interfaces/requests/register-sale-request.dto.ts',
  mappers: 'features/sales/shared/mappers/sale.mapper.ts',
  services: 'features/sales/shared/services/sales-http.service.ts',
  components: 'features/sales/shared/components/organisms/sale-total/sale-total.component.ts',
  arguments: 'features/sales/shared/arguments/sale-total.args.ts',
};
// Another page of the same module.
const saleDetail = {
  model: 'features/sales/pages/sale-detail/model/sale-detail.model.ts',
  interfaces: 'features/sales/pages/sale-detail/interfaces/sale-details.service.interface.ts',
  useCases: 'features/sales/pages/sale-detail/use-cases/get-sale/get-sale.use-case.ts',
  presenters: 'features/sales/pages/sale-detail/presenters/sale-detail/sale-detail.presenter.ts',
  page: 'features/sales/pages/sale-detail/sale-detail.page.ts',
};
const stockShared = {
  model: 'features/stock/shared/model/stock-unit.model.ts',
};
const stock = {
  model: 'features/stock/pages/stock-list/model/stock.model.ts',
  interfaces: 'features/stock/pages/stock-list/interfaces/stock.service.interface.ts',
  useCases: 'features/stock/pages/stock-list/use-cases/list-stock.use-case.ts',
  routes: 'features/stock/stock.routes.ts',
};
const shared = {
  model: 'shared/model/money.model.ts',
  interfaces: 'shared/interfaces/api-error.dto.ts',
  atoms: 'shared/components/atoms/money-input.component.ts',
  molecules: 'shared/components/molecules/form-field.component.ts',
  organisms: 'shared/components/organisms/data-table.component.ts',
  arguments: 'shared/arguments/money-input.args.ts',
  helpers: 'shared/helpers/format-cop.helper.ts',
  pipes: 'shared/pipes/cop.pipe.ts',
};
const core = 'core/interceptors/error.interceptor.ts';
const connection = 'core/connection/connection-status.service.ts';
const appEnvironment = 'core/config/app-environment.ts';
const guards = 'core/guards/session-required.guard.ts';
const layout = 'layouts/main.layout.ts';

// Allowed dependencies: the table of ADR-001, section 2, plus the notes of 2026-12-07.
const accepted: [string, string, string[]][] = [
  [
    'the view of a page uses its model and arguments',
    sales.view,
    [sales.model, sales.arguments, shared.model],
  ],
  [
    'a presenter uses the view of its page in interfaces',
    'features/sales/pages/sale-list/presenters/sale-cancel.presenter.ts',
    [sales.view, sales.useCases],
  ],
  [
    'a page implements the view of its presenter',
    'features/sales/pages/sale-list/sale-cancel.page.ts',
    [sales.view, sales.presenters],
  ],
  [
    'model uses its own layer and shared/model',
    'features/sales/pages/sale-list/model/sale-line.model.ts',
    [sales.model, shared.model],
  ],
  [
    'interfaces use model, shared/model and shared/interfaces',
    sales.dto,
    [sales.interfaces, sales.model, shared.model, shared.interfaces],
  ],
  ['mappers use model and interfaces', sales.mappers, [sales.model, sales.dto, shared.model]],
  [
    'services use interfaces, mappers, model and core',
    sales.services,
    [sales.interfaces, sales.mappers, sales.model, shared.model, core, '@angular/common/http'],
  ],
  [
    'use cases use interfaces and model',
    sales.useCases,
    [sales.interfaces, sales.model, shared.model, 'rxjs'],
  ],
  [
    'presenters use use cases, model and arguments',
    sales.presenters,
    [sales.useCases, sales.model, sales.arguments, shared.model, '@angular/core'],
  ],
  [
    'pages use presenters, components, arguments and shared',
    sales.pages,
    [
      sales.presenters,
      sales.components,
      sales.arguments,
      shared.atoms,
      shared.molecules,
      shared.organisms,
      shared.pipes,
      shared.helpers,
    ],
  ],
  [
    'pages use the connection status of core (NFR-UX-003)',
    'features/sales/pages/sale-list/sale-form.page.ts',
    [sales.presenters, connection],
  ],
  [
    'pages use the values of the environment in core/config, such as the business name (FR-ACC-002)',
    'features/sales/pages/sale-list/sale-receipt.page.ts',
    [sales.presenters, appEnvironment],
  ],
  [
    'pages use the model of their module to validate what the user types (FR-ACC-002)',
    'features/sales/pages/sale-list/sale-entry.page.ts',
    [sales.presenters, sales.model, shared.model],
  ],
  [
    'the connection status uses core and shared like the rest of core',
    connection,
    [core, shared.model],
  ],
  [
    'organisms of a module use arguments, model and the shared components (ADR-008)',
    sales.components,
    [
      sales.arguments,
      sales.model,
      shared.atoms,
      shared.molecules,
      shared.organisms,
      shared.arguments,
      shared.model,
    ],
  ],
  ['arguments use model', sales.arguments, [sales.model, shared.model]],
  [
    'config uses interfaces, services and use cases',
    sales.config,
    [sales.interfaces, sales.services, sales.useCases],
  ],
  [
    'module routes use pages and config',
    sales.routes,
    [sales.pages, sales.config, '@angular/router'],
  ],
  [
    'module routes protect their pages with the guards of core (FR-ACC-003)',
    'features/sales/sales-guarded.routes.ts',
    [guards],
  ],
  [
    'shared uses only shared',
    shared.molecules,
    [shared.arguments, shared.helpers, shared.model, shared.interfaces],
  ],
  [
    'an atom uses shared arguments, helpers and model, but no component (ADR-008)',
    shared.atoms,
    [shared.arguments, shared.helpers, shared.model, '@angular/core'],
  ],
  [
    'a molecule uses atoms (ADR-008)',
    'shared/components/molecules/password-field.component.ts',
    [shared.atoms, shared.arguments],
  ],
  [
    'a shared organism uses molecules, atoms and other organisms (ADR-008)',
    'shared/components/organisms/main-menu.component.ts',
    [shared.molecules, shared.atoms, shared.organisms],
  ],
  ['shared/model uses only shared/model', 'shared/model/quantity.model.ts', [shared.model]],
  ['core uses core and shared', 'core/config/locale.ts', [core, shared.helpers, shared.interfaces]],
  [
    'layouts use layouts, core and shared',
    layout,
    ['layouts/auth.layout.ts', core, connection, shared.atoms, shared.molecules, shared.organisms],
  ],
  [
    'the root files use core, layouts and shared',
    'app.config.ts',
    ['app.routes.ts', core, layout, shared.helpers],
  ],
  [
    'the root routes load each module lazily through its routes file',
    'app.routes.ts',
    [`lazy:${sales.routes}`, `lazy:${stock.routes}`],
  ],
  [
    'the test of a module routes file uses its routes, its pages and packages',
    'features/sales/sales.routes.spec.ts',
    [sales.routes, sales.pages, '@angular/router', '@angular/core/testing'],
  ],
  [
    'a test uses any layer of its own module',
    'features/sales/pages/sale-list/presenters/sale-list.presenter.spec.ts',
    [sales.presenters, sales.interfaces, sales.services, sales.dto],
  ],
  [
    'the shared model of a module uses itself and shared/model',
    'features/sales/shared/model/sale-kind.model.ts',
    [salesShared.model, shared.model],
  ],
  [
    'the shared contracts of a module use its shared model',
    salesShared.dto,
    [salesShared.interfaces, salesShared.model, shared.model, shared.interfaces],
  ],
  [
    'the shared services of a module use its shared contracts, mappers, model and core',
    salesShared.services,
    [salesShared.interfaces, salesShared.mappers, salesShared.dto, salesShared.model, core],
  ],
  [
    'the shared organisms of a module use its shared arguments and the shared components',
    salesShared.components,
    [salesShared.arguments, salesShared.model, shared.atoms, shared.molecules],
  ],
  [
    'a use case of a page uses the shared contract and model of its module',
    'features/sales/pages/sale-list/use-cases/void-sale/void-sale.use-case.ts',
    [salesShared.interfaces, salesShared.model, sales.model],
  ],
  [
    'a service of a page uses the shared model and mappers of its module',
    'features/sales/pages/sale-list/services/sale-totals-http.service.ts',
    [salesShared.model, salesShared.mappers, sales.interfaces],
  ],
  [
    'a page uses the shared organisms, arguments and model of its module',
    'features/sales/pages/sale-list/sale-summary.page.ts',
    [sales.presenters, salesShared.components, salesShared.arguments, salesShared.model],
  ],
  [
    'config uses the shared services and contracts and the use cases of every page',
    'features/sales/config/sales-all.config.ts',
    [salesShared.interfaces, salesShared.services, sales.useCases, saleDetail.useCases],
  ],
  [
    'module routes use every page of the module',
    'features/sales/sales-all.routes.ts',
    [sales.pages, saleDetail.page, sales.config],
  ],
  [
    'another page of the module uses its own layers and the shared folder',
    saleDetail.page,
    [saleDetail.presenters, saleDetail.model, salesShared.components],
  ],
];

const rejected: [string, string, string[], string[]][] = [
  [
    'a view imports a use case',
    'features/sales/pages/sale-list/interfaces/sale-edit.view.ts',
    [sales.useCases],
    ['boundaries/dependencies'],
  ],
  [
    'a view imports a service contract',
    'features/sales/pages/sale-list/interfaces/sale-copy.view.ts',
    [sales.interfaces],
    ['boundaries/dependencies'],
  ],
  [
    'a presenter imports the view of another page',
    'features/sales/pages/sale-list/presenters/sale-copy.presenter.ts',
    ['features/sales/pages/sale-detail/interfaces/sale-detail.view.ts'],
    ['boundaries/dependencies'],
  ],
  [
    'a module imports the model of another module',
    'features/sales/pages/sale-list/model/sale-stock.model.ts',
    [stock.model],
    ['boundaries/dependencies'],
  ],
  [
    'a use case imports the contract of another module',
    'features/sales/pages/sale-list/use-cases/check-stock.use-case.ts',
    [stock.interfaces],
    ['boundaries/dependencies'],
  ],
  [
    'a module imports the routes of another module',
    'features/sales/sales-extra.routes.ts',
    [stock.routes],
    ['boundaries/dependencies'],
  ],
  [
    'a module loads another module lazily',
    'features/sales/config/sales-extra.config.ts',
    [`lazy:${stock.routes}`],
    ['boundaries/dependencies'],
  ],
  [
    'a module re-exports the model of another module',
    'features/sales/pages/sale-list/model/sale-export.model.ts',
    [`export:${stock.model}`],
    ['boundaries/dependencies'],
  ],
  [
    'a presenter imports a service',
    'features/sales/pages/sale-list/presenters/sale-form.presenter.ts',
    [sales.services],
    ['boundaries/dependencies'],
  ],
  [
    'a presenter imports a contract',
    'features/sales/pages/sale-list/presenters/sale-edit.presenter.ts',
    [sales.interfaces],
    ['boundaries/dependencies'],
  ],
  [
    'a use case imports a service',
    'features/sales/pages/sale-list/use-cases/list-sales.use-case.ts',
    [sales.services],
    ['boundaries/dependencies'],
  ],
  [
    'a component imports a use case',
    'features/sales/pages/sale-list/components/organisms/sale-row/sale-row.component.ts',
    [sales.useCases],
    ['boundaries/dependencies'],
  ],
  [
    'a component imports a presenter',
    'features/sales/pages/sale-list/components/organisms/sale-total/sale-total.component.ts',
    [sales.presenters],
    ['boundaries/dependencies'],
  ],
  [
    'a page imports a use case',
    'features/sales/pages/sale-list/sale-detail.page.ts',
    [sales.useCases],
    ['boundaries/dependencies'],
  ],
  [
    'a model imports a contract',
    'features/sales/pages/sale-list/model/sale-total.model.ts',
    [sales.interfaces],
    ['boundaries/dependencies'],
  ],
  [
    'a mapper imports a service',
    'features/sales/pages/sale-list/mappers/sale-line.mapper.ts',
    [sales.services],
    ['boundaries/dependencies'],
  ],
  [
    'a service imports a use case',
    'features/sales/pages/sale-list/services/sale-lines-http.service.ts',
    [sales.useCases],
    ['boundaries/dependencies'],
  ],
  [
    'arguments import a component',
    'features/sales/pages/sale-list/arguments/sale-row.args.ts',
    [sales.components],
    ['boundaries/dependencies'],
  ],
  [
    'config imports a page',
    'features/sales/config/sales-pages.config.ts',
    [sales.pages],
    ['boundaries/dependencies'],
  ],
  [
    'module routes import a use case',
    'features/sales/sales-admin.routes.ts',
    [sales.useCases],
    ['boundaries/dependencies'],
  ],
  [
    'module routes import core outside the guards (FR-ACC-003)',
    'features/sales/sales-core.routes.ts',
    [core],
    ['boundaries/dependencies'],
  ],
  [
    'a page imports the guards of core',
    'features/sales/pages/sale-list/sale-guarded.page.ts',
    [guards],
    ['boundaries/dependencies'],
  ],
  [
    'a page imports core outside the connection status',
    'features/sales/pages/sale-list/sale-edit.page.ts',
    [core],
    ['boundaries/dependencies'],
  ],
  [
    'a presenter imports the connection status',
    'features/sales/pages/sale-list/presenters/sale-total.presenter.ts',
    [connection],
    ['boundaries/dependencies'],
  ],
  [
    'a component imports the connection status',
    'features/sales/pages/sale-list/components/organisms/sale-save/sale-save.component.ts',
    [connection],
    ['boundaries/dependencies'],
  ],
  [
    'shared imports the connection status',
    'shared/components/atoms/save-button.component.ts',
    [connection],
    ['boundaries/dependencies'],
  ],
  [
    'a presenter imports the values of the environment',
    'features/sales/pages/sale-list/presenters/sale-header/sale-header.presenter.ts',
    [appEnvironment],
    ['boundaries/dependencies'],
  ],
  [
    'a component imports the values of the environment',
    'features/sales/pages/sale-list/components/organisms/sale-header/sale-header.component.ts',
    [appEnvironment],
    ['boundaries/dependencies'],
  ],
  [
    'a use case imports core',
    'features/sales/pages/sale-list/use-cases/cancel-sale.use-case.ts',
    [core],
    ['boundaries/dependencies'],
  ],
  [
    'a model imports Angular',
    'features/sales/pages/sale-list/model/sale-state.model.ts',
    ['@angular/core'],
    ['boundaries/dependencies'],
  ],
  [
    'a model imports rxjs',
    'features/sales/pages/sale-list/model/sale-stream.model.ts',
    ['rxjs'],
    ['boundaries/dependencies'],
  ],
  [
    'shared/model imports Angular',
    'shared/model/percentage.model.ts',
    ['@angular/core'],
    ['boundaries/dependencies'],
  ],
  [
    'shared/model imports a shared helper',
    'shared/model/rate.model.ts',
    [shared.helpers],
    ['boundaries/dependencies'],
  ],
  [
    'shared imports a module',
    'shared/components/molecules/sale-badge.component.ts',
    [sales.model],
    ['boundaries/dependencies'],
  ],
  [
    'shared imports core',
    'shared/helpers/read-locale.helper.ts',
    [core],
    ['boundaries/dependencies'],
  ],
  [
    'shared imports a layout',
    'shared/components/organisms/frame.component.ts',
    [layout],
    ['boundaries/dependencies'],
  ],
  [
    'core imports a module',
    'core/guards/sales.guard.ts',
    [sales.useCases],
    ['boundaries/dependencies'],
  ],
  ['core imports a layout', 'core/config/menu.ts', [layout], ['boundaries/dependencies']],
  [
    'a layout imports a module',
    'layouts/sales.layout.ts',
    [sales.pages],
    ['boundaries/dependencies'],
  ],
  [
    'a root file imports a module statically',
    'app-menu.ts',
    [sales.routes],
    ['boundaries/dependencies'],
  ],
  [
    'the root routes import a module routes file statically',
    'app-static.routes.ts',
    [sales.routes, `lazy:${sales.routes}`],
    ['boundaries/dependencies'],
  ],
  [
    'the root routes load a module page instead of its routes file',
    'app-pages.routes.ts',
    [`lazy:${sales.pages}`],
    ['boundaries/dependencies'],
  ],
  [
    'an atom uses a molecule (ADR-008)',
    'shared/components/atoms/icon-button.component.ts',
    [shared.molecules],
    ['boundaries/dependencies'],
  ],
  [
    'a molecule uses an organism (ADR-008)',
    'shared/components/molecules/search-field.component.ts',
    [shared.organisms],
    ['boundaries/dependencies'],
  ],
  [
    'a shared helper uses a component (ADR-008)',
    'shared/helpers/render-cop.helper.ts',
    [shared.atoms],
    ['boundaries/dependencies'],
  ],
  [
    'shared arguments use a component (ADR-008)',
    'shared/arguments/form-field.args.ts',
    [shared.molecules],
    ['boundaries/dependencies'],
  ],
  [
    'a test imports another module',
    'features/sales/pages/sale-list/use-cases/register-sale.use-case.spec.ts',
    [sales.useCases, stock.useCases],
    ['boundaries/dependencies'],
  ],
  [
    'a root test imports a module',
    'app-menu.spec.ts',
    ['app.config.ts', sales.routes],
    ['boundaries/dependencies'],
  ],
  [
    'a file imports a local file outside every layer',
    'core/config/environment.ts',
    ['src/environments/environment.ts'],
    ['boundaries/no-unknown-dependencies'],
  ],
  [
    'a page uses the presenter of another page of its module',
    'features/sales/pages/sale-list/sale-print.page.ts',
    [saleDetail.presenters],
    ['boundaries/dependencies'],
  ],
  [
    'a use case uses the contract of another page of its module',
    'features/sales/pages/sale-list/use-cases/print-sale/print-sale.use-case.ts',
    [saleDetail.interfaces],
    ['boundaries/dependencies'],
  ],
  [
    'a model uses the model of another page of its module',
    'features/sales/pages/sale-list/model/sale-copy.model.ts',
    [saleDetail.model],
    ['boundaries/dependencies'],
  ],
  [
    'the shared folder of a module uses one of its pages',
    'features/sales/shared/model/sale-origin.model.ts',
    [sales.model],
    ['boundaries/dependencies'],
  ],
  [
    'a shared service of a module uses a use case',
    'features/sales/shared/services/sale-notes-http.service.ts',
    [sales.useCases],
    ['boundaries/dependencies'],
  ],
  [
    'a page uses the shared folder of another module',
    'features/sales/pages/sale-list/model/sale-stock-unit.model.ts',
    [stockShared.model],
    ['boundaries/dependencies'],
  ],
  [
    'the shared folder of a module uses the shared folder of another module',
    'features/sales/shared/model/sale-unit.model.ts',
    [stockShared.model],
    ['boundaries/dependencies'],
  ],
  [
    'shared imports the shared folder of a module',
    'shared/model/unit.model.ts',
    [salesShared.model],
    ['boundaries/dependencies'],
  ],
];

for (const [, path, imports] of [...accepted, ...rejected]) {
  sampleFiles.set(path, imports);
}

describe('NFR-MNT-002 dependency rules between modules and layers (ADR-001)', () => {
  beforeAll(() => {
    sampleRoot = writeSample();
  });

  afterAll(() => {
    rmSync(sampleRoot, { recursive: true, force: true });
  });

  it('NFR-MNT-002 declares each sample file once, so no case hides another', () => {
    expect(sampleFiles.size).toBe(accepted.length + rejected.length);
  });

  it.each(accepted)('NFR-MNT-002 accepts: %s', async (description, path) => {
    expect(await boundaryProblems(path)).toEqual([]);
  });

  it.each(rejected)('NFR-MNT-002 rejects: %s', async (description, path, imports, expected) => {
    expect(await boundaryProblems(path)).toEqual(expected);
  });

  it('NFR-MNT-002 checks the files of the project from its own folder, whatever the working folder', () => {
    const settings = projectConfig.find(
      (config) => config.settings?.['boundaries/root-path'],
    )?.settings;

    expect(settings?.['boundaries/root-path']).toBe(join(__dirname, '..', '..', '..'));
  });
});
