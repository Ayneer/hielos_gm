import type { Page } from '@playwright/test';

// NFR-SEC-001: everything a page left in the browser, as text, grouped by storage. A test types
// a password and then checks that it appears in none of them. FR-ACC-001 and FR-ACC-002 reuse it
// with their forms.

export interface BrowserStorageContents {
  localStorage: string[];
  sessionStorage: string[];
  cookies: string[];
  indexedDb: string[];
  cacheStorage: string[];
}

/** Reads the keys and values of every browser storage that the page can reach. */
export async function readBrowserStorage(page: Page): Promise<BrowserStorageContents> {
  const cookies = await page.context().cookies();
  const inPage = await page.evaluate(async () => {
    function entries(storage: Storage): string[] {
      return Object.keys(storage).flatMap((key) => [key, storage.getItem(key) ?? '']);
    }

    function text(value: unknown): string {
      return typeof value === 'string' ? value : JSON.stringify(value);
    }

    function request<T>(action: IDBRequest<T>): Promise<T> {
      return new Promise((resolve, reject) => {
        action.onsuccess = () => resolve(action.result);
        action.onerror = () => reject(action.error);
      });
    }

    async function indexedDbEntries(): Promise<string[]> {
      const found: string[] = [];
      for (const { name } of await indexedDB.databases()) {
        if (!name) {
          continue;
        }
        const database = await request(indexedDB.open(name));
        for (const storeName of Array.from(database.objectStoreNames)) {
          const store = database.transaction(storeName, 'readonly').objectStore(storeName);
          const keys = await request(store.getAllKeys());
          const values = await request(store.getAll());
          found.push(name, storeName, ...keys.map(text), ...values.map(text));
        }
        database.close();
      }
      return found;
    }

    async function cacheEntries(): Promise<string[]> {
      const found: string[] = [];
      for (const cacheName of await caches.keys()) {
        const cache = await caches.open(cacheName);
        for (const cached of await cache.keys()) {
          const response = await cache.match(cached);
          found.push(cacheName, cached.url, (await response?.text()) ?? '');
        }
      }
      return found;
    }

    return {
      localStorage: entries(localStorage),
      sessionStorage: entries(sessionStorage),
      indexedDb: await indexedDbEntries(),
      cacheStorage: await cacheEntries(),
    };
  });
  return {
    localStorage: inPage.localStorage,
    sessionStorage: inPage.sessionStorage,
    cookies: cookies.flatMap((cookie) => [cookie.name, cookie.value]),
    indexedDb: inPage.indexedDb,
    cacheStorage: inPage.cacheStorage,
  };
}
