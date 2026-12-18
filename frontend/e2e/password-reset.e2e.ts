import { expect, test, type Page, type Request } from '@playwright/test';
import { readBrowserStorage } from './support/browser-storage';
import { simulateNoSession } from './support/session';

// FR-ACC-002 and FR-ACC-009: create or reset a password with the link of the email, and ask for a
// new link. The API is simulated with page.route, with the answers of the OpenAPI contract, and
// without a session in force (FR-ACC-003). Each test runs on a computer and on a phone
// (playwright.config.ts).

test.beforeEach(({ page }) => simulateNoSession(page));

const token = 'q9Vx3mLr8TzK2pWb7NcY5hJd4FgS6aEu1oIyR0tUkXw';
const secret = 'Hielo-2026 secreto';
const resetUrl = '**/api/v1/auth/password-reset';
const recoveryUrl = '**/api/v1/auth/password-recovery';

function problem(code: string, detail: string) {
  return {
    status: 400,
    contentType: 'application/problem+json',
    body: JSON.stringify({ type: 'about:blank', title: 'Error', status: 400, detail, code }),
  };
}

function passwordField(page: Page) {
  return page.getByLabel('Nueva contraseña', { exact: true });
}

function confirmationField(page: Page) {
  return page.getByLabel('Repite la contraseña', { exact: true });
}

function saveButton(page: Page) {
  return page.getByRole('button', { name: 'Guardar contraseña' });
}

async function typePassword(page: Page, password: string, confirmation = password) {
  await passwordField(page).fill(password);
  await confirmationField(page).fill(confirmation);
}

async function noHorizontalScroll(page: Page) {
  const widths = await page.evaluate(() => ({
    content: document.documentElement.scrollWidth,
    viewport: document.documentElement.clientWidth,
  }));
  expect(widths.content).toBeLessThanOrEqual(widths.viewport);
}

test.describe('FR-ACC-002 reset the password with the link', () => {
  test('FR-ACC-002 saves a valid password and leaves nothing of it in the browser', async ({
    page,
  }) => {
    const sent: Request[] = [];
    await page.route(resetUrl, async (route) => {
      sent.push(route.request());
      await route.fulfill({ status: 204 });
    });
    await page.goto(`/auth/reset-password?token=${token}`);

    await expect(page.getByRole('heading', { name: 'Restablece tu contraseña' })).toBeVisible();
    await typePassword(page, secret);
    await saveButton(page).click();

    await expect(
      page.getByText('Tu contraseña quedó guardada. Ya puedes iniciar sesión.'),
    ).toBeVisible();
    expect(sent).toHaveLength(1);
    expect(sent[0].postDataJSON()).toEqual({ token, password: secret });
    expect(sent[0].headers()['idempotency-key']).toBeUndefined();
    const storage = await readBrowserStorage(page);
    expect(Object.values(storage).flat().join('\n')).not.toContain(secret);
    await noHorizontalScroll(page);
  });

  test('FR-ACC-002 marks each rule while typing and saves only a valid, repeated password', async ({
    page,
  }) => {
    await page.goto(`/auth/reset-password?token=${token}`);
    const rules = page.getByRole('list', { name: 'Reglas de la contraseña' });

    await expect(rules.getByRole('listitem')).toHaveText(
      [
        'Entre 8 y 128 caracteres',
        'Una letra mayúscula',
        'Una letra minúscula',
        'Un número',
        'Un carácter especial',
      ].map((rule) => new RegExp(rule)),
    );
    await expect(saveButton(page)).toBeDisabled();

    await passwordField(page).fill('hielo');
    await expect(
      rules.getByRole('listitem').filter({ hasText: 'Una letra minúscula' }),
    ).toHaveAttribute('data-met', 'true');
    await expect(rules.getByRole('listitem').filter({ hasText: 'Un número' })).toHaveAttribute(
      'data-met',
      'false',
    );
    await expect(saveButton(page)).toBeDisabled();

    await typePassword(page, secret, `${secret}!`);
    await expect(page.getByText('Las contraseñas no coinciden.')).toBeVisible();
    await expect(saveButton(page)).toBeDisabled();

    await confirmationField(page).fill(secret);
    await expect(page.getByText('Las contraseñas no coinciden.')).toBeHidden();
    await expect(saveButton(page)).toBeEnabled();
  });

  test('FR-ACC-002 shows and hides the typed password', async ({ page }) => {
    await page.goto(`/auth/reset-password?token=${token}`);
    await passwordField(page).fill(secret);

    await expect(passwordField(page)).toHaveAttribute('type', 'password');
    await page.getByRole('button', { name: 'Mostrar contraseña' }).first().click();
    await expect(passwordField(page)).toHaveAttribute('type', 'text');
    await page.getByRole('button', { name: 'Ocultar contraseña' }).first().click();
    await expect(passwordField(page)).toHaveAttribute('type', 'password');
  });

  for (const [code, detail] of [
    ['PASSWORD_LINK_EXPIRED', 'Este enlace ya venció. Pide uno nuevo con "Olvidé mi contraseña".'],
    ['PASSWORD_LINK_INVALID', 'Este enlace no es válido o ya se usó. Pide uno nuevo.'],
  ]) {
    test(`FR-ACC-002 shows the message of a ${code} link and offers a new one`, async ({
      page,
    }) => {
      await page.route(resetUrl, (route) => route.fulfill(problem(code, detail)));
      await page.goto(`/auth/reset-password?token=${token}`);
      await typePassword(page, secret);

      await saveButton(page).click();

      await expect(page.getByText(detail)).toBeVisible();
      await expect(passwordField(page)).toBeHidden();
      await page.getByRole('link', { name: 'Pedir un enlace nuevo' }).click();
      await expect(page).toHaveURL(/\/auth\/forgot-password$/);
    });
  }

  test('FR-ACC-002 keeps what was typed when the backend rejects the password', async ({
    page,
  }) => {
    const detail = 'La contraseña no cumple las reglas: debe tener un carácter especial.';
    await page.route(resetUrl, (route) => route.fulfill(problem('PASSWORD_TOO_WEAK', detail)));
    await page.goto(`/auth/reset-password?token=${token}`);
    await typePassword(page, secret);

    await saveButton(page).click();

    await expect(page.getByText(detail)).toBeVisible();
    await expect(passwordField(page)).toHaveValue(secret);
    await expect(confirmationField(page)).toHaveValue(secret);
  });

  test('FR-ACC-002 rejects a link without token without calling the backend', async ({ page }) => {
    let called = false;
    await page.route(resetUrl, async (route) => {
      called = true;
      await route.fulfill({ status: 204 });
    });

    await page.goto('/auth/reset-password');

    await expect(
      page.getByText('Este enlace no es válido. Pide uno nuevo con "Olvidé mi contraseña".'),
    ).toBeVisible();
    await expect(passwordField(page)).toBeHidden();
    expect(called).toBe(false);
  });

  test('FR-ACC-002 never shows the password as saved without connection', async ({
    page,
    context,
  }) => {
    await page.route(resetUrl, (route) => route.abort('internetdisconnected'));
    await page.goto(`/auth/reset-password?token=${token}`);
    await typePassword(page, secret);

    await saveButton(page).click();

    await expect(
      page.getByText('No hay conexión con el servidor.', { exact: false }),
    ).toBeVisible();
    await expect(page.getByText('Tu contraseña quedó guardada.', { exact: false })).toBeHidden();
    await expect(passwordField(page)).toHaveValue(secret);

    await context.setOffline(true);
    await expect(
      page.getByText('Sin conexión a internet. Nada se guardará hasta que vuelva la conexión.'),
    ).toBeVisible();
    await expect(saveButton(page)).toBeDisabled();
    await context.setOffline(false);
    await expect(saveButton(page)).toBeEnabled();
  });
});

test.describe('FR-ACC-009 create the first password with the link', () => {
  test('FR-ACC-009 saves the password of the initial administrator', async ({ page }) => {
    const sent: Request[] = [];
    await page.route(resetUrl, async (route) => {
      sent.push(route.request());
      await route.fulfill({ status: 204 });
    });
    await page.goto(`/auth/create-password?token=${token}`);

    await expect(page.getByRole('heading', { name: 'Crea tu contraseña' })).toBeVisible();
    await typePassword(page, secret);
    await saveButton(page).click();

    await expect(
      page.getByText('Tu contraseña quedó guardada. Ya puedes iniciar sesión.'),
    ).toBeVisible();
    expect(sent[0].postDataJSON()).toEqual({ token, password: secret });
  });

  test('FR-ACC-009 shows the message of an invalid link', async ({ page }) => {
    const detail = 'Este enlace no es válido o ya se usó. Pide uno nuevo.';
    await page.route(resetUrl, (route) => route.fulfill(problem('PASSWORD_LINK_INVALID', detail)));
    await page.goto(`/auth/create-password?token=${token}`);
    await typePassword(page, secret);

    await saveButton(page).click();

    await expect(page.getByText(detail)).toBeVisible();
    await expect(page.getByRole('link', { name: 'Pedir un enlace nuevo' })).toBeVisible();
  });
});

test.describe('FR-ACC-002 ask for a new link', () => {
  const answer =
    'Si el correo tiene una cuenta en Hielos G&M, te enviamos un enlace para crear una contraseña nueva. Vence en 30 minutos.';

  function emailField(page: Page) {
    return page.getByLabel('Correo', { exact: true });
  }

  function sendButton(page: Page) {
    return page.getByRole('button', { name: 'Enviar enlace' });
  }

  test('FR-ACC-002 sends the email and shows the same answer for any account', async ({ page }) => {
    const sent: Request[] = [];
    await page.route(recoveryUrl, async (route) => {
      sent.push(route.request());
      await route.fulfill({ status: 202 });
    });
    await page.goto('/auth/forgot-password');

    await expect(page.getByRole('heading', { name: 'Recupera tu contraseña' })).toBeVisible();
    await emailField(page).fill('  ana@hielosgm.co ');
    await sendButton(page).click();

    await expect(page.getByText(answer)).toBeVisible();
    expect(sent[0].postDataJSON()).toEqual({ email: 'ana@hielosgm.co' });
    await noHorizontalScroll(page);
  });

  test('FR-ACC-002 asks for an email with the form name@domain.tld', async ({ page }) => {
    await page.goto('/auth/forgot-password');

    await expect(sendButton(page)).toBeDisabled();
    await emailField(page).fill('ana@hielosgm');
    await expect(page.getByText('Escribe un correo con la forma nombre@dominio.co.')).toBeVisible();
    await expect(sendButton(page)).toBeDisabled();
    await emailField(page).fill('ana@hielosgm.co');
    await expect(sendButton(page)).toBeEnabled();
  });

  test('FR-ACC-002 keeps the email when the request fails', async ({ page }) => {
    await page.route(recoveryUrl, (route) => route.abort('internetdisconnected'));
    await page.goto('/auth/forgot-password');
    await emailField(page).fill('ana@hielosgm.co');

    await sendButton(page).click();

    await expect(
      page.getByText('No hay conexión con el servidor.', { exact: false }),
    ).toBeVisible();
    await expect(page.getByText(answer)).toBeHidden();
    await expect(emailField(page)).toHaveValue('ana@hielosgm.co');
  });
});
