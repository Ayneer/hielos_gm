import { readdirSync, readFileSync } from 'node:fs';
import { join, relative } from 'node:path';

// NFR-UX-001: the text that the templates show is Spanish without technical identifiers. cspell
// already checks the language of the template text; this check rejects codes in UPPER_SNAKE_CASE,
// such as PENDING_PAYMENT or IDEMPOTENCY_KEY_REUSED, which the interface must translate.

const appRoot = join(__dirname, '..', '..', 'app');

const TECHNICAL_IDENTIFIER =
  /\b[A-Z][A-Z0-9]*(?:_[A-Z0-9]+)+\b|\b(?:PENDING|COMPLETED|CANCELLED|ANNULLED)\b/g;

function templates(folder: string): string[] {
  return readdirSync(folder, { withFileTypes: true }).flatMap((entry) => {
    const path = join(folder, entry.name);
    if (entry.isDirectory()) {
      return templates(path);
    }
    return entry.name.endsWith('.html') ? [path] : [];
  });
}

/** The text that a user can read: without tags, interpolations and control flow blocks. */
function visibleText(template: string): string {
  return template
    .replace(/<!--[\s\S]*?-->/g, ' ')
    .replace(/<[^>]*>/g, ' ')
    .replace(/\{\{[\s\S]*?\}\}/g, ' ')
    .replace(/@[a-z]+[^{\n]*/g, ' ');
}

function technicalIdentifiers(template: string): string[] {
  return visibleText(template).match(TECHNICAL_IDENTIFIER) ?? [];
}

describe('NFR-UX-001 interface text without technical identifiers', () => {
  it('NFR-UX-001 finds the templates of the application', () => {
    expect(templates(appRoot).map((path) => relative(appRoot, path))).toContain('app.html');
  });

  it.each(templates(appRoot).map((path) => ({ name: relative(appRoot, path), path })))(
    'NFR-UX-001 $name shows no technical identifier',
    ({ path }) => {
      expect(technicalIdentifiers(readFileSync(path, 'utf8'))).toEqual([]);
    },
  );

  it.each([
    ['<p>Estado: PENDING</p>', ['PENDING']],
    ['<p>Error IDEMPOTENCY_KEY_REUSED</p>', ['IDEMPOTENCY_KEY_REUSED']],
    ['<span>COMPLETED_PARTIALLY</span>', ['COMPLETED_PARTIALLY']],
  ])('NFR-UX-001 rejects the template %s', (template, found) => {
    expect(technicalIdentifiers(template)).toEqual(found);
  });

  it.each([
    '<p>Pedido pendiente de entrega</p>',
    '<p>{{ sale.status }}</p>',
    '<div [class.d-none]="status === \'PENDING\'">Venta</div>',
    '@if (status === "PENDING") {<p>Pendiente</p>}',
    '<!-- PENDING_PAYMENT -->',
    '<p>Hielos G&amp;M y COP</p>',
  ])('NFR-UX-001 accepts the template %s', (template) => {
    expect(technicalIdentifiers(template)).toEqual([]);
  });
});
