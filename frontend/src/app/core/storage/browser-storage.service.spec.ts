import { TestBed } from '@angular/core/testing';
import { BrowserStorageKey, BrowserStorageService } from './browser-storage.service';

// NFR-SEC-001 and FR-ORG-002: the only door to the browser storage (ADR-001, section 2). It keeps
// in the sessionStorage of the tab only the values of a closed list of keys, never a password
// nor the token. Today it holds the active site of the tab (ADR-011), so two tabs can work in
// different sites and a reload keeps the site.
describe('FR-ORG-002 BrowserStorageService', () => {
  let storage: BrowserStorageService;

  beforeEach(() => {
    sessionStorage.clear();
    storage = TestBed.inject(BrowserStorageService);
  });

  afterEach(() => {
    sessionStorage.clear();
    jest.restoreAllMocks();
  });

  it('FR-ORG-002 declares only the key of the active site', () => {
    expect(Object.values(BrowserStorageKey)).toEqual(['hielos-gm.active-site-id']);
  });

  it('FR-ORG-002 reads nothing before writing', () => {
    expect(storage.read(BrowserStorageKey.ACTIVE_SITE_ID)).toBeNull();
  });

  it('FR-ORG-002 keeps a value in the storage of the tab', () => {
    storage.write(BrowserStorageKey.ACTIVE_SITE_ID, 's-1');

    expect(storage.read(BrowserStorageKey.ACTIVE_SITE_ID)).toBe('s-1');
    expect(sessionStorage.getItem('hielos-gm.active-site-id')).toBe('s-1');
    expect(localStorage.length).toBe(0);
  });

  it('FR-ORG-002 clears every declared key and leaves the rest of the storage alone', () => {
    sessionStorage.setItem('other', 'kept');
    storage.write(BrowserStorageKey.ACTIVE_SITE_ID, 's-1');

    storage.clear();

    expect(storage.read(BrowserStorageKey.ACTIVE_SITE_ID)).toBeNull();
    expect(sessionStorage.getItem('other')).toBe('kept');
  });

  it('FR-ORG-002 works as if empty when the browser refuses the storage', () => {
    const refused = new DOMException('The storage is disabled.', 'SecurityError');
    jest.spyOn(Storage.prototype, 'getItem').mockImplementation(() => {
      throw refused;
    });
    jest.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw refused;
    });
    jest.spyOn(Storage.prototype, 'removeItem').mockImplementation(() => {
      throw refused;
    });

    expect(() => storage.write(BrowserStorageKey.ACTIVE_SITE_ID, 's-1')).not.toThrow();
    expect(storage.read(BrowserStorageKey.ACTIVE_SITE_ID)).toBeNull();
    expect(() => storage.clear()).not.toThrow();
  });
});
