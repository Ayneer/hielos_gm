import { expect, test } from '@playwright/test';
import { readBrowserStorage } from './support/browser-storage';
import { simulateSession } from './support/session';

// NFR-SEC-001: the password does not stay in the browser storage. Until the forms with a password
// arrive (FR-ACC-001, FR-ACC-002), these tests show that the storage check finds a value in every
// storage, and that the application leaves the storage empty.

const secret = 'Hielo-2026 secreto';

test.describe('NFR-SEC-001 browser storage', () => {
  // The main layout needs a session in force (FR-ACC-003); its token never reaches the storage.
  test.beforeEach(({ page }) => simulateSession(page));

  test('NFR-SEC-001 the storage check finds a value left in each storage', async ({ page }) => {
    await page.goto('/');
    await page.context().addCookies([{ name: 'planted', value: 'secreto', url: page.url() }]);
    await page.evaluate(async (value) => {
      localStorage.setItem('planted', value);
      sessionStorage.setItem('planted', value);
      await new Promise<void>((resolve, reject) => {
        const opening = indexedDB.open('planted');
        opening.onupgradeneeded = () => opening.result.createObjectStore('store');
        opening.onerror = () => reject(opening.error);
        opening.onsuccess = () => {
          const transaction = opening.result.transaction('store', 'readwrite');
          transaction.objectStore('store').put({ password: value }, 'login');
          transaction.oncomplete = () => {
            opening.result.close();
            resolve();
          };
        };
      });
      const cache = await caches.open('planted');
      await cache.put('/planted', new Response(value));
    }, secret);

    const storage = await readBrowserStorage(page);

    expect(storage.localStorage).toContain(secret);
    expect(storage.sessionStorage).toContain(secret);
    expect(storage.cookies).toContain('secreto');
    expect(storage.indexedDb.join('\n')).toContain(secret);
    expect(storage.cacheStorage).toContain(secret);
  });

  test('NFR-SEC-001 the application leaves the browser storage empty', async ({ page }) => {
    await page.goto('/');
    await expect(page.getByRole('banner')).toBeVisible();
    await page.goto('/ruta-que-no-existe');
    await expect(page).toHaveURL(/\/$/);

    expect(await readBrowserStorage(page)).toEqual({
      localStorage: [],
      sessionStorage: [],
      cookies: [],
      indexedDb: [],
      cacheStorage: [],
    });
  });
});
