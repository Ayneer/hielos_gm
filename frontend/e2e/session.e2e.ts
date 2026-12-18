import { expect, test, type Page, type Request } from '@playwright/test';
import { readBrowserStorage } from './support/browser-storage';
import {
  sessionEnded,
  activeSession,
  sessionInvalid,
  sessionUrl,
  simulateNoSession,
  simulateSession,
  userName,
} from './support/session';

// FR-ACC-003: the session lasts while the backend accepts it and the screens follow it. Without a
// session the main screen opens the sign-in; with one, the sign-in sends the user to the main
// screen; when it expires or is closed, the screen goes back to the sign-in. The API is simulated
// with page.route, with the answers of the OpenAPI contract. Each test runs on a computer and on a
// phone (playwright.config.ts).

const logoutUrl = '**/api/v1/auth/logout';

function signOutButton(page: Page) {
  return page.getByRole('button', { name: 'Cerrar sesión' });
}

function signInHeading(page: Page) {
  return page.getByRole('heading', { name: 'Inicia sesión' });
}

function mainScreen(page: Page) {
  return page.getByText('Sistema de pedidos, ventas e inventario');
}

test.describe('FR-ACC-003 session in force', () => {
  test('FR-ACC-003 opens the sign-in instead of the main screen without a session', async ({
    page,
  }) => {
    await simulateNoSession(page);

    await page.goto('/');

    await expect(page).toHaveURL(/\/auth\/login$/);
    await expect(signInHeading(page)).toBeVisible();
    await expect(page.getByText(sessionEnded)).toBeHidden();
  });

  test('FR-ACC-003 keeps the session after a reload and shows who signed in', async ({ page }) => {
    await simulateSession(page);

    await page.goto('/');
    await expect(mainScreen(page)).toBeVisible();
    await page.reload();

    await expect(page).toHaveURL(/\/$/);
    await expect(page.getByRole('banner')).toContainText(userName);
    await expect(signOutButton(page)).toBeVisible();
    expect(Object.values(await readBrowserStorage(page)).flat()).toEqual([]);
  });

  for (const path of ['/auth/login', '/auth/forgot-password']) {
    test(`FR-ACC-003 sends the user from ${path} to the main screen with a session in force`, async ({
      page,
    }) => {
      await simulateSession(page);

      await page.goto(path);

      await expect(page).toHaveURL(/\/$/);
      await expect(mainScreen(page)).toBeVisible();
    });
  }

  test('FR-ACC-003 still opens the link of the email with a session in force', async ({ page }) => {
    await simulateSession(page);

    await page.goto('/auth/reset-password?token=abc');

    await expect(page.getByRole('heading', { name: 'Restablece tu contraseña' })).toBeVisible();
  });
});

test.describe('FR-ACC-003 signing in on a slow network', () => {
  test('FR-ACC-003 covers the screen and signs in once until the main screen opens', async ({
    page,
  }) => {
    const signIns: Request[] = [];
    let release: () => void = () => undefined;
    const sessionRead = new Promise<void>((resolve) => (release = resolve));
    await page.route(sessionUrl, async (route) => {
      if (signIns.length === 0) {
        return route.fulfill(sessionInvalid);
      }
      await sessionRead;
      return route.fulfill({
        contentType: 'application/json',
        body: JSON.stringify(activeSession()),
      });
    });
    await page.route('**/api/v1/auth/login', (route) => {
      signIns.push(route.request());
      return route.fulfill({
        contentType: 'application/json',
        body: JSON.stringify(activeSession()),
      });
    });
    await page.goto('/auth/login');
    await page.getByLabel('Correo', { exact: true }).fill('admin@hielosgm.co');
    await page.getByLabel('Contraseña', { exact: true }).fill('Hielo-2026 secreto');
    const signIn = page.locator('form button[type="submit"]');

    await signIn.click();

    await expect(signIn).toHaveText('Ingresando…');
    await expect(signIn).toBeDisabled();
    await expect(signIn.locator('.spinner-border')).toBeVisible();
    await expect(page.getByRole('status').filter({ hasText: 'Ingresando…' })).toBeVisible();
    const forgotPassword = page.getByRole('link', { name: '¿Olvidaste tu contraseña?' });
    await expect(forgotPassword.click({ timeout: 500 })).rejects.toThrow();
    await page.keyboard.press('Tab');
    await page.keyboard.press('Enter');
    await expect(page).toHaveURL(/\/auth\/login$/);
    release();
    await expect(mainScreen(page)).toBeVisible();
    expect(signIns).toHaveLength(1);
  });
});

test.describe('FR-ACC-003 end of the session', () => {
  test('FR-ACC-003 goes back to the sign-in with the notice of the backend when the session expires', async ({
    page,
  }) => {
    const signedInAt = new Date('2026-12-17T08:00:00-05:00');
    await page.clock.install({ time: signedInAt });
    let checks = 0;
    await page.route(sessionUrl, (route) => {
      checks += 1;
      return checks === 1
        ? route.fulfill({
            contentType: 'application/json',
            body: JSON.stringify(
              activeSession(new Date(signedInAt.getTime() + 24 * 60 * 60 * 1000)),
            ),
          })
        : route.fulfill(sessionInvalid);
    });
    await page.goto('/');
    await expect(mainScreen(page)).toBeVisible();

    await page.clock.fastForward('24:00:00');

    await expect(page).toHaveURL(/\/auth\/login$/);
    await expect(page.getByText(sessionEnded)).toBeVisible();
    await expect(mainScreen(page)).toBeHidden();
  });

  test('FR-ACC-003 closes the session and goes back to the sign-in', async ({ page }) => {
    let signedOut = false;
    let checks = 0;
    const sent: Request[] = [];
    await page.route(sessionUrl, (route) => {
      checks += 1;
      return signedOut
        ? route.fulfill(sessionInvalid)
        : route.fulfill({ contentType: 'application/json', body: JSON.stringify(activeSession()) });
    });
    await page.route(logoutUrl, (route) => {
      sent.push(route.request());
      signedOut = true;
      return route.fulfill({
        status: 204,
        headers: { 'Set-Cookie': 'HGM_SESSION=; Max-Age=0; Path=/api; HttpOnly; SameSite=Strict' },
      });
    });
    await page.goto('/');
    await expect(signOutButton(page)).toBeEnabled();
    const checksBeforeSigningOut = checks;

    await signOutButton(page).click();

    await expect(page).toHaveURL(/\/auth\/login$/);
    await expect(signInHeading(page)).toBeVisible();
    await expect(page.getByText(sessionEnded)).toBeHidden();
    expect(sent).toHaveLength(1);
    expect(sent[0].method()).toBe('POST');
    // The sign-in opens without asking the backend again, so a slow network leaves no half-closed
    // header on the screen.
    expect(checks).toBe(checksBeforeSigningOut);

    await page.goto('/');
    await expect(page).toHaveURL(/\/auth\/login$/);
  });

  test('FR-ACC-003 covers the screen and blocks every control while the session closes', async ({
    page,
  }) => {
    await simulateSession(page);
    let release: () => void = () => undefined;
    const closing = new Promise<void>((resolve) => (release = resolve));
    await page.route(logoutUrl, async (route) => {
      await closing;
      return route.fulfill({ status: 204 });
    });
    await page.goto('/');
    const menuButton = page.getByRole('button', { name: new RegExp('menú$') });
    const menuState = await menuButton.getAttribute('aria-expanded');

    await signOutButton(page).click();

    await expect(page.getByRole('status').filter({ hasText: 'Cerrando sesión…' })).toBeVisible();
    await expect(menuButton.click({ timeout: 500 })).rejects.toThrow();
    await page.keyboard.press('Tab');
    await page.keyboard.press('Enter');
    await expect(menuButton).toHaveAttribute('aria-expanded', menuState ?? '');
    release();
    await expect(signInHeading(page)).toBeVisible();
  });

  test('FR-ACC-003 keeps the session and says why when it cannot be closed', async ({ page }) => {
    await simulateSession(page);
    await page.route(logoutUrl, (route) => route.abort('internetdisconnected'));
    await page.goto('/');

    await signOutButton(page).click();

    await expect(page.getByRole('alert')).toContainText('No hay conexión con el servidor.');
    await expect(page).toHaveURL(/\/$/);
    await expect(signOutButton(page)).toBeEnabled();
  });

  test('FR-ACC-003 cannot close the session without connection', async ({ page, context }) => {
    await simulateSession(page);
    await page.goto('/');
    await expect(signOutButton(page)).toBeEnabled();

    await context.setOffline(true);
    await expect(signOutButton(page)).toBeDisabled();
    await context.setOffline(false);
    await expect(signOutButton(page)).toBeEnabled();
  });
});
