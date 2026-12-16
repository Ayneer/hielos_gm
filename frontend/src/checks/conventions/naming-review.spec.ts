import { spawnSync } from 'node:child_process';
import { join } from 'node:path';
import { deserialize, serialize } from 'node:v8';
import { ESLint, Linter } from 'eslint';

// ESLint clones rule options with structuredClone, which the jsdom test environment lacks.
globalThis.structuredClone ??= (value) => deserialize(serialize(value));

const projectRoot = join(__dirname, '..', '..', '..');
const projectConfig = require('../../../eslint.config.js') as Linter.Config[];
const cspellBin = join(projectRoot, 'node_modules', 'cspell', 'bin.mjs');

async function lintRules(code: string, relativePath: string): Promise<(string | null)[]> {
  const eslint = new ESLint({
    cwd: projectRoot,
    overrideConfigFile: true,
    overrideConfig: projectConfig,
  });
  const [result] = await eslint.lintText(code, { filePath: join(projectRoot, relativePath) });
  return result.messages.map((message) => message.ruleId ?? message.message);
}

function unknownWords(text: string, relativePath: string): string[] {
  const result = spawnSync(
    process.execPath,
    [cspellBin, 'lint', '--no-progress', '--no-summary', '--words-only', `stdin://${relativePath}`],
    { cwd: projectRoot, input: text, encoding: 'utf8' },
  );
  if (result.error || result.stderr.trim() !== '') {
    throw new Error(`cspell could not run: ${result.error?.message ?? result.stderr}`);
  }
  return result.stdout.split(/\r?\n/).filter((word) => word !== '');
}

const englishSource = `
import { Component, signal } from '@angular/core';

export enum DeliveryStatus {
  PENDING = 'PENDING',
  PARTIALLY_DELIVERED = 'PARTIALLY_DELIVERED',
}

export const MAX_ORDER_LINES = 50;

// Builds the request headers for a new order.
export function orderHeaders(idempotencyKey: string): Record<string, string> {
  return { 'Idempotency-Key': idempotencyKey };
}

@Component({ selector: 'app-order-summary', templateUrl: './order-summary.html' })
export class OrderSummaryComponent {
  readonly totalAmount = signal(0);
}
`;

describe('NFR-MNT-001 naming and language review', () => {
  it('NFR-MNT-001 accepts English code with UPPER_CASE enum values and quoted header names', async () => {
    expect(await lintRules(englishSource, 'src/app/core/order-summary.ts')).toEqual([]);
    expect(unknownWords(englishSource, 'src/app/core/order-summary.ts')).toEqual([]);
  });

  it('NFR-MNT-001 rejects a Spanish word inside an identifier', () => {
    const words = unknownWords('export const totalVentas = 1;\n', 'src/app/core/sample.ts');

    expect(words).toContain('Ventas');
  });

  it('NFR-MNT-001 rejects an identifier with the letter ñ', async () => {
    const rules = await lintRules(
      'export const yearCount = 1;\nexport const cantidadAño = 1;\n',
      'src/app/core/sample.ts',
    );

    expect(rules).toEqual(['@typescript-eslint/naming-convention']);
  });

  it('NFR-MNT-001 rejects an identifier with an accented letter', async () => {
    const rules = await lintRules(
      'export function describe(descripción: string) { return descripción; }\n',
      'src/app/core/sample.ts',
    );

    expect(rules).toEqual(['@typescript-eslint/naming-convention']);
  });

  it('NFR-MNT-001 rejects a comment written in Spanish', () => {
    const words = unknownWords(
      '// Calcula el total de la venta\nexport const total = 1;\n',
      'src/app/core/sample.ts',
    );

    expect(words).toEqual(expect.arrayContaining(['Calcula', 'venta']));
  });

  it('NFR-MNT-001 rejects an accented Spanish word in a comment', () => {
    const words = unknownWords(
      '/* Número de pedidos */\nexport const orderCount = 1;\n',
      'src/app/core/sample.ts',
    );

    expect(words).toContain('Número');
  });

  it('NFR-MNT-001 rejects snake_case variables, functions and classes', async () => {
    const source = [
      'export const total_sales = 1;',
      'export function register_sale(): void {}',
      'export class sale_form {}',
    ].join('\n');

    const rules = await lintRules(source, 'src/app/core/sample.ts');

    expect(rules).toEqual([
      '@typescript-eslint/naming-convention',
      '@typescript-eslint/naming-convention',
      '@typescript-eslint/naming-convention',
    ]);
  });

  it('NFR-MNT-001 leaves Spanish user texts inside string literals to the template review', async () => {
    const source = "export const emptyMessage = 'No hay pedidos del día';\n";

    expect(await lintRules(source, 'src/app/core/sample.ts')).toEqual([]);
    expect(unknownWords(source, 'src/app/core/sample.ts')).toEqual([]);
  });

  it('NFR-MNT-001 rejects a component selector without the app prefix', async () => {
    const source = [
      "import { Component } from '@angular/core';",
      "@Component({ selector: 'sale-form', templateUrl: './sale-form.html' })",
      'export class SaleFormComponent {}',
    ].join('\n');

    expect(await lintRules(source, 'src/app/core/sale-form.ts')).toEqual([
      '@angular-eslint/component-selector',
    ]);
  });

  it('NFR-MNT-001 rejects English text shown to the user in a template', () => {
    const words = unknownWords(
      '<button type="button">Save changes</button>\n',
      'src/app/sample.html',
    );

    expect(words).toEqual(expect.arrayContaining(['Save', 'changes']));
  });

  it('NFR-MNT-001 accepts a Spanish template and ignores tags, bindings and control flow', async () => {
    const template = [
      '<h2 class="h5 text-primary">Pedidos del día</h2>',
      '@for (order of orders(); track order.id) {',
      '  <p class="mb-1">{{ order.customerName }} · {{ order.total }}</p>',
      '} @empty {',
      '  <p>No hay pedidos registrados.</p>',
      '}',
      '@if (canRegister()) {',
      '  <button type="button" class="btn btn-primary" (click)="registerSale()">Registrar venta</button>',
      '}',
    ].join('\n');

    expect(unknownWords(template, 'src/app/sample.html')).toEqual([]);
    expect(await lintRules(template, 'src/app/sample.html')).toEqual([]);
  });

  it('NFR-MNT-001 rejects a Spanish comment in the local lint rules', () => {
    const words = unknownWords(
      '// Revisa los nombres de las capas\nmodule.exports = {};\n',
      'eslint-rules/sample.js',
    );

    expect(words).toEqual(expect.arrayContaining(['Revisa', 'nombres', 'capas']));
  });

  it('NFR-MNT-001 the whole project passes npm run lint', () => {
    const result = spawnSync('npm run lint', {
      cwd: projectRoot,
      encoding: 'utf8',
      shell: true,
    });

    expect({
      status: result.status,
      output: result.status === 0 ? '' : result.stdout + result.stderr,
    }).toEqual({
      status: 0,
      output: '',
    });
  }, 180_000);
});
