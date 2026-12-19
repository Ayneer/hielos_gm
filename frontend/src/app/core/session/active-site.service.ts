// FR-ORG-002: the active site of the tab, the one in which the user works (ADR-011). The user
// chooses it in the selector of the main layout among the sites of the session; without a choice,
// or when the chosen site is no longer in the session, it is the first site by name. The choice is
// kept in the storage of the tab (BrowserStorageService), so a reload keeps it and another tab may
// work in another site; the backend keeps nothing of it. activeSiteInterceptor sends it in the
// X-Site-Id header of the requests of a site, and the pages of a site follow its changes. While a
// change on a site is on its way the selector is locked, so the answer belongs to the site shown.

import { computed, inject, Injectable, linkedSignal, signal } from '@angular/core';
import { toObservable } from '@angular/core/rxjs-interop';
import { distinctUntilChanged, Observable } from 'rxjs';
import { VisibleSite } from '../../shared/model/visible-site.model';
import { BrowserStorageKey, BrowserStorageService } from '../storage/browser-storage.service';
import { CurrentSessionService } from './current-session.service';

@Injectable({ providedIn: 'root' })
export class ActiveSiteService {
  private readonly session = inject(CurrentSessionService).session;
  private readonly browserStorage = inject(BrowserStorageService);
  private readonly writes = signal(0);

  /** The site chosen in this tab; read again from the storage each time the session changes. */
  private readonly chosenId = linkedSignal({
    source: this.session,
    computation: () => this.browserStorage.read(BrowserStorageKey.ACTIVE_SITE_ID),
  });

  /** The sites that the user sees, in the order of the backend. */
  readonly sites = computed(() => this.session()?.sites ?? []);

  /** The site in which the user works, or null when the user sees no site. */
  readonly activeSite = computed<VisibleSite | null>(() => {
    const sites = this.sites();
    return sites.find((site) => site.id === this.chosenId()) ?? sites[0] ?? null;
  });

  /** True while a change on a site is on its way: the selector waits for its answer. */
  readonly locked = computed(() => this.writes() > 0);

  /** The active site now and after each change of site or of its name. */
  readonly changes: Observable<VisibleSite | null> = toObservable(this.activeSite).pipe(
    distinctUntilChanged(
      (before, after) => before?.id === after?.id && before?.name === after?.name,
    ),
  );

  /** Makes the site the active one of the tab; a site that the session does not have is ignored. */
  choose(siteId: string): void {
    if (!this.sites().some((site) => site.id === siteId)) {
      return;
    }
    this.chosenId.set(siteId);
    this.browserStorage.write(BrowserStorageKey.ACTIVE_SITE_ID, siteId);
  }

  /** The id that a request of a site sends in X-Site-Id, or null without an active site. */
  siteIdForRequest(): string | null {
    return this.activeSite()?.id ?? null;
  }

  /** Locks the selector until the returned function is called; calling it again does nothing. */
  startSiteWrite(): () => void {
    this.writes.update((count) => count + 1);
    let ended = false;
    return () => {
      if (!ended) {
        ended = true;
        this.writes.update((count) => count - 1);
      }
    };
  }
}
