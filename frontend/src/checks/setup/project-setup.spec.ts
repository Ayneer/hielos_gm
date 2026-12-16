import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import * as ts from 'typescript';

const projectRoot = join(__dirname, '..', '..', '..');

function readProjectFile(relativePath: string): string {
  return readFileSync(join(projectRoot, relativePath), 'utf8');
}

interface PackageJson {
  dependencies: Record<string, string>;
  devDependencies: Record<string, string>;
  engines?: { node?: string };
  scripts: Record<string, string>;
}

const packageJson = JSON.parse(readProjectFile('package.json')) as PackageJson;
const exactVersion = /^\d+\.\d+\.\d+$/;

function appCompilerOptions(): ts.CompilerOptions {
  const configPath = join(projectRoot, 'tsconfig.app.json');
  const config = ts.readConfigFile(configPath, ts.sys.readFile);
  return ts.parseJsonConfigFileContent(config.config, ts.sys, projectRoot, undefined, configPath)
    .options;
}

function typeErrorsIn(source: string): readonly ts.Diagnostic[] {
  // TypeScript reports file names with forward slashes on every platform.
  const fileName = join(projectRoot, 'src', 'strictness-probe.ts').replace(/\\/g, '/');
  const options = { ...appCompilerOptions(), noEmit: true, types: [] };
  const host = ts.createCompilerHost(options);
  const readFile = host.readFile.bind(host);
  host.readFile = (path) => (path === fileName ? source : readFile(path));
  host.fileExists = (
    (exists) => (path: string) =>
      path === fileName || exists(path)
  )(host.fileExists.bind(host));
  const program = ts.createProgram([fileName], options, host);
  if (!program.getSourceFile(fileName)) {
    throw new Error(`The strictness probe ${fileName} was not compiled`);
  }
  return ts.getPreEmitDiagnostics(program).filter((d) => d.file?.fileName === fileName);
}

describe('NFR-FE-001 project setup', () => {
  it('NFR-FE-001 uses Angular 22', () => {
    expect(packageJson.dependencies['@angular/core']).toMatch(/^22\./);
    expect(packageJson.devDependencies['@angular/cli']).toMatch(/^22\./);
  });

  it('NFR-FE-001 pins every dependency to an exact version', () => {
    const all = { ...packageJson.dependencies, ...packageJson.devDependencies };
    const ranged = Object.entries(all).filter(([, version]) => !exactVersion.test(version));

    expect(ranged).toEqual([]);
  });

  it('NFR-FE-001 pins the Node version and refuses older engines', () => {
    expect(readProjectFile('.nvmrc').trim()).toBe('26');
    expect(packageJson.engines?.node).toBe('>=26.0.0');
    expect(readProjectFile('.npmrc')).toMatch(/^engine-strict=true$/m);
    expect(readProjectFile('.npmrc')).toMatch(/^save-exact=true$/m);
  });

  it('NFR-FE-001 offers one command that builds for production and runs the tests', () => {
    expect(packageJson.scripts['verify']).toBe(
      'npm run lint && ng build --configuration production && ng test --coverage && npm run e2e',
    );
  });

  it('NFR-FE-001 compiles with strict TypeScript', () => {
    expect(appCompilerOptions().strict).toBe(true);
  });

  it('NFR-FE-001 strict compilation rejects null assigned to a number', () => {
    const errors = typeErrorsIn('export const total: number = null;');

    expect(errors.map((d) => d.code)).toContain(2322);
  });

  it('NFR-FE-001 strict compilation rejects implicit any parameters', () => {
    const errors = typeErrorsIn('export function double(value) { return value * 2; }');

    expect(errors.map((d) => d.code)).toContain(7006);
  });

  it('NFR-FE-001 strict compilation accepts correctly typed code', () => {
    expect(typeErrorsIn('export const total: number = 1;')).toEqual([]);
  });

  it('NFR-FE-001 declares the page in Spanish and adapts to the device width', () => {
    const indexHtml = readProjectFile('src/index.html');

    expect(indexHtml).toMatch(/<html lang="es">/);
    expect(indexHtml).toContain(
      '<meta name="viewport" content="width=device-width, initial-scale=1">',
    );
    expect(indexHtml).toContain('<title>Hielos G&amp;M</title>');
  });

  it('NFR-FE-001 loads Bootstrap for the responsive layout', () => {
    expect(packageJson.dependencies['bootstrap']).toBe('5.3.9');
    expect(readProjectFile('src/styles/styles.scss')).toMatch(
      /^@use 'bootstrap\/scss\/bootstrap';$/m,
    );
  });
});

describe('FR-ACC-002 local development against the backend', () => {
  interface AngularJson {
    projects: { frontend: { architect: { serve: { options?: { proxyConfig?: string } } } } };
  }

  it('FR-ACC-002 sends /api from ng serve to the backend on port 8080, in the same origin', () => {
    const angularJson = JSON.parse(readProjectFile('angular.json')) as AngularJson;
    const proxyConfig = angularJson.projects.frontend.architect.serve.options?.proxyConfig;

    expect(proxyConfig).toBe('proxy.conf.json');
    expect(JSON.parse(readProjectFile('proxy.conf.json'))).toEqual({
      '/api': { target: 'http://localhost:8080', secure: false },
    });
  });
});
