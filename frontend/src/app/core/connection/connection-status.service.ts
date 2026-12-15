// NFR-UX-003: whether the browser has a connection, as a read-only signal. The MVP needs a
// connection (SPEC), so the layout warns while there is none and a page may disable its Save
// button. A request that fails anyway still arrives as NETWORK_ERROR (NFR-UX-001) and is never
// shown as saved. The browser can report online without reaching the server; offline is reliable.

import { DestroyRef, Injectable, inject, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class ConnectionStatusService {
  private readonly status = signal(navigator.onLine);

  /** True while the browser has a connection. */
  readonly online = this.status.asReadonly();

  constructor() {
    const goOnline = (): void => this.status.set(true);
    const goOffline = (): void => this.status.set(false);
    window.addEventListener('online', goOnline);
    window.addEventListener('offline', goOffline);
    inject(DestroyRef).onDestroy(() => {
      window.removeEventListener('online', goOnline);
      window.removeEventListener('offline', goOffline);
    });
  }
}
