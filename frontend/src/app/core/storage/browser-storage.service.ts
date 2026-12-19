// NFR-SEC-001: the only door of the application to the browser storage (ADR-001, section 2). It
// keeps, in the sessionStorage of the tab, only the values of the keys declared below, which are
// never sensitive: no password and no token, which lives in the HttpOnly cookie (ADR-009). ESLint
// forbids the browser storage anywhere else in src/app.
// FR-ORG-002: the first key is the active site of the tab (ADR-011). sessionStorage keeps it on
// reload and gives each tab its own value, so two tabs can work in different sites; it is cleared
// when the tab closes or the session ends. If the browser refuses the storage, the application
// works as if it were empty.

import { Injectable } from '@angular/core';

/** The closed list of keys that the application keeps in the browser storage. */
export enum BrowserStorageKey {
  /** The id of the active site of the tab (FR-ORG-002). */
  ACTIVE_SITE_ID = 'hielos-gm.active-site-id',
}

@Injectable({ providedIn: 'root' })
export class BrowserStorageService {
  /** The value kept under the key, or null when there is none or the storage is refused. */
  read(key: BrowserStorageKey): string | null {
    try {
      return sessionStorage.getItem(key);
    } catch {
      return null;
    }
  }

  /** Keeps the value under the key; a refused storage keeps nothing. */
  write(key: BrowserStorageKey, value: string): void {
    try {
      sessionStorage.setItem(key, value);
    } catch {
      // The browser refuses the storage: the value lives only while the page is open.
    }
  }

  /** Removes every declared key and nothing else. */
  clear(): void {
    for (const key of Object.values(BrowserStorageKey)) {
      try {
        sessionStorage.removeItem(key);
      } catch {
        // The browser refuses the storage: there is nothing to remove.
      }
    }
  }
}
