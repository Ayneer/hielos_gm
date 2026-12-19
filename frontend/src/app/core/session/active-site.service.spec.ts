import { signal, WritableSignal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { VisibleSite } from '../../shared/model/visible-site.model';
import { UserSession } from '../../shared/model/user-session.model';
import { BrowserStorageKey, BrowserStorageService } from '../storage/browser-storage.service';
import { ActiveSiteService } from './active-site.service';
import { CurrentSessionService } from './current-session.service';

// FR-ORG-002: the site in which the user works in this tab, chosen in the selector of the main
// layout among the sites of the session (ADR-011). It is kept in the storage of the tab, so a
// reload keeps it and another tab may work in another site; a site that the session no longer
// has is never used. Without a choice, the first site by name is the active one.

const north = new VisibleSite('s-1', 'Sede norte');
const south = new VisibleSite('s-2', 'Sede sur');
const expiresAt = new Date('2026-12-20T13:41:00-05:00');

function sessionWith(...sites: VisibleSite[]): UserSession {
  return new UserSession('u-1', 'Ana Gómez', 'admin@hielosgm.co', [], expiresAt, sites);
}

describe('FR-ORG-002 ActiveSiteService', () => {
  let session: WritableSignal<UserSession | null>;
  let storage: BrowserStorageService;

  function service(): ActiveSiteService {
    return TestBed.inject(ActiveSiteService);
  }

  beforeEach(() => {
    sessionStorage.clear();
    session = signal<UserSession | null>(null);
    TestBed.configureTestingModule({
      providers: [{ provide: CurrentSessionService, useValue: { session } }],
    });
    storage = TestBed.inject(BrowserStorageService);
  });

  afterEach(() => sessionStorage.clear());

  it('FR-ORG-002 has no active site before the session is read', () => {
    expect(service().sites()).toEqual([]);
    expect(service().activeSite()).toBeNull();
  });

  it('FR-ORG-002 lists the sites of the session for the selector', () => {
    session.set(sessionWith(north, south));

    expect(service().sites()).toEqual([north, south]);
  });

  it('FR-ORG-002 starts in the first site by name when nothing was chosen in the tab', () => {
    session.set(sessionWith(north, south));

    expect(service().activeSite()).toBe(north);
  });

  it('FR-ORG-002 starts in the only site when the user sees one', () => {
    session.set(sessionWith(south));

    expect(service().activeSite()).toBe(south);
  });

  it('FR-ORG-002 has no active site when the user sees no site', () => {
    session.set(sessionWith());

    expect(service().activeSite()).toBeNull();
  });

  it('FR-ORG-002 changes the active site and keeps it in the storage of the tab', () => {
    session.set(sessionWith(north, south));

    service().choose(south.id);

    expect(service().activeSite()).toBe(south);
    expect(storage.read(BrowserStorageKey.ACTIVE_SITE_ID)).toBe(south.id);
  });

  it('FR-ORG-002 ignores a site that the session does not have', () => {
    session.set(sessionWith(north, south));

    service().choose('s-9');

    expect(service().activeSite()).toBe(north);
    expect(storage.read(BrowserStorageKey.ACTIVE_SITE_ID)).toBeNull();
  });

  it('FR-ORG-002 keeps the site of the tab after a reload', () => {
    storage.write(BrowserStorageKey.ACTIVE_SITE_ID, south.id);

    session.set(sessionWith(north, south));

    expect(service().activeSite()).toBe(south);
  });

  it('FR-ORG-002 does not use a kept site that the session no longer has', () => {
    storage.write(BrowserStorageKey.ACTIVE_SITE_ID, 's-9');

    session.set(sessionWith(north, south));

    expect(service().activeSite()).toBe(north);
  });

  it('FR-ORG-002 keeps the chosen site when the session is read again with a new site', () => {
    session.set(sessionWith(north, south));
    service().choose(south.id);
    const east = new VisibleSite('s-3', 'Sede este');

    session.set(sessionWith(east, north, south));

    expect(service().activeSite()).toBe(south);
    expect(service().sites()).toHaveLength(3);
  });

  it('FR-ORG-002 moves to the first site when the chosen one leaves the session', () => {
    session.set(sessionWith(north, south));
    service().choose(south.id);

    session.set(sessionWith(north));

    expect(service().activeSite()).toBe(north);
  });

  it('FR-ORG-002 reads the storage again with the next session, which signing out cleared', () => {
    session.set(sessionWith(north, south));
    service().choose(south.id);

    session.set(null);
    storage.clear();
    session.set(sessionWith(north, south));

    expect(service().activeSite()).toBe(north);
  });

  it('FR-ORG-002 tells when the site of the request is the active one', () => {
    session.set(sessionWith(north, south));

    expect(service().siteIdForRequest()).toBe(north.id);
    session.set(sessionWith());
    expect(service().siteIdForRequest()).toBeNull();
  });

  it('FR-ORG-002 stays locked while a change of the active site is being saved', () => {
    const first = service().startSiteWrite();
    const second = service().startSiteWrite();

    expect(service().locked()).toBe(true);
    first();
    first();
    expect(service().locked()).toBe(true);
    second();
    expect(service().locked()).toBe(false);
  });

  it('FR-ORG-002 tells each change of the active site, once per site', () => {
    const seen: (string | null)[] = [];
    service().changes.subscribe((site) => seen.push(site?.name ?? null));
    TestBed.tick();

    session.set(sessionWith(north, south));
    TestBed.tick();
    session.set(sessionWith(north, south));
    TestBed.tick();
    service().choose(south.id);
    TestBed.tick();
    session.set(sessionWith(north, new VisibleSite(south.id, 'Sede sur 2')));
    TestBed.tick();

    expect(seen).toEqual([null, 'Sede norte', 'Sede sur', 'Sede sur 2']);
  });
});
