import { defineConfig, devices } from '@playwright/test';

// Browser tests from start to finish (NFR-TST-002). They run against `ng serve` on its own port,
// so they do not clash with `npm start` on port 4200.
const port = 4300;
const baseUrl = `http://localhost:${port}`;
const ci = Boolean(process.env['CI']);

export default defineConfig({
  testDir: './e2e',
  testMatch: '**/*.e2e.ts',
  fullyParallel: true,
  forbidOnly: ci,
  retries: ci ? 1 : 0,
  reporter: [['list'], ['html', { open: 'never' }]],
  use: {
    baseURL: baseUrl,
    trace: 'retain-on-failure',
  },
  projects: [
    { name: 'desktop', use: { ...devices['Desktop Chrome'] } },
    { name: 'mobile', use: { ...devices['Pixel 7'] } },
  ],
  webServer: {
    command: `npx ng serve --port ${port}`,
    url: baseUrl,
    reuseExistingServer: !ci,
    timeout: 180_000,
  },
});
