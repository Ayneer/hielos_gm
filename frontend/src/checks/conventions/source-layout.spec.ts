import { readdirSync } from 'node:fs';
import { join } from 'node:path';

// NFR-MNT-001: the root of src only holds the entry point and the page, plus one folder for the
// application, one for the global styles and one for the checks of the project (ADR-001,
// section 2, Frontend). New files go into one of those folders, never loose in src.

const sourceRoot = join(__dirname, '..', '..');

function entries(folder: string): string[] {
  return readdirSync(join(sourceRoot, folder)).sort();
}

describe('NFR-MNT-001 layout of the source root', () => {
  it('NFR-MNT-001 keeps only main.ts, main.spec.ts, index.html, app, checks and styles in src', () => {
    expect(entries('.')).toEqual([
      'app',
      'checks',
      'index.html',
      'main.spec.ts',
      'main.ts',
      'styles',
    ]);
  });

  it('NFR-MNT-001 groups the checks of the project by topic', () => {
    expect(entries('checks')).toEqual([
      'contracts',
      'conventions',
      'quality',
      'security',
      'setup',
      'ux',
    ]);
  });

  it('NFR-MNT-001 keeps only tests in the checks folders', () => {
    for (const topic of entries('checks')) {
      expect(entries(join('checks', topic)).filter((file) => !file.endsWith('.spec.ts'))).toEqual(
        [],
      );
    }
  });

  it('NFR-MNT-001 keeps only style sheets in the styles folder', () => {
    expect(entries('styles').filter((file) => !file.endsWith('.scss'))).toEqual([]);
  });
});
