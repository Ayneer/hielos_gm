import { join } from 'node:path';
import { deserialize, serialize } from 'node:v8';
import { ESLint, Linter } from 'eslint';

// NFR-UX-001 (review of 2026-12-14): a model file exports one class or enum and nothing else, so
// codes and labels go to their own enum and the helpers of a class stay inside it as private
// static members (ADR-001, section 2).

// ESLint clones rule options with structuredClone, which the jsdom test environment lacks.
globalThis.structuredClone ??= (value) => deserialize(serialize(value));

const projectRoot = join(__dirname, '..', '..', '..');
const projectConfig = require('../../../eslint.config.js') as Linter.Config[];

async function modelMessages(code: string, relativePath: string): Promise<string[]> {
  const eslint = new ESLint({
    cwd: projectRoot,
    overrideConfigFile: true,
    overrideConfig: projectConfig,
  });
  const [result] = await eslint.lintText(code, {
    filePath: join(projectRoot, 'src', 'app', relativePath),
  });
  return result.messages
    .filter((message) => message.ruleId === 'model/single-export')
    .map((message) => message.messageId ?? message.message);
}

const SALE_MODEL = 'features/sales/model/sale.model.ts';

describe('NFR-UX-001 a model file exports one class or enum and nothing else', () => {
  it.each([
    { description: 'a class', code: 'export class Sale {}' },
    { description: 'an abstract class', code: 'export abstract class Sale {}' },
    { description: 'an enum', code: "export enum SaleState {\n  Pending = 'PENDING',\n}" },
    {
      description: 'a class with imports and private static helpers',
      code: [
        "import { Money } from '../../../shared/model/money.model';",
        'export class Sale {',
        "  private static readonly LIMIT = Money.parse('1.00');",
        '  private static isBig(total: Money): boolean { return total === Sale.LIMIT; }',
        '}',
      ].join('\n'),
    },
  ])('NFR-UX-001 accepts $description', async ({ code }) => {
    expect(await modelMessages(code, SALE_MODEL)).toEqual([]);
  });

  it.each([
    { description: 'a loose type', code: 'type SaleId = string;\nexport class Sale {}' },
    {
      description: 'a loose interface',
      code: 'interface Line { bags: number }\nexport class Sale {}',
    },
    { description: 'a loose constant', code: "const MASK = '***';\nexport class Sale {}" },
    {
      description: 'a loose function',
      code: 'function isBig() { return true; }\nexport class Sale {}',
    },
    { description: 'an exported type', code: 'export type SaleId = string;\nexport class Sale {}' },
    { description: 'an exported constant', code: 'export const CODES = [];\nexport class Sale {}' },
    {
      description: 'an exported function',
      code: 'export function isBig() { return true; }\nexport class Sale {}',
    },
    {
      description: 'a list of exports',
      code: 'class Line {}\nexport class Sale {}\nexport { Line };',
    },
  ])('NFR-UX-001 rejects $description next to the class', async ({ code }) => {
    expect(await modelMessages(code, SALE_MODEL)).toContain('looseStatement');
  });

  it('NFR-UX-001 rejects a default export', async () => {
    expect(await modelMessages('export default class Sale {}', SALE_MODEL)).toEqual([
      'looseStatement',
      'missingExport',
    ]);
  });

  it('NFR-UX-001 rejects a second exported class or enum', async () => {
    const code = "export class Sale {}\nexport enum SaleState {\n  Pending = 'PENDING',\n}";

    expect(await modelMessages(code, SALE_MODEL)).toEqual(['extraExport']);
  });

  it('NFR-UX-001 rejects a model file that exports nothing', async () => {
    expect(await modelMessages('// Nothing yet.', 'shared/model/empty.model.ts')).toEqual([
      'missingExport',
    ]);
  });

  it.each([
    { description: 'a test of the model', path: 'features/sales/model/sale.model.spec.ts' },
    { description: 'a DTO file', path: 'features/sales/interfaces/sale.dto.ts' },
    { description: 'a use case', path: 'features/sales/use-cases/register-sale.use-case.ts' },
  ])('NFR-UX-001 does not apply to $description', async ({ path }) => {
    expect(await modelMessages('export type A = string;\nexport class B {}', path)).toEqual([]);
  });
});
