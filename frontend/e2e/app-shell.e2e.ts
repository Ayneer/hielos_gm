import { expect, test } from '@playwright/test';
import { simulateSession } from './support/session';

// Smoke test for the browser test setup (NFR-TST-002): the application loads and shows its layout.
// The main layout needs a session in force (FR-ACC-003).
test.describe('NFR-TST-002 application shell', () => {
  test.beforeEach(({ page }) => simulateSession(page));

  test('NFR-TST-002 loads the application and shows its layout in Spanish', async ({ page }) => {
    const consoleErrors: string[] = [];
    page.on('console', (message) => {
      if (message.type() === 'error') {
        consoleErrors.push(message.text());
      }
    });
    page.on('pageerror', (error) => consoleErrors.push(error.message));

    await page.goto('/');

    await expect(page).toHaveTitle('Hielos G&M');
    await expect(page.locator('html')).toHaveAttribute('lang', 'es');
    await expect(page.getByRole('banner').getByRole('heading', { level: 1 })).toHaveText(
      'Hielos G&M',
    );
    await expect(page.getByRole('main')).toContainText('Sistema de pedidos, ventas e inventario');
    expect(consoleErrors).toEqual([]);
  });

  test('NFR-TST-002 keeps the layout on an unknown address', async ({ page }) => {
    await page.goto('/ruta-que-no-existe');

    await expect(page).toHaveURL(/\/$/);
    await expect(page.getByRole('banner').getByRole('heading', { level: 1 })).toHaveText(
      'Hielos G&M',
    );
  });
});
