import { expect, test, type Page, type Request } from '@playwright/test';
import { readBrowserStorage } from './support/browser-storage';
import { activeSession, sessionInvalid, sessionUrl, simulateNoSession } from './support/session';

// FR-ACC-001: sign in with the email and the password. The API is simulated with page.route, with
// the answers of the OpenAPI contract: the token travels only in the HttpOnly cookie, so the
// screen keeps nothing of the session (ADR-009). Before signing in there is no session in force
// (FR-ACC-003). Each test runs on a computer and on a phone (playwright.config.ts).

const email = 'admin@hielosgm.co';
const secret = 'Hielo-2026 secreto';
const loginUrl = '**/api/v1/auth/login';
const rejection = 'El correo o la contraseña no son correctos.';

const signedIn = {
  data: {
    user: { id: '0b6f2d1e-4a3c-4f5e-9d8b-7c6a5b4e3d2f', name: 'Ana Gómez', email },
    roles: [{ name: 'ADMINISTRATOR', scope: 'ORGANIZATION', siteId: null }],
    sites: [{ id: '1f0c2a4e-0000-4000-8000-000000000001', name: 'Sede principal' }],
    expiresAt: '2026-12-18T13:41:00-05:00',
  },
};

function emailField(page: Page) {
  return page.getByLabel('Correo', { exact: true });
}

function passwordField(page: Page) {
  return page.getByLabel('Contraseña', { exact: true });
}

function signInButton(page: Page) {
  return page.getByRole('button', { name: 'Ingresar' });
}

async function noHorizontalScroll(page: Page) {
  const widths = await page.evaluate(() => ({
    content: document.documentElement.scrollWidth,
    viewport: document.documentElement.clientWidth,
  }));
  expect(widths.content).toBeLessThanOrEqual(widths.viewport);
}

test.describe('FR-ACC-001 sign in', () => {
  test.beforeEach(({ page }) => simulateNoSession(page));

  test('FR-ACC-001 signs in with valid credentials and leaves nothing of the password in the browser', async ({
    page,
  }) => {
    const sent: Request[] = [];
    // FR-ACC-003: once signed in, the main screen reads the session that the cookie opened.
    await page.route(sessionUrl, (route) =>
      sent.length === 0
        ? route.fulfill(sessionInvalid)
        : route.fulfill({
            contentType: 'application/json',
            body: JSON.stringify(activeSession()),
          }),
    );
    await page.route(loginUrl, async (route) => {
      sent.push(route.request());
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        headers: { 'Set-Cookie': 'HGM_SESSION=opaque; Path=/api; HttpOnly; SameSite=Strict' },
        body: JSON.stringify(signedIn),
      });
    });
    await page.goto('/auth/login');

    await expect(page.getByRole('heading', { name: 'Inicia sesión' })).toBeVisible();
    await noHorizontalScroll(page);
    await emailField(page).fill(email);
    await passwordField(page).fill(secret);
    await signInButton(page).click();

    await expect(page).toHaveURL(/\/$/);
    await expect(page.getByText('Sistema de pedidos, ventas e inventario')).toBeVisible();
    expect(sent).toHaveLength(1);
    expect(sent[0].postDataJSON()).toEqual({ email, password: secret });
    expect(sent[0].headers()['idempotency-key']).toBeUndefined();
    const storage = await readBrowserStorage(page);
    expect(Object.values(storage).flat().join('\n')).not.toContain(secret);
  });

  test('FR-ACC-001 rejects wrong credentials and stays on the page', async ({ page }) => {
    await page.route(loginUrl, (route) =>
      route.fulfill({
        status: 401,
        contentType: 'application/problem+json',
        body: JSON.stringify({
          type: 'about:blank',
          title: 'Correo o contraseña incorrectos',
          status: 401,
          detail: rejection,
          instance: '/api/v1/auth/login',
          code: 'INVALID_CREDENTIALS',
        }),
      }),
    );
    await page.goto('/auth/login');

    await emailField(page).fill(email);
    await passwordField(page).fill('incorrecta');
    await signInButton(page).click();

    await expect(page.getByRole('alert')).toHaveText(rejection);
    await expect(page).toHaveURL(/\/auth\/login$/);
    await expect(emailField(page)).toHaveValue(email);
    await expect(passwordField(page)).toHaveValue('');
    await expect(signInButton(page)).toBeDisabled();
    const storage = await readBrowserStorage(page);
    expect(Object.values(storage).flat().join('\n')).not.toContain('incorrecta');
  });

  test('FR-ACC-001 shows the typed password with the eye at the end of the field', async ({
    page,
  }) => {
    await page.goto('/auth/login');
    await passwordField(page).fill(secret);

    await expect(passwordField(page)).toHaveAttribute('type', 'password');
    const eye = page.getByRole('button', { name: 'Mostrar contraseña' });
    const fieldBox = await passwordField(page).boundingBox();
    const eyeBox = await eye.boundingBox();
    expect(fieldBox && eyeBox).toBeTruthy();
    expect(eyeBox!.x).toBeGreaterThan(fieldBox!.x);
    expect(eyeBox!.x + eyeBox!.width).toBeLessThanOrEqual(fieldBox!.x + fieldBox!.width + 1);
    expect(eyeBox!.width).toBeGreaterThanOrEqual(44);

    await eye.click();
    await expect(passwordField(page)).toHaveAttribute('type', 'text');
    await expect(passwordField(page)).toHaveValue(secret);
    await page.getByRole('button', { name: 'Ocultar contraseña' }).click();
    await expect(passwordField(page)).toHaveAttribute('type', 'password');
  });

  test('FR-ACC-001 never signs in without connection', async ({ page, context }) => {
    await page.goto('/auth/login');
    await emailField(page).fill(email);
    await passwordField(page).fill(secret);
    await expect(signInButton(page)).toBeEnabled();

    await context.setOffline(true);
    await expect(signInButton(page)).toBeDisabled();
    await context.setOffline(false);
    await expect(signInButton(page)).toBeEnabled();
  });

  test('FR-ACC-001 offers to recover a forgotten password', async ({ page }) => {
    await page.goto('/auth/login');

    await page.getByRole('link', { name: '¿Olvidaste tu contraseña?' }).click();

    await expect(page.getByRole('heading', { name: 'Recupera tu contraseña' })).toBeVisible();
  });
});
