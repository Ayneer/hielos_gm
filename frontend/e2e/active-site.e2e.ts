import { expect, test, type BrowserContext, type Page, type Route } from '@playwright/test';
import { simulateSession, type SessionSite } from './support/session';

// FR-ORG-002: the selector of the active site, always visible in the header, and the change of
// site (ADR-011). The API is simulated with page.route, with the answers of the OpenAPI contract:
// each site has its own storage locations, and every request on them must carry the active site
// in X-Site-Id. The active site is kept per tab, so a reload keeps it and another tab may work in
// another site. Each test runs on a computer and on a phone (playwright.config.ts).

interface StorageLocationDto {
  id: string;
  siteId: string;
  name: string;
  inventoryUnit: 'KG';
  capacity: string;
  status: 'ACTIVE';
  version: number;
}

const north: SessionSite = { id: '1f0c2a4e-0000-4000-8000-000000000001', name: 'Sede norte' };
const south: SessionSite = { id: '1f0c2a4e-0000-4000-8000-000000000002', name: 'Sede sur' };

function storageLocation(siteId: string, name: string, capacity: string): StorageLocationDto {
  return {
    id: `${siteId}-${name}`,
    siteId,
    name,
    inventoryUnit: 'KG',
    capacity,
    status: 'ACTIVE',
    version: 0,
  };
}

function problem(route: Route, status: number, code: string, detail: string) {
  return route.fulfill({
    status,
    contentType: 'application/problem+json',
    body: JSON.stringify({ type: 'about:blank', title: 'Error', status, detail, code }),
  });
}

/**
 * The backend of the storage locations, separated by site, for every page of the context; it
 * keeps the active site that each request carried.
 */
async function simulateStorageLocations(context: BrowserContext) {
  const bySite = new Map<string, StorageLocationDto[]>([
    [north.id, [storageLocation(north.id, 'Congelador norte', '1500.000')]],
    [south.id, [storageLocation(south.id, 'Cámara sur', '204.500')]],
  ]);
  const received: { method: string; siteId: string | null }[] = [];

  await context.route('**/api/v1/storage-locations', async (route) => {
    const request = route.request();
    const siteId = await request.headerValue('X-Site-Id');
    received.push({ method: request.method(), siteId });
    if (siteId === null) {
      return problem(route, 400, 'ACTIVE_SITE_REQUIRED', 'Elige la sede.');
    }
    const locations = bySite.get(siteId);
    if (locations === undefined) {
      return problem(route, 404, 'RESOURCE_NOT_FOUND', 'No encontramos lo que buscas.');
    }
    if (request.method() === 'GET') {
      return route.fulfill({ json: { data: locations } });
    }
    const body = request.postDataJSON() as { name: string; capacity: string };
    const created = storageLocation(siteId, body.name, `${body.capacity}`);
    locations.push(created);
    return route.fulfill({ status: 201, json: { data: created } });
  });

  return received;
}

/** The text of a card of the list: the name of the storage location and, if given, its capacity. */
function row(name: string, capacity = ''): RegExp {
  const escape = (text: string) => text.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  return new RegExp(`^\\s*${escape(name)}\\s*Capacidad ${escape(capacity)}`);
}

function selector(page: Page) {
  return page.getByRole('banner').getByLabel('Sede activa');
}

function newStorageLocationModal(page: Page) {
  return page.getByRole('dialog', { name: 'Nuevo almacenamiento' });
}

/** Height of a box, rounded to hundredths of a pixel: the browser may report 47.99999 for 48. */
async function heightOf(locator: ReturnType<Page['locator']>): Promise<number> {
  return Math.round(((await locator.boundingBox())?.height ?? 0) * 100) / 100;
}

function storageLocationNames(page: Page) {
  return page.getByRole('main').getByRole('listitem');
}

test.describe('FR-ORG-002 active site', () => {
  test('FR-ORG-002 shows the selector of the active site in the header, with the sites of the session', async ({
    page,
  }) => {
    await simulateSession(page, undefined, undefined, [north, south]);

    await page.goto('/');

    await expect(selector(page)).toBeVisible();
    await expect(selector(page)).toHaveValue(north.id);
    await expect(selector(page).locator('option')).toHaveText(['Sede norte', 'Sede sur']);
  });

  test('FR-ORG-002 changing the site shows only the storage locations of the new site', async ({
    page,
    context,
  }) => {
    await simulateSession(page, undefined, undefined, [north, south]);
    const received = await simulateStorageLocations(context);
    await page.goto('/storage-locations');

    await expect(page).toHaveTitle('Almacenamientos · Hielos G&M');
    await expect(storageLocationNames(page)).toHaveText([row('Congelador norte', '1.500 kg')]);

    await selector(page).selectOption(south.id);

    await expect(page.getByText('Sede activa: Sede sur')).toBeVisible();
    await expect(storageLocationNames(page)).toHaveText([row('Cámara sur', '204,5 kg')]);
    expect(received).toEqual([
      { method: 'GET', siteId: north.id },
      { method: 'GET', siteId: south.id },
    ]);
  });

  test('FR-ORG-002 creates a storage location in the active site only', async ({
    page,
    context,
  }) => {
    await simulateSession(page, undefined, undefined, [north, south]);
    const received = await simulateStorageLocations(context);
    await page.goto('/storage-locations');
    await selector(page).selectOption(south.id);
    await expect(storageLocationNames(page)).toHaveText([row('Cámara sur')]);

    await page.getByRole('button', { name: 'Nuevo almacenamiento' }).click();
    const modal = newStorageLocationModal(page);
    await expect(modal).toBeVisible();
    await modal.getByLabel('Nombre del almacenamiento').fill('Congelador 2');
    await modal.getByLabel('Capacidad (kg)').fill('1.200,5');
    await modal.getByRole('button', { name: 'Crear', exact: true }).click();

    await expect(modal).toBeHidden();
    await expect(
      page.getByText('Se creó el almacenamiento Congelador 2 en Sede sur.'),
    ).toBeVisible();
    await expect(storageLocationNames(page)).toHaveText([
      row('Cámara sur'),
      row('Congelador 2', '1.200,5 kg'),
    ]);
    expect(received.filter((request) => request.method === 'POST')).toEqual([
      { method: 'POST', siteId: south.id },
    ]);
    await selector(page).selectOption(north.id);
    await expect(storageLocationNames(page)).toHaveText([row('Congelador norte')]);
  });

  test('FR-ORG-002 closes the modal of a new storage location with Cancel without creating', async ({
    page,
    context,
  }) => {
    await simulateSession(page, undefined, undefined, [north, south]);
    const received = await simulateStorageLocations(context);
    await page.goto('/storage-locations');
    await page.getByRole('button', { name: 'Nuevo almacenamiento' }).click();
    const modal = newStorageLocationModal(page);
    await modal.getByLabel('Nombre del almacenamiento').fill('Congelador 2');

    await modal.getByRole('button', { name: 'Cancelar' }).click();

    await expect(modal).toBeHidden();
    await page.getByRole('button', { name: 'Nuevo almacenamiento' }).click();
    await expect(modal.getByLabel('Nombre del almacenamiento')).toHaveValue('');
    await page.keyboard.press('Escape');
    await expect(modal).toBeHidden();
    expect(received.filter((request) => request.method === 'POST')).toEqual([]);
  });

  test('FR-ORG-002 shows each storage location as a card and edits it from its menu', async ({
    page,
    context,
  }) => {
    await simulateSession(page, undefined, undefined, [north, south]);
    await simulateStorageLocations(context);
    await context.route('**/api/v1/storage-locations/*', async (route) => {
      const body = route.request().postDataJSON() as { name: string; capacity: string };
      return route.fulfill({
        json: { data: { ...storageLocation(north.id, body.name, body.capacity), version: 1 } },
      });
    });
    await page.goto('/storage-locations');
    const card = storageLocationNames(page).first();

    await expect(
      card.getByRole('progressbar', { name: 'Uso de Congelador norte' }),
    ).toHaveAttribute('aria-valuetext', '0 kg de 1.500 kg, 0 %');
    await card.getByRole('button', { name: 'Acciones de Congelador norte' }).click();
    await card.getByRole('button', { name: 'Editar' }).click();
    const modal = page.getByRole('dialog', { name: 'Editar almacenamiento' });
    await expect(modal).toBeVisible();
    await expect(modal.getByLabel('Capacidad (kg)')).toHaveValue('1.500');
    await modal.getByLabel('Capacidad (kg)').fill('1.600');
    await modal.getByRole('button', { name: 'Guardar' }).click();

    await expect(modal).toBeHidden();
    await expect(page.getByText('Se guardó el almacenamiento Congelador norte.')).toBeVisible();
  });

  test('NFR-UX-003 keeps the fields of Bootstrap size with a mouse and of 48 px on a touch screen', async ({
    page,
    context,
    isMobile,
  }) => {
    await simulateSession(page, undefined, undefined, [north, south]);
    await simulateStorageLocations(context);
    await page.goto('/storage-locations');
    await page.getByRole('button', { name: 'Nuevo almacenamiento' }).click();
    const modal = newStorageLocationModal(page);
    const controls = [
      modal.getByLabel('Nombre del almacenamiento'),
      modal.getByLabel('Unidad'),
      modal.getByRole('button', { name: 'Crear', exact: true }),
      page.getByRole('button', { name: 'Nuevo almacenamiento' }),
    ];

    for (const control of controls) {
      if (isMobile) {
        expect(await heightOf(control)).toBeGreaterThanOrEqual(48);
      } else {
        expect(await heightOf(control)).toBeLessThan(48);
      }
    }
  });

  test('FR-ORG-002 keeps the active site of the tab after a reload', async ({ page, context }) => {
    await simulateSession(page, undefined, undefined, [north, south]);
    await simulateStorageLocations(context);
    await page.goto('/storage-locations');
    await selector(page).selectOption(south.id);
    await expect(storageLocationNames(page)).toHaveText([row('Cámara sur')]);

    await page.reload();

    await expect(selector(page)).toHaveValue(south.id);
    await expect(storageLocationNames(page)).toHaveText([row('Cámara sur')]);
  });

  test('FR-ORG-002 lets another tab work in another site', async ({ page, context }) => {
    await simulateSession(page, undefined, undefined, [north, south]);
    await simulateStorageLocations(context);
    await page.goto('/storage-locations');
    await selector(page).selectOption(south.id);
    await expect(storageLocationNames(page)).toHaveText([row('Cámara sur')]);

    const other = await context.newPage();
    await simulateSession(other, undefined, undefined, [north, south]);
    await other.goto('/storage-locations');

    await expect(selector(other)).toHaveValue(north.id);
    await expect(storageLocationNames(other)).toHaveText([row('Congelador norte')]);
    await expect(selector(page)).toHaveValue(south.id);
  });

  test('FR-ORG-002 asks to create a site when the user sees none', async ({ page, context }) => {
    await simulateSession(page, undefined, undefined, []);
    const received = await simulateStorageLocations(context);

    await page.goto('/storage-locations');

    await expect(selector(page)).toBeDisabled();
    await expect(selector(page).locator('option')).toHaveText(['Sin sedes']);
    await expect(page.getByText('Aún no hay sedes.')).toBeVisible();
    await expect(page.getByRole('main').getByRole('link', { name: 'Sedes' })).toHaveAttribute(
      'href',
      '/sites',
    );
    expect(received).toEqual([]);
  });
});
