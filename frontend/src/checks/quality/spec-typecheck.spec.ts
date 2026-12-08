import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import * as ts from 'typescript';

// NFR-TST-002: the tests are code too, so a type error in a *.spec.ts must fail the verification.
// Jest compiles each file without checking types and `ng build` leaves the tests out, so
// `npm run lint` runs the TypeScript compiler over tsconfig.spec.json.

const projectRoot = join(__dirname, '..', '..', '..');

interface PackageJson {
  scripts: Record<string, string>;
}

const packageJson = JSON.parse(
  readFileSync(join(projectRoot, 'package.json'), 'utf8'),
) as PackageJson;

function specConfig(): ts.ParsedCommandLine {
  const configPath = join(projectRoot, 'tsconfig.spec.json');
  const config = ts.readConfigFile(configPath, ts.sys.readFile);
  return ts.parseJsonConfigFileContent(config.config, ts.sys, projectRoot, undefined, configPath);
}

function specFiles(folder: string): string[] {
  return readdirSync(folder, { withFileTypes: true }).flatMap((entry) => {
    const path = join(folder, entry.name);
    if (entry.isDirectory()) {
      return specFiles(path);
    }
    return entry.name.endsWith('.spec.ts') ? [path] : [];
  });
}

function normalized(path: string): string {
  return path.replace(/\\/g, '/');
}

describe('NFR-TST-002 type checking of the test files', () => {
  it('NFR-TST-002 offers a command that type-checks the tests without emitting files', () => {
    expect(packageJson.scripts['typecheck']).toBe('tsc -p tsconfig.spec.json --noEmit');
  });

  it('NFR-TST-002 runs the type check in lint, and so in verify', () => {
    expect(packageJson.scripts['lint']).toMatch(/&& npm run typecheck$/);
    expect(packageJson.scripts['verify']).toMatch(/^npm run lint && /);
  });

  it('NFR-TST-002 type-checks every test file of src with strict TypeScript', () => {
    const config = specConfig();
    const checked = new Set(config.fileNames.map(normalized));

    expect(config.errors).toEqual([]);
    expect(config.options.strict).toBe(true);
    for (const file of specFiles(join(projectRoot, 'src'))) {
      expect(checked).toContain(normalized(file));
    }
  });
});
