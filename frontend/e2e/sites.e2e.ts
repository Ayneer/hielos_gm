import { expect, test, type Page, type Route } from '@playwright/test';
import { simulateSession } from './support/session';

// FR-ORG-003: only the Administrator of the organization creates and edits sites. The option of
// the menu is hidden from anyone else, and /sites sends them back to the main screen. The API is
// simulated with page.route, with the answers of the OpenAPI contract: a small list of sites in
// memory, ordered by name, whose names are unique without telling capitals apart. Each test runs
// on a computer and on a phone (playwright.config.ts).

interface SiteDto {
  id: string;
  name: string;
  status: 'ACTIVE';
  version: number;
}

const taken = 'Ya existe una sede con ese nombre. Escribe otro.';
const changed = 'Otra persona cambió estos datos. Vuelve a cargarlos e intenta de nuevo.';

function problem(route: Route, status: number, code: string, title: string, detail: string) {
  return route.fulfill({
    status,
    contentType: 'application/problem+json',
    body: JSON.stringify({ type: 'about:blank', title, status, detail, code }),
  });
}

/** The backend of the sites, with the sites given; it keeps the requests it received. */
async function simulateSites(page: Page, sites: SiteDto[]) {
  const received: { method: string; body: unknown; idempotencyKey: string | null }[] = [];
  const sorted = () => [...sites].sort((a, b) => a.name.localeCompare(b.name, 'es'));
  const nameTaken = (name: string, id?: string) =>
    sites.some((site) => site.id !== id && site.name.toLowerCase() === name.toLowerCase());

  await page.route('**/api/v1/sites', async (route) => {
    const request = route.request();
    if (request.method() === 'GET') {
      return route.fulfill({ json: { data: sorted() } });
    }
    const body = request.postDataJSON() as { name: string };
    received.push({
      method: 'POST',
      body,
      idempotencyKey: await request.headerValue('Idempotency-Key'),
    });
    if (nameTaken(body.name)) {
      return problem(route, 409, 'SITE_NAME_TAKEN', 'Nombre de sede repetido', taken);
    }
    const site: SiteDto = {
      id: `s-${sites.length + 1}`,
      name: body.name,
      status: 'ACTIVE',
      version: 0,
    };
    sites.push(site);
    return route.fulfill({ status: 201, json: { data: site } });
  });

  await page.route('**/api/v1/sites/*', async (route) => {
    const request = route.request();
    const body = request.postDataJSON() as { name: string; version: number };
    received.push({
      method: 'PUT',
      body,
      idempotencyKey: await request.headerValue('Idempotency-Key'),
    });
    const site = sites.find((candidate) => request.url().endsWith(`/sites/${candidate.id}`));
    if (site === undefined) {
      return route.fulfill({ status: 404 });
    }
    if (site.version !== body.version) {
      return problem(route, 409, 'CONCURRENT_MODIFICATION', 'Conflicto', changed);
    }
    if (nameTaken(body.name, site.id)) {
      return problem(route, 409, 'SITE_NAME_TAKEN', 'Nombre de sede repetido', taken);
    }
    site.name = body.name;
    site.version++;
    return route.fulfill({ json: { data: site } });
  });

  return received;
}

async function openMenu(page: Page) {
  const menuButton = page.getByRole('button', { name: 'Abrir menú' });
  if (await menuButton.isVisible()) {
    await menuButton.click();
  }
}

function menu(page: Page) {
  return page.getByRole('navigation', { name: 'Menú principal' });
}

function siteNames(page: Page) {
  return page.getByRole('main').getByRole('listitem');
}

test.describe('FR-ORG-003 sites of the organization', () => {
  test('FR-ORG-003 shows Sedes to the Administrator and opens the list of sites', async ({
    page,
  }) => {
    await simulateSession(page);
    await simulateSites(page, [
      { id: 's-1', name: 'Sede principal', status: 'ACTIVE', version: 0 },
    ]);

    await page.goto('/');
    await openMenu(page);
    await menu(page).getByRole('link', { name: 'Sedes' }).click();

    await expect(page).toHaveURL(/\/sites$/);
    await expect(page).toHaveTitle('Sedes · Hielos G&M');
    await expect(page.getByRole('heading', { name: 'Sedes', level: 2 })).toBeVisible();
    await expect(siteNames(page)).toContainText(['Sede principal']);
    await expect(siteNames(page).first()).toContainText('Activa');
  });

  test('FR-ORG-003 creates a site once, with an idempotency key, and lists it by name', async ({
    page,
  }) => {
    await simulateSession(page);
    const received = await simulateSites(page, [
      { id: 's-1', name: 'Sede principal', status: 'ACTIVE', version: 0 },
    ]);
    await page.goto('/sites');

    await page.getByLabel('Nombre de la nueva sede').fill('  Bodega norte ');
    await page.getByRole('button', { name: 'Crear sede' }).click();

    await expect(page.getByText('Se creó la sede Bodega norte.')).toBeVisible();
    await expect(page.getByLabel('Nombre de la nueva sede')).toHaveValue('');
    await expect(siteNames(page)).toContainText(['Bodega norte', 'Sede principal']);
    expect(received).toHaveLength(1);
    expect(received[0].body).toEqual({ name: 'Bodega norte' });
    expect(received[0].idempotencyKey).toMatch(/^[0-9a-f-]{36}$/);
  });

  test('FR-ORG-003 keeps the name and says why when another site already has it', async ({
    page,
  }) => {
    await simulateSession(page);
    await simulateSites(page, [
      { id: 's-1', name: 'Sede principal', status: 'ACTIVE', version: 0 },
    ]);
    await page.goto('/sites');

    await page.getByLabel('Nombre de la nueva sede').fill('SEDE PRINCIPAL');
    await page.getByRole('button', { name: 'Crear sede' }).click();

    await expect(page.getByText(taken)).toBeVisible();
    await expect(page.getByLabel('Nombre de la nueva sede')).toHaveValue('SEDE PRINCIPAL');
    await expect(siteNames(page)).toHaveCount(1);
  });

  test('FR-ORG-003 renames a site with the version it read', async ({ page }) => {
    await simulateSession(page);
    const received = await simulateSites(page, [
      { id: 's-1', name: 'Sede principal', status: 'ACTIVE', version: 2 },
    ]);
    await page.goto('/sites');

    await page.getByRole('button', { name: 'Editar Sede principal' }).click();
    await page.getByLabel('Nombre de la sede', { exact: true }).fill('Sede centro');
    await page.getByRole('button', { name: 'Guardar' }).click();

    await expect(page.getByText('Se guardó la sede Sede centro.')).toBeVisible();
    await expect(siteNames(page)).toContainText(['Sede centro']);
    await expect(siteNames(page).first()).toContainText('Activa');
    expect(received).toEqual([
      { method: 'PUT', body: { name: 'Sede centro', version: 2 }, idempotencyKey: null },
    ]);
  });

  test('FR-ORG-003 shows the current data when someone else changed the site', async ({ page }) => {
    await simulateSession(page);
    const sites: SiteDto[] = [{ id: 's-1', name: 'Sede principal', status: 'ACTIVE', version: 0 }];
    await simulateSites(page, sites);
    await page.goto('/sites');

    await page.getByRole('button', { name: 'Editar Sede principal' }).click();
    // Someone else renames it meanwhile.
    sites[0].name = 'Sede del centro';
    sites[0].version = 1;
    await page.getByLabel('Nombre de la sede', { exact: true }).fill('Sede centro');
    await page.getByRole('button', { name: 'Guardar' }).click();

    await expect(page.getByText(changed)).toBeVisible();
    await expect(page.getByLabel('Nombre de la sede', { exact: true })).toBeHidden();
    await expect(siteNames(page)).toContainText(['Sede del centro']);
  });

  test('FR-ORG-003 hides Sedes from a user without the role and keeps /sites closed', async ({
    page,
  }) => {
    await simulateSession(page, undefined, [
      { name: 'SELLER', scope: 'SITE', siteId: '3c1d5e7f-9a2b-4c6d-8e0f-1a2b3c4d5e6f' },
    ]);
    let sitesRequested = false;
    await page.route('**/api/v1/sites**', (route) => {
      sitesRequested = true;
      return route.abort();
    });

    await page.goto('/');
    await openMenu(page);
    await expect(menu(page).getByRole('link', { name: 'Inicio' })).toBeVisible();
    await expect(menu(page).getByRole('link', { name: 'Sedes' })).toHaveCount(0);

    await page.goto('/sites');

    await expect(page).toHaveURL(/\/$/);
    await expect(page.getByRole('heading', { name: 'Sedes' })).toHaveCount(0);
    expect(sitesRequested).toBe(false);
  });
});
