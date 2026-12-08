import { readdirSync, readFileSync } from 'node:fs';
import { join } from 'node:path';
import * as ts from 'typescript';

// NFR-TST-002: the tests are code too, so a type error in a test must fail the verification.
// Jest compiles each file without checking types, `ng build` leaves the tests out and Playwright
// does not check types either, so `npm run lint` runs the TypeScript compiler over
// tsconfig.spec.json (unit tests) and tsconfig.e2e.json (browser tests and their configuration).

const projectRoot = join(__dirname, '..', '..', '..');

interface PackageJson {
  scripts: Record<string, string>;
}

const packageJson = JSON.parse(
  readFileSync(join(projectRoot, 'package.json'), 'utf8'),
) as PackageJson;

function parsedConfig(fileName: string): ts.ParsedCommandLine {
  const configPath = join(projectRoot, fileName);
  const config = ts.readConfigFile(configPath, ts.sys.readFile);
  return ts.parseJsonConfigFileContent(config.config, ts.sys, projectRoot, undefined, configPath);
}

function filesEndingWith(folder: string, suffix: string): string[] {
  return readdirSync(folder, { withFileTypes: true }).flatMap((entry) => {
    const path = join(folder, entry.name);
    if (entry.isDirectory()) {
      return filesEndingWith(path, suffix);
    }
    return entry.name.endsWith(suffix) ? [path] : [];
  });
}

function normalized(path: string): string {
  return path.replace(/\\/g, '/');
}

function expectStrictConfigCovering(fileName: string, files: string[]): void {
  const config = parsedConfig(fileName);
  const checked = new Set(config.fileNames.map(normalized));

  expect(config.errors).toEqual([]);
  expect(config.options.strict).toBe(true);
  expect(files.length).toBeGreaterThan(0);
  for (const file of files) {
    expect(checked).toContain(normalized(file));
  }
}

describe('NFR-TST-002 type checking of the test files', () => {
  it('NFR-TST-002 offers a command that type-checks every test without emitting files', () => {
    expect(packageJson.scripts['typecheck']).toBe(
      'tsc -p tsconfig.spec.json --noEmit && tsc -p tsconfig.e2e.json --noEmit',
    );
  });

  it('NFR-TST-002 runs the type check in lint, and so in verify', () => {
    expect(packageJson.scripts['lint']).toMatch(/&& npm run typecheck$/);
    expect(packageJson.scripts['verify']).toMatch(/^npm run lint && /);
  });

  it('NFR-TST-002 type-checks every test file of src with strict TypeScript', () => {
    expectStrictConfigCovering(
      'tsconfig.spec.json',
      filesEndingWith(join(projectRoot, 'src'), '.spec.ts'),
    );
  });

  it('NFR-TST-002 type-checks the browser tests and the Playwright configuration with strict TypeScript', () => {
    expectStrictConfigCovering('tsconfig.e2e.json', [
      ...filesEndingWith(join(projectRoot, 'e2e'), '.ts'),
      join(projectRoot, 'playwright.config.ts'),
    ]);
  });
});
