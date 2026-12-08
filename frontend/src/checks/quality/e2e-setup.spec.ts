import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import type { PlaywrightTestConfig } from '@playwright/test';

const projectRoot = join(__dirname, '..', '..', '..');

function readProjectFile(relativePath: string): string {
  return readFileSync(join(projectRoot, relativePath), 'utf8');
}

const packageJson = JSON.parse(readProjectFile('package.json')) as {
  devDependencies: Record<string, string>;
  scripts: Record<string, string>;
};

// Playwright does not load inside the Jest DOM environment, so the device list is read once from
// the real package in another Node process. `defineConfig` only adds defaults Playwright applies
// itself, so the test replaces it with an identity function.
const mockDevices = JSON.parse(
  execFileSync(
    process.execPath,
    ['-e', "import('@playwright/test').then((m) => console.log(JSON.stringify(m.devices)))"],
    { cwd: projectRoot, encoding: 'utf8' },
  ),
) as Record<string, unknown>;

jest.mock('@playwright/test', () => ({
  defineConfig: (config: PlaywrightTestConfig) => config,
  devices: mockDevices,
}));

// Loads the real configuration with a chosen CI flag, because it changes retries and server reuse.
function loadConfig(ci: string | undefined): PlaywrightTestConfig {
  const previous = process.env['CI'];
  if (ci === undefined) {
    delete process.env['CI'];
  } else {
    process.env['CI'] = ci;
  }
  try {
    let config: PlaywrightTestConfig | undefined;
    jest.isolateModules(() => {
      config = jest.requireActual<{ default: PlaywrightTestConfig }>(
        join(projectRoot, 'playwright.config.ts'),
      ).default;
    });
    return config as PlaywrightTestConfig;
  } finally {
    if (previous === undefined) {
      delete process.env['CI'];
    } else {
      process.env['CI'] = previous;
    }
  }
}

describe('NFR-TST-002 browser test setup', () => {
  it('NFR-TST-002 pins Playwright to an exact version', () => {
    expect(packageJson.devDependencies['@playwright/test']).toBe('1.65.2');
  });

  it('NFR-TST-002 offers one command for the browser tests and runs it in verify', () => {
    expect(packageJson.scripts['e2e']).toBe('playwright test');
    expect(packageJson.scripts['verify']).toMatch(/&& npm run e2e$/);
  });

  it('NFR-TST-002 runs the browser tests of the e2e folder only', () => {
    const config = loadConfig(undefined);

    expect(config.testDir).toBe('./e2e');
    expect(config.testMatch).toBe('**/*.e2e.ts');
  });

  it('NFR-TST-002 starts the application on its own port before the browser tests', () => {
    const config = loadConfig(undefined);

    expect(config.webServer).toMatchObject({
      command: 'npx ng serve --port 4300',
      url: 'http://localhost:4300',
    });
    expect(config.use?.baseURL).toBe('http://localhost:4300');
  });

  it('NFR-TST-002 runs on desktop and on a phone with Chromium', () => {
    const projects = loadConfig(undefined).projects ?? [];

    expect(projects.map((project) => project.name)).toEqual(['desktop', 'mobile']);
    expect(projects.map((project) => project.use?.browserName ?? 'chromium')).toEqual([
      'chromium',
      'chromium',
    ]);
    expect(projects[1]?.use?.isMobile).toBe(true);
  });

  it('NFR-TST-002 reuses a running server and does not retry on a developer machine', () => {
    const config = loadConfig(undefined);

    expect(config.forbidOnly).toBe(false);
    expect(config.retries).toBe(0);
    expect(config.webServer).toMatchObject({ reuseExistingServer: true });
  });

  it('NFR-TST-002 rejects focused tests, retries once and starts a fresh server in CI', () => {
    const config = loadConfig('true');

    expect(config.forbidOnly).toBe(true);
    expect(config.retries).toBe(1);
    expect(config.webServer).toMatchObject({ reuseExistingServer: false });
  });

  it('NFR-TST-002 keeps the browser test reports out of the repository', () => {
    const gitignore = readProjectFile('.gitignore');

    expect(gitignore).toMatch(/^\/test-results$/m);
    expect(gitignore).toMatch(/^\/playwright-report$/m);
  });
});
