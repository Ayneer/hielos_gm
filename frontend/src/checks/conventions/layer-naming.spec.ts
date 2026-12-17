import { join } from 'node:path';
import { deserialize, serialize } from 'node:v8';
import { ESLint, Linter, Rule } from 'eslint';
import { parser } from 'typescript-eslint';

// ESLint clones rule options with structuredClone, which the jsdom test environment lacks.
globalThis.structuredClone ??= (value) => deserialize(serialize(value));

const projectRoot = join(__dirname, '..', '..', '..');
const layerNaming = require('../../../eslint-rules/layer-naming.js') as Rule.RuleModule;
const projectConfig = require('../../../eslint.config.js') as Linter.Config[];

const sampleTable = {
  layers: [
    { folder: 'features/*/use-cases', file: '*.use-case.ts', classSuffix: 'UseCase' },
    { folder: 'features/*/interfaces', file: '*.service.interface.ts', classSuffix: 'Service' },
    { folder: 'features/*/interfaces', file: '*.dto.ts', typeSuffix: 'Dto' },
    {
      folder: 'features/*/config',
      file: '{module}.config.ts',
      exportedFunction: 'provide{Module}Feature',
    },
    { folder: 'features/*/model', file: '*.model.ts' },
    { folder: 'features/*/pages', file: '*.page.ts', classSuffix: 'Page', ownFolder: true },
  ],
  closedFolders: [
    { folder: '', folders: ['features'], files: ['app.ts'] },
    {
      folder: 'features/*',
      folders: ['use-cases', 'interfaces', 'config', 'model', 'pages'],
      files: ['{module}.routes.ts'],
    },
  ],
};

async function lint(config: Linter.Config[], code: string, filePath: string): Promise<string[]> {
  const eslint = new ESLint({ cwd: projectRoot, overrideConfigFile: true, overrideConfig: config });
  const [result] = await eslint.lintText(code, { filePath });
  return result.messages.map((message) => message.messageId ?? message.message);
}

function ruleConfig(options?: object): Linter.Config[] {
  return [
    {
      files: ['**/*.ts'],
      languageOptions: { parser },
      plugins: { local: { rules: { 'layer-naming': layerNaming } } },
      rules: { 'local/layer-naming': options ? ['error', options] : 'error' },
    },
  ];
}

function inApp(relativePath: string): string {
  return join(projectRoot, 'src', 'app', relativePath);
}

function lintWithSample(code: string, relativePath: string): Promise<string[]> {
  return lint(ruleConfig(sampleTable), code, inApp(relativePath));
}

function lintWithProject(code: string, relativePath: string): Promise<string[]> {
  return lint(projectConfig, code, inApp(relativePath));
}

describe('NFR-MNT-001 layer naming rule driven by a folder table', () => {
  it('NFR-MNT-001 accepts folders, files and declarations that follow the table', async () => {
    const files: [string, string][] = [
      ['app.ts', 'export class App {}'],
      ['features/sales/sales.routes.ts', 'export const salesRoutes = [];'],
      ['features/sales/sales.routes.spec.ts', 'export const checked = true;'],
      ['features/sales/model/sale.model.ts', 'export class Sale {}\nexport type SaleId = string;'],
      ['features/sales/use-cases/register-sale.use-case.ts', 'export class RegisterSaleUseCase {}'],
      [
        'features/sales/use-cases/nested/list-sales.use-case.ts',
        'export class ListSalesUseCase {}',
      ],
      [
        'features/sales/use-cases/register-sale.use-case.ts',
        'export interface RegisterSaleInput { total: number }\nexport function totalOf(): number { return 1; }',
      ],
      ['features/sales/use-cases/register-sale.use-case.spec.ts', 'class FakeSalesService {}'],
      [
        'features/sales/interfaces/sales.service.interface.ts',
        'export abstract class SalesService {}',
      ],
      [
        'features/sales/interfaces/sale-response.dto.ts',
        'export interface SaleResponseDto { id: string }\nexport type SaleListDto = SaleResponseDto[];',
      ],
      [
        'features/cash-register/config/cash-register.config.ts',
        'export function provideCashRegisterFeature() { return []; }',
      ],
    ];

    for (const [path, code] of files) {
      expect({ path, messages: await lintWithSample(code, path) }).toEqual({ path, messages: [] });
    }
  });

  it('NFR-MNT-001 rejects a file name that the table does not list for its folder', async () => {
    const messages = await lintWithSample(
      'export class RegisterSaleUseCase {}',
      'features/sales/use-cases/register-sale.ts',
    );

    expect(messages).toEqual(['fileName']);
  });

  it('NFR-MNT-001 rejects a class without the suffix of its folder', async () => {
    const messages = await lintWithSample(
      'export class RegisterSale {}',
      'features/sales/use-cases/register-sale.use-case.ts',
    );

    expect(messages).toEqual(['nameSuffix']);
  });

  it('NFR-MNT-001 rejects an anonymous class where a suffix is required', async () => {
    const messages = await lintWithSample(
      'export default class {}',
      'features/sales/use-cases/register-sale.use-case.ts',
    );

    expect(messages).toEqual(['nameSuffix']);
  });

  it('NFR-MNT-001 rejects interfaces and type aliases without the suffix of their file', async () => {
    const messages = await lintWithSample(
      'export interface SaleResponse { id: string }\nexport type SaleList = SaleResponse[];',
      'features/sales/interfaces/sale-response.dto.ts',
    );

    expect(messages).toEqual(['nameSuffix', 'nameSuffix']);
  });

  it('NFR-MNT-001 checks the file name of a test but not the names of its test doubles', async () => {
    const messages = await lintWithSample(
      'class FakeSalesApi {}',
      'features/sales/use-cases/register-sale.spec.ts',
    );

    expect(messages).toEqual(['fileName']);
  });

  it('NFR-MNT-001 requires the configuration file to carry the module name', async () => {
    const messages = await lintWithSample(
      'export function provideSalesFeature() { return []; }',
      'features/sales/config/feature.config.ts',
    );

    expect(messages).toEqual(['fileName']);
  });

  it('NFR-MNT-001 rejects a misnamed provide function in the configuration', async () => {
    const code = [
      'export function provideSales() { return []; }',
      'export function provideVentasFeature() { return []; }',
      'function provideSalesFeature() { return []; }',
      'export default function () { return []; }',
    ].join('\n');

    const messages = await lintWithSample(code, 'features/sales/config/sales.config.ts');

    expect(messages).toEqual(['functionName', 'functionName', 'functionName']);
  });

  it('NFR-MNT-001 rejects a layer folder written in Spanish', async () => {
    const messages = await lintWithSample(
      'export class RegisterSaleUseCase {}',
      'features/sales/casos-de-uso/register-sale.use-case.ts',
    );

    expect(messages).toEqual(['unknownFolder']);
  });

  it('NFR-MNT-001 rejects a folder that the table does not list', async () => {
    expect(
      await lintWithSample('export const round = 1;', 'features/sales/helpers/round.ts'),
    ).toEqual(['unknownFolder']);
    expect(await lintWithSample('export const round = 1;', 'utils/round.ts')).toEqual([
      'unknownFolder',
    ]);
  });

  it('NFR-MNT-001 rejects a file that the table does not list at a closed folder', async () => {
    expect(await lintWithSample('export const sales = [];', 'features/sales/sales.ts')).toEqual([
      'unexpectedFile',
    ]);
    expect(await lintWithSample('export const menu = [];', 'main-menu.ts')).toEqual([
      'unexpectedFile',
    ]);
  });

  it('REFACTOR-frontend-page-folders accepts any child folder where the table says *, but no loose file', async () => {
    const table = {
      closedFolders: [{ folder: 'features/*/pages', folders: ['*'], files: [] }],
    };
    const lintPages = (path: string) =>
      lint(ruleConfig(table), 'export const page = 1;', inApp(path));

    expect(await lintPages('features/sales/pages/sale-list/sale-list.page.ts')).toEqual([]);
    expect(await lintPages('features/sales/pages/any-name/x.ts')).toEqual([]);
    expect(await lintPages('features/sales/pages/sale-list.page.ts')).toEqual(['unexpectedFile']);
  });

  it('NFR-MNT-001 accepts a file in its own folder, with its test beside it', async () => {
    for (const path of [
      'features/sales/pages/sale-list/sale-list.page.ts',
      'features/sales/pages/sale-list/sale-list.page.spec.ts',
    ]) {
      expect(await lintWithSample('export class SaleListPage {}', path)).toEqual([]);
    }
  });

  it('NFR-MNT-001 rejects a file loose in its layer or in a folder with another name', async () => {
    expect(
      await lintWithSample(
        'export class SaleListPage {}',
        'features/sales/pages/sale-list.page.ts',
      ),
    ).toEqual(['ownFolder']);
    expect(
      await lintWithSample(
        'export class SaleListPage {}',
        'features/sales/pages/sales/sale-list.page.ts',
      ),
    ).toEqual(['ownFolder']);
    expect(
      await lintWithSample('const checked = true;', 'features/sales/pages/sale-list.page.spec.ts'),
    ).toEqual(['ownFolder']);
  });

  it('NFR-MNT-001 ignores files outside the source root', async () => {
    const messages = await lint(
      ruleConfig(sampleTable),
      'export class RegisterSale {}',
      join(projectRoot, 'other', 'features', 'sales', 'casos-de-uso', 'register-sale.ts'),
    );

    expect(messages).toEqual([]);
  });

  it('NFR-MNT-001 reads paths with forward slashes as well as Windows separators', async () => {
    const root = projectRoot.replace(/\\/g, '/');
    const posixPath = `${root}/src/app/features/sales/use-cases/register-sale.ts`;

    expect(await lint(ruleConfig(sampleTable), 'export class RegisterSale {}', posixPath)).toEqual([
      'fileName',
    ]);
  });

  it('NFR-MNT-001 checks nothing when no table is given', async () => {
    const messages = await lint(
      ruleConfig(),
      'export class RegisterSale {}',
      inApp('features/sales/casos-de-uso/register-sale.ts'),
    );

    expect(messages).toEqual([]);
  });
});

const projectAccepts: [string, string][] = [
  ['app.ts', 'export class App {}\n'],
  ['app.config.ts', 'export const appConfig = {};\n'],
  ['app.routes.ts', 'export const routes = [];\n'],
  ['core/interceptors/error.interceptor.ts', 'export const errorInterceptor = 1;\n'],
  ['layouts/main/main.layout.ts', 'export class MainLayout {}\n'],
  [
    'shared/components/atoms/money-input/money-input.component.ts',
    'export class MoneyInputComponent {}\n',
  ],
  [
    'shared/components/molecules/form-field/form-field.component.ts',
    'export class FormFieldComponent {}\n',
  ],
  [
    'shared/components/organisms/data-table/data-table.component.ts',
    'export class DataTableComponent {}\n',
  ],
  [
    'shared/arguments/money-input.args.ts',
    'export interface MoneyInputArgs {\n  value: number;\n}\n',
  ],
  [
    'shared/helpers/format-cop.helper.ts',
    'export function formatCop(value: number): string {\n  return String(value);\n}\n',
  ],
  ['shared/interfaces/api-error.dto.ts', 'export interface ApiErrorDto {\n  code: string;\n}\n'],
  ['shared/interfaces/clock.service.interface.ts', 'export abstract class ClockService {}\n'],
  ['shared/model/money.model.ts', 'export class Money {\n  amount = 0;\n}\n'],
  ['shared/pipes/cop.pipe.ts', 'export class CopPipe {}\n'],
  ['shared/directives/autofocus.directive.ts', 'export class AutofocusDirective {}\n'],
  ['features/sales/sales.routes.ts', 'export const salesRoutes = [];\n'],
  [
    'features/sales/config/sales.config.ts',
    'export function provideSalesFeature() {\n  return [];\n}\n',
  ],
  // Each page is the root folder of its use case, with its own layers.
  ['features/sales/pages/sale-list/sale-list.page.ts', 'export class SaleListPage {}\n'],
  ['features/sales/pages/sale-list/model/sale.model.ts', "export class Sale {\n  id = '';\n}\n"],
  [
    'features/sales/pages/sale-list/interfaces/sales.service.interface.ts',
    'export abstract class SalesService {}\n',
  ],
  [
    'features/sales/pages/sale-list/interfaces/requests/list-sales-request.dto.ts',
    'export interface ListSalesRequestDto {\n  date: string;\n}\n',
  ],
  [
    'features/sales/pages/sale-list/interfaces/responses/sale-response.dto.ts',
    'export interface SaleResponseDto {\n  id: string;\n}\n',
  ],
  ['features/sales/pages/sale-list/mappers/sale.mapper.ts', 'export class SaleMapper {}\n'],
  [
    'features/sales/pages/sale-list/services/sales-http.service.ts',
    'export class SalesHttpService {}\n',
  ],
  [
    'features/sales/pages/sale-list/use-cases/list-sales/list-sales.use-case.ts',
    'export class ListSalesUseCase {}\n',
  ],
  [
    'features/sales/pages/sale-list/presenters/sale-list/sale-list.presenter.ts',
    'export class SaleListPresenter {}\n',
  ],
  // The view that the page implements is a contract, so it lives in interfaces.
  [
    'features/sales/pages/sale-list/interfaces/sale-list.view.ts',
    'export interface SaleListView {\n  showSales(): void;\n}\n',
  ],
  [
    'features/sales/pages/sale-list/components/organisms/sale-card/sale-card.component.ts',
    'export class SaleCardComponent {}\n',
  ],
  [
    'features/sales/pages/sale-list/arguments/sale-card.args.ts',
    'export interface SaleCardArgs {\n  total: number;\n}\n',
  ],
  // What two or more pages of the module use lives in its shared folder.
  [
    'features/sales/shared/model/sale-status.model.ts',
    "export enum SaleStatus {\n  PAID = 'PAID',\n}\n",
  ],
  [
    'features/sales/shared/interfaces/sales.service.interface.ts',
    'export abstract class SalesService {}\n',
  ],
  [
    'features/sales/shared/interfaces/requests/register-sale-request.dto.ts',
    'export interface RegisterSaleRequestDto {\n  total: string;\n}\n',
  ],
  [
    'features/sales/shared/interfaces/responses/sale-response.dto.ts',
    'export interface SaleResponseDto {\n  id: string;\n}\n',
  ],
  ['features/sales/shared/mappers/sale.mapper.ts', 'export class SaleMapper {}\n'],
  ['features/sales/shared/services/sales-http.service.ts', 'export class SalesHttpService {}\n'],
  [
    'features/sales/shared/components/organisms/sale-total/sale-total.component.ts',
    'export class SaleTotalComponent {}\n',
  ],
  [
    'features/sales/shared/arguments/sale-total.args.ts',
    'export interface SaleTotalArgs {\n  total: number;\n}\n',
  ],
];

const projectRejects: [string, string, string[]][] = [
  ['main-menu.ts', 'export const menu = [];\n', ['unexpectedFile']],
  ['helpers/round.ts', 'export const round = 1;\n', ['unknownFolder']],
  ['layouts/main/main.ts', 'export class MainLayout {}\n', ['fileName']],
  ['layouts/main/main.layout.ts', 'export class MainLayoutComponent {}\n', ['nameSuffix']],
  ['shared/money.ts', 'export const money = 1;\n', ['unexpectedFile']],
  ['shared/utils/round.ts', 'export const round = 1;\n', ['unknownFolder']],
  [
    'shared/components/atoms/money-input/money-input.ts',
    'export class MoneyInputComponent {}\n',
    ['fileName'],
  ],
  [
    'shared/components/atoms/money-input/money-input.component.ts',
    'export class MoneyInput {}\n',
    ['nameSuffix'],
  ],
  // ADR-008: shared components live in a folder per level of atomic design.
  ['layouts/main.layout.ts', 'export class MainLayout {}\n', ['ownFolder']],
  [
    'shared/components/atoms/money-input.component.ts',
    'export class MoneyInputComponent {}\n',
    ['ownFolder'],
  ],
  [
    'shared/components/money-input/money-input.component.ts',
    'export class MoneyInputComponent {}\n',
    ['unknownFolder'],
  ],
  [
    'shared/components/widgets/money-input/money-input.component.ts',
    'export class MoneyInputComponent {}\n',
    ['unknownFolder'],
  ],
  [
    'shared/arguments/money-input.ts',
    'export interface MoneyInputArgs {\n  value: number;\n}\n',
    ['fileName'],
  ],
  [
    'shared/arguments/money-input.args.ts',
    'export interface MoneyInputProps {\n  value: number;\n}\n',
    ['nameSuffix'],
  ],
  ['shared/helpers/format-cop.ts', 'export const formatCop = 1;\n', ['fileName']],
  [
    'shared/interfaces/api-error.ts',
    'export interface ApiErrorDto {\n  code: string;\n}\n',
    ['fileName'],
  ],
  [
    'shared/interfaces/api-error.dto.ts',
    'export interface ApiError {\n  code: string;\n}\n',
    ['nameSuffix'],
  ],
  ['shared/model/money.ts', 'export interface Money {\n  amount: number;\n}\n', ['fileName']],
  ['features/sales/sales.ts', 'export const sales = [];\n', ['unexpectedFile']],
  // A module keeps only its routes, its configuration, its shared folder and its pages.
  ['features/sales/model/sale.model.ts', "export class Sale {\n  id = '';\n}\n", ['unknownFolder']],
  [
    'features/sales/use-cases/register-sale.use-case.ts',
    'export class RegisterSaleUseCase {}\n',
    ['unknownFolder'],
  ],
  [
    'features/sales/casos-de-uso/register-sale.use-case.ts',
    'export class RegisterSaleUseCase {}\n',
    ['unknownFolder'],
  ],
  ['features/sales/paginas/sale-list.page.ts', 'export class SaleListPage {}\n', ['unknownFolder']],
  // Each page lives in its own folder under pages.
  ['features/sales/pages/sale-list.page.ts', 'export class SaleListPage {}\n', ['unexpectedFile']],
  ['features/sales/pages/sales/sale-list.page.ts', 'export class SaleListPage {}\n', ['ownFolder']],
  [
    'features/sales/pages/sale-list/sale-list.ts',
    'export const saleList = 1;\n',
    ['unexpectedFile', 'fileName'],
  ],
  [
    'features/sales/pages/sale-list/helpers/round.ts',
    'export const round = 1;\n',
    ['unknownFolder', 'fileName'],
  ],
  [
    'features/sales/pages/sale-list/pages/detail/detail.page.ts',
    'export class DetailPage {}\n',
    ['unknownFolder'],
  ],
  [
    'features/sales/pages/sale-list/sale-list.page.ts',
    'export class SaleListComponent {}\n',
    ['nameSuffix'],
  ],
  // The shared folder of a module has no pages, presenters nor use cases.
  ['features/sales/shared/sales.ts', 'export const sales = 1;\n', ['unexpectedFile']],
  [
    'features/sales/shared/use-cases/register-sale/register-sale.use-case.ts',
    'export class RegisterSaleUseCase {}\n',
    ['unknownFolder'],
  ],
  [
    'features/sales/shared/presenters/sale-list/sale-list.presenter.ts',
    'export class SaleListPresenter {}\n',
    ['unknownFolder'],
  ],
  [
    'features/sales/shared/model/sale.ts',
    'export interface Sale {\n  id: string;\n}\n',
    ['fileName'],
  ],
  [
    'features/sales/shared/services/sales-http.service.ts',
    'export class SalesService {}\n',
    ['nameSuffix'],
  ],
  [
    'features/sales/pages/sale-list/model/sale.ts',
    'export interface Sale {\n  id: string;\n}\n',
    ['fileName'],
  ],
  // The contract of a service at the root of interfaces; requests and responses in their folders.
  [
    'features/sales/pages/sale-list/interfaces/sales-service.ts',
    'export abstract class SalesService {}\n',
    ['fileName'],
  ],
  [
    'features/sales/pages/sale-list/interfaces/sales.service.interface.ts',
    'export abstract class SalesContract {}\n',
    ['nameSuffix'],
  ],
  [
    'features/sales/pages/sale-list/interfaces/sale-response.dto.ts',
    'export interface SaleResponseDto {\n  id: string;\n}\n',
    ['fileName'],
  ],
  [
    'features/sales/shared/interfaces/register-sale-request.dto.ts',
    'export interface RegisterSaleRequestDto {\n  total: string;\n}\n',
    ['fileName'],
  ],
  [
    'features/sales/pages/sale-list/interfaces/requests/sale-response.dto.ts',
    'export interface SaleResponseDto {\n  id: string;\n}\n',
    ['fileName'],
  ],
  [
    'features/sales/pages/sale-list/interfaces/responses/list-sales-request.dto.ts',
    'export interface ListSalesRequestDto {\n  date: string;\n}\n',
    ['fileName'],
  ],
  [
    'features/sales/pages/sale-list/interfaces/requests/list-sales-request.dto.ts',
    'export interface ListSalesRequest {\n  date: string;\n}\n',
    ['nameSuffix'],
  ],
  [
    'features/sales/pages/sale-list/interfaces/responses/sale-response.dto.ts',
    'export interface SaleResponse {\n  id: string;\n}\n',
    ['nameSuffix'],
  ],
  [
    'features/sales/pages/sale-list/interfaces/errors/sale-error.dto.ts',
    'export interface SaleErrorDto {\n  code: string;\n}\n',
    ['unknownFolder', 'fileName'],
  ],
  [
    'features/sales/pages/sale-list/mappers/sale-mapper.ts',
    'export class SaleMapper {}\n',
    ['fileName'],
  ],
  [
    'features/sales/pages/sale-list/mappers/sale.mapper.ts',
    'export class SaleConverter {}\n',
    ['nameSuffix'],
  ],
  [
    'features/sales/pages/sale-list/services/sales-api.service.ts',
    'export class SalesApiService {}\n',
    ['fileName'],
  ],
  [
    'features/sales/pages/sale-list/services/sales-http.service.ts',
    'export class SalesService {}\n',
    ['nameSuffix'],
  ],
  // Each use case lives in its own folder.
  [
    'features/sales/pages/sale-list/use-cases/list-sales.use-case.ts',
    'export class ListSalesUseCase {}\n',
    ['ownFolder'],
  ],
  [
    'features/sales/pages/sale-list/use-cases/list-sales/list-sales.ts',
    'export class ListSalesUseCase {}\n',
    ['fileName'],
  ],
  [
    'features/sales/pages/sale-list/use-cases/list-sales/list-sales.use-case.ts',
    'export class ListSales {}\n',
    ['nameSuffix'],
  ],
  [
    'features/sales/pages/sale-list/interfaces/sale-list.view.ts',
    'export interface SaleListScreen {\n  showSales(): void;\n}\n',
    ['nameSuffix'],
  ],
  [
    'features/sales/pages/sale-list/presenters/sale-list/sale-list.view.ts',
    'export interface SaleListView {\n  showSales(): void;\n}\n',
    ['fileName'],
  ],
  [
    'features/sales/shared/interfaces/sale-list.view.ts',
    'export interface SaleListView {\n  showSales(): void;\n}\n',
    ['fileName'],
  ],
  [
    'features/sales/pages/sale-list/presenters/sale-list.presenter.ts',
    'export class SaleListPresenter {}\n',
    ['ownFolder'],
  ],
  [
    'features/sales/pages/sale-list/presenters/sale-list/sale-list.component.ts',
    'export class SaleListPresenter {}\n',
    ['fileName'],
  ],
  [
    'features/sales/pages/sale-list/presenters/sale-list/sale-list.presenter.ts',
    'export class SaleList {}\n',
    ['nameSuffix'],
  ],
  [
    'features/sales/pages/sale-list/components/organisms/sale-card.component.ts',
    'export class SaleCardComponent {}\n',
    ['ownFolder'],
  ],
  [
    'features/sales/pages/sale-list/components/organisms/sale-card/sale-card.ts',
    'export class SaleCardComponent {}\n',
    ['fileName'],
  ],
  [
    'features/sales/pages/sale-list/components/organisms/sale-card/sale-card.component.ts',
    'export class SaleCard {}\n',
    ['nameSuffix'],
  ],
  // ADR-008: a module keeps only organisms; atoms and molecules are shared.
  [
    'features/sales/pages/sale-list/components/sale-card/sale-card.component.ts',
    'export class SaleCardComponent {}\n',
    ['unknownFolder'],
  ],
  [
    'features/sales/shared/components/molecules/sale-total/sale-total.component.ts',
    'export class SaleTotalComponent {}\n',
    ['unknownFolder'],
  ],
  [
    'features/sales/pages/sale-list/arguments/sale-card.ts',
    'export interface SaleCardArgs {\n  total: number;\n}\n',
    ['fileName'],
  ],
  [
    'features/sales/pages/sale-list/arguments/sale-card.args.ts',
    'export interface SaleCardInputs {\n  total: number;\n}\n',
    ['nameSuffix'],
  ],
  [
    'features/sales/config/feature.config.ts',
    'export function provideSalesFeature() {\n  return [];\n}\n',
    ['fileName'],
  ],
  [
    'features/sales/config/sales.config.ts',
    'export function provideSales() {\n  return [];\n}\n',
    ['functionName'],
  ],
];

describe('NFR-MNT-001 layer naming in the project configuration (ADR-001, section 2)', () => {
  it.each(projectAccepts)('NFR-MNT-001 accepts %s', async (path, code) => {
    expect(await lintWithProject(code, path)).toEqual([]);
  });

  it.each(projectRejects)('NFR-MNT-001 rejects %s', async (path, code, expected) => {
    expect(await lintWithProject(code, path)).toEqual(expected);
  });
});

describe('ADR-008 templates and styles in their own files', () => {
  const inline = [
    "import { Component } from '@angular/core';",
    "@Component({ selector: 'app-sale-card', template: '<p>Venta</p>' })",
    'export class SaleCardComponent {}',
  ].join('\n');
  const path =
    'features/sales/pages/sale-list/components/organisms/sale-card/sale-card.component.ts';

  it('ADR-008 rejects a component with its template or styles inside the .ts', async () => {
    const inlineStyles = inline.replace("template: '<p>Venta</p>'", "styles: 'p { margin: 0; }'");

    expect(await lintWithProject(inline, path)).toEqual(['componentMaxInlineDeclarations']);
    expect(await lintWithProject(inlineStyles, path)).toEqual(['componentMaxInlineDeclarations']);
  });

  it('ADR-008 accepts a templateUrl, and an inline template in a test host', async () => {
    const separate = inline.replace(
      "template: '<p>Venta</p>'",
      "templateUrl: './sale-card.component.html'",
    );
    const spec = path.replace('.component.ts', '.component.spec.ts');

    expect(await lintWithProject(separate, path)).toEqual([]);
    expect(await lintWithProject(inline, spec)).toEqual([]);
  });
});
