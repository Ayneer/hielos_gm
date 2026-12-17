import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { inspect } from 'node:util';
import { deserialize, serialize } from 'node:v8';
import { ESLint, Linter } from 'eslint';
import { RawPassword } from '../../app/features/access/shared/model/raw-password.model';

// ESLint clones rule options with structuredClone, which the jsdom test environment lacks.
globalThis.structuredClone ??= (value) => deserialize(serialize(value));

const projectConfig = require('../../../eslint.config.js') as Linter.Config[];

// NFR-SEC-001: the application never logs to the console, and it reaches the browser storage
// only from the single service in src/app/core/storage, whose keys are declared one by one. So
// no screen can leave a password in localStorage, sessionStorage, IndexedDB, Cache Storage or a
// cookie (ADR-001, section 2). Each sample is linted with the real configuration of the project,
// in a temporary folder, so the repository holds no file that breaks the rules on purpose.

const securityRules = ['no-console', 'no-restricted-globals', 'no-restricted-properties'];

const service = 'src/app/features/access/shared/services/access-http.service.ts';
const storageService = 'src/app/core/storage/browser-storage.service.ts';
const spec = 'src/app/features/access/shared/services/access-http.service.spec.ts';
const entryPoint = 'src/main.ts';

let sampleRoot = '';

beforeAll(() => {
  sampleRoot = mkdtempSync(join(tmpdir(), 'password-handling-'));
});

afterAll(() => {
  rmSync(sampleRoot, { recursive: true, force: true });
});

async function securityProblems(path: string, code: string): Promise<string[]> {
  const file = join(sampleRoot, path);
  mkdirSync(dirname(file), { recursive: true });
  writeFileSync(file, `${code}\nexport const sample = true;\n`);
  const eslint = new ESLint({
    cwd: sampleRoot,
    overrideConfigFile: true,
    overrideConfig: [...projectConfig, { settings: { 'boundaries/root-path': sampleRoot } }],
  });
  const [result] = await eslint.lintFiles([file]);
  return result.messages
    .filter((message) => securityRules.includes(message.ruleId ?? ''))
    .map((message) => message.ruleId as string);
}

const storageAccess: [string, string, string][] = [
  ['localStorage', "localStorage.setItem('password', 'secreto');", 'no-restricted-globals'],
  ['sessionStorage', "sessionStorage.setItem('k', 'v');", 'no-restricted-globals'],
  ['IndexedDB', "indexedDB.open('hielos');", 'no-restricted-globals'],
  ['Cache Storage', "caches.open('hielos');", 'no-restricted-globals'],
  ['the Cookie Store API', "cookieStore.set('k', 'v');", 'no-restricted-globals'],
  ['window.localStorage', "window.localStorage.setItem('k', 'v');", 'no-restricted-properties'],
  ['window.sessionStorage', "window.sessionStorage.setItem('k', 'v');", 'no-restricted-properties'],
  ['window.indexedDB', "window.indexedDB.open('hielos');", 'no-restricted-properties'],
  ['window.caches', "window.caches.open('hielos');", 'no-restricted-properties'],
  ['window.cookieStore', "window.cookieStore.set('k', 'v');", 'no-restricted-properties'],
  [
    'globalThis.localStorage',
    "globalThis.localStorage.setItem('k', 'v');",
    'no-restricted-properties',
  ],
  ['self.sessionStorage', "self.sessionStorage.setItem('k', 'v');", 'no-restricted-properties'],
  ['document.cookie', "document.cookie = 'password=secreto';", 'no-restricted-properties'],
];

describe('NFR-SEC-001 the application reaches the browser storage only from core/storage', () => {
  it.each(storageAccess)(
    'NFR-SEC-001 rejects %s outside core/storage',
    async (name, code, rule) => {
      expect(await securityProblems(service, code)).toEqual([rule]);
    },
  );

  it.each(storageAccess)(
    'NFR-SEC-001 accepts %s in the storage service of core/storage',
    async (name, code) => {
      expect(await securityProblems(storageService, code)).toEqual([]);
    },
  );

  it('NFR-SEC-001 rejects the storage in any other folder of the application', async () => {
    const code = "localStorage.setItem('k', 'v');";

    expect(
      await securityProblems('src/app/core/interceptors/session.interceptor.ts', code),
    ).toEqual(['no-restricted-globals']);
    expect(await securityProblems('src/app/shared/helpers/remember.helper.ts', code)).toEqual([
      'no-restricted-globals',
    ]);
    expect(await securityProblems('src/app/app.ts', code)).toEqual(['no-restricted-globals']);
  });

  it('NFR-SEC-001 accepts a local variable that only shares the name of a storage', async () => {
    const code = "const localStorage = new Map<string, string>();\nlocalStorage.set('k', 'v');";

    expect(await securityProblems(service, code)).toEqual([]);
  });

  it('NFR-SEC-001 lets a test prepare and inspect the browser storage', async () => {
    expect(await securityProblems(spec, "localStorage.clear();\ndocument.cookie = '';")).toEqual(
      [],
    );
  });
});

describe('NFR-SEC-001 the application does not log to the console', () => {
  it.each([
    ['console.log', 'console.log({ password: "secreto" });'],
    ['console.error', 'console.error(new Error("fallo"));'],
    ['console.debug', 'console.debug("datos");'],
  ])('NFR-SEC-001 rejects %s in the application', async (name, code) => {
    expect(await securityProblems(service, code)).toEqual(['no-console']);
  });

  it('NFR-SEC-001 rejects the console also in the storage service', async () => {
    expect(await securityProblems(storageService, 'console.info("guardado");')).toEqual([
      'no-console',
    ]);
  });

  it('NFR-SEC-001 lets a test use the console', async () => {
    expect(await securityProblems(spec, 'console.log("prueba");')).toEqual([]);
  });

  it('NFR-SEC-001 lets the entry point report a failed start, outside src/app', async () => {
    const code = 'Promise.reject(new Error("fallo")).catch((err) => console.error(err));';

    expect(await securityProblems(entryPoint, code)).toEqual([]);
  });
});

describe('NFR-SEC-001 a password printed by Node, as in the logs of the tests, shows ***', () => {
  it('NFR-SEC-001 prints RawPassword as *** alone and inside other objects', () => {
    const password = RawPassword.of('Hielo-2026 secreto');

    expect(inspect(password)).toBe('***');
    expect(inspect({ login: { password } }, { depth: 5 })).toBe('{ login: { password: *** } }');
  });
});
