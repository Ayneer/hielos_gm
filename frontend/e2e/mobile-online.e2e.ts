import { expect, test, type Page } from '@playwright/test';
import { readBrowserStorage } from './support/browser-storage';
import { simulateSession } from './support/session';

// NFR-UX-003: the layout fits a phone and a computer, and the application warns while there is no
// connection. Each test runs in both projects of playwright.config.ts: on a computer (desktop)
// and on a phone (mobile, Pixel 7), where `isMobile` is true. The main layout needs a session in
// force (FR-ACC-003).

const minimumTouchTarget = 48;
// Width of the collapsed sidebar on a computer: the icons and their padding.
const railWidth = 80;
// Width of the open sidebar on a computer (16rem).
const sidebarWidth = 256;
const offlineText = 'Sin conexión a internet. Nada se guardará hasta que vuelva la conexión.';

function menuButton(page: Page) {
  return page.getByRole('button', { name: new RegExp('menú$') });
}

function mainMenu(page: Page) {
  return page.getByRole('navigation', { name: 'Menú principal' });
}

function startLink(page: Page) {
  return mainMenu(page).getByRole('link', { name: 'Inicio' });
}

async function widthOf(locator: ReturnType<Page['locator']>): Promise<number> {
  return (await locator.boundingBox())?.width ?? 0;
}

// Rounded to hundredths of a pixel: the browser may report 47.99999 for a box of 48 px.
async function heightOf(locator: ReturnType<Page['locator']>): Promise<number> {
  return Math.round(((await locator.boundingBox())?.height ?? 0) * 100) / 100;
}

test.describe('NFR-UX-003 layout for phone and computer', () => {
  test.beforeEach(({ page }) => simulateSession(page));

  test('NFR-UX-003 shows a hamburger button of touch size on every screen', async ({ page }) => {
    await page.goto('/');

    await expect(menuButton(page)).toBeVisible();
    await expect(menuButton(page).locator('svg')).toBeVisible();
    await expect(menuButton(page)).toHaveText('');
    expect(await heightOf(menuButton(page))).toBeGreaterThanOrEqual(minimumTouchTarget);
  });

  test('NFR-UX-003 opens and closes the menu as fits the screen', async ({ page, isMobile }) => {
    await page.goto('/');

    if (isMobile) {
      // Phone: the menu starts closed, opens as a list and closes after choosing an option.
      await expect(mainMenu(page)).toBeHidden();
      await expect(menuButton(page)).toHaveAccessibleName('Abrir menú');

      await menuButton(page).tap();

      await expect(mainMenu(page)).toBeVisible();
      await expect(menuButton(page)).toHaveAccessibleName('Cerrar menú');
      expect(await heightOf(startLink(page))).toBeGreaterThanOrEqual(minimumTouchTarget);

      await startLink(page).tap();

      await expect(mainMenu(page)).toBeHidden();
      await expect(page).toHaveURL(/\/$/);
    } else {
      // Computer: the sidebar starts open and reaches the bottom of the screen. Collapsed, it
      // stays as a narrow rail with the icon of each option; choosing an option keeps it as it is.
      await expect(mainMenu(page)).toBeVisible();
      await expect(menuButton(page)).toHaveAccessibleName('Cerrar menú');
      // On a slow machine the sidebar may still be widening when the page opens: measure it once
      // it is fully open.
      await expect.poll(() => widthOf(mainMenu(page))).toBeCloseTo(sidebarWidth, 0);
      const menuBox = (await mainMenu(page).boundingBox())!;
      const contentBox = (await page.getByRole('main').boundingBox())!;
      expect(menuBox.x + menuBox.width).toBeLessThanOrEqual(contentBox.x);
      expect(menuBox.y + menuBox.height).toBeGreaterThanOrEqual(page.viewportSize()!.height - 1);
      await expect(startLink(page).locator('svg')).toBeVisible();
      await expect(startLink(page).locator('.app-menu-label')).toBeVisible();

      await menuButton(page).click();

      await expect(menuButton(page)).toHaveAccessibleName('Abrir menú');
      await expect.poll(() => widthOf(mainMenu(page))).toBeLessThanOrEqual(railWidth);
      await expect(mainMenu(page)).toBeVisible();
      await expect(startLink(page).locator('svg')).toBeVisible();
      await expect(startLink(page).locator('.app-menu-label')).toHaveCSS('opacity', '0');
      await expect(startLink(page)).toHaveAccessibleName('Inicio');
      expect(await widthOf(startLink(page))).toBeGreaterThanOrEqual(minimumTouchTarget);
      expect((await page.getByRole('main').boundingBox())!.x).toBeLessThan(contentBox.x);

      await startLink(page).click();
      await expect(menuButton(page)).toHaveAccessibleName('Abrir menú');

      await menuButton(page).click();

      await expect.poll(() => widthOf(mainMenu(page))).toBeCloseTo(sidebarWidth, 0);
      await expect(startLink(page).locator('.app-menu-label')).toHaveCSS('opacity', '1');
    }
  });

  test('NFR-UX-003 animates the menu unless the user asks for less motion', async ({
    page,
    isMobile,
  }) => {
    await page.goto('/');
    if (isMobile) {
      await menuButton(page).tap();
      await expect(mainMenu(page)).not.toHaveCSS('animation-name', 'none');
    } else {
      await expect(mainMenu(page)).toHaveCSS('transition-property', /width/);
      await expect(mainMenu(page)).not.toHaveCSS('transition-duration', '0s');
    }

    await page.emulateMedia({ reducedMotion: 'reduce' });

    await expect(mainMenu(page)).toHaveCSS('animation-name', 'none');
    for (const element of [mainMenu(page), startLink(page).locator('.app-menu-label')]) {
      await expect(element).toHaveCSS('transition-duration', /^0s(, 0s)*$/);
    }
    if (!isMobile) {
      // Also when the sidebar collapses to the rail.
      await menuButton(page).click();
      await expect(startLink(page).locator('.app-menu-label')).toHaveCSS(
        'transition-duration',
        /^0s(, 0s)*$/,
      );
    }
  });

  test('NFR-UX-003 shows the menu options in bold dark text, not as blue links', async ({
    page,
    isMobile,
  }) => {
    await page.goto('/');
    if (isMobile) {
      await menuButton(page).tap();
    }

    const style = await startLink(page).evaluate((link) => {
      const computed = getComputedStyle(link);
      return { weight: Number(computed.fontWeight), color: computed.color };
    });

    expect(style.weight).toBeGreaterThanOrEqual(600);
    expect(style.color).not.toBe('rgb(13, 110, 253)');
  });

  test('NFR-UX-003 lifts the header, the menu and the content with shadows', async ({
    page,
    isMobile,
  }) => {
    await page.goto('/');
    if (isMobile) {
      await menuButton(page).tap();
    }

    const content = page.getByRole('main').locator('.app-surface');
    for (const box of [page.getByRole('banner'), mainMenu(page), content]) {
      await expect(box).not.toHaveCSS('box-shadow', 'none');
    }
  });

  test('NFR-UX-003 fits the width of the screen without horizontal scroll', async ({ page }) => {
    await page.goto('/');
    await expect(page.getByRole('banner')).toBeVisible();

    const widths = await page.evaluate(() => ({
      content: document.documentElement.scrollWidth,
      screen: document.documentElement.clientWidth,
    }));

    expect(widths.content).toBeLessThanOrEqual(widths.screen);
  });
});

test.describe('NFR-UX-003 loss of connection', () => {
  test.beforeEach(({ page }) => simulateSession(page));

  test('NFR-UX-003 warns while there is no connection and stops when it comes back', async ({
    page,
    context,
  }) => {
    await page.goto('/');
    await expect(page.getByRole('status')).not.toContainText(offlineText);

    await context.setOffline(true);

    await expect(page.getByRole('status')).toHaveText(offlineText);
    await expect(page.getByRole('status')).toBeInViewport();

    await context.setOffline(false);

    await expect(page.getByRole('status')).toHaveText('');
  });

  test('NFR-UX-003 keeps the warning at the top of the screen while scrolling', async ({
    page,
    context,
  }) => {
    await page.goto('/');
    // A long screen, as a list of sales will be.
    await page.getByRole('main').evaluate((main) => {
      main.style.minHeight = '300vh';
    });
    await context.setOffline(true);
    await expect(page.getByRole('status')).toHaveText(offlineText);

    await page.mouse.wheel(0, 1500);
    await expect.poll(() => page.evaluate(() => window.scrollY)).toBeGreaterThan(0);

    await expect(page.getByRole('status')).toBeInViewport();
  });

  test('NFR-UX-003 keeps nothing in the browser to send later', async ({ page, context }) => {
    await page.goto('/');
    await context.setOffline(true);
    await expect(page.getByRole('status')).toHaveText(offlineText);
    await context.setOffline(false);
    await expect(page.getByRole('status')).toHaveText('');

    expect(await readBrowserStorage(page)).toEqual({
      localStorage: [],
      sessionStorage: [],
      cookies: [],
      indexedDb: [],
      cacheStorage: [],
    });
    expect(await page.evaluate(() => navigator.serviceWorker.getRegistrations())).toEqual([]);
  });
});
