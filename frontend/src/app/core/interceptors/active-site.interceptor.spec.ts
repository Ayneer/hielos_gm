import {
  HttpClient,
  HttpContext,
  HttpContextToken,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActiveSiteService } from '../session/active-site.service';
import {
  ACTIVE_SITE_HEADER,
  activeSiteInterceptor,
  SITE_SCOPED,
  withActiveSite,
} from './active-site.interceptor';

// FR-ORG-002: a request on the data of a site carries the active site of the tab in the X-Site-Id
// header (ADR-011). The HTTP service of a feature marks it with withActiveSite(); other requests,
// such as the session or the sites, go out without the header. While a change on a site is on its
// way, the selector of the active site waits.

const URL = '/api/v1/storage-locations';

describe('FR-ORG-002 active site interceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  let siteId: string | null;
  let ends: jest.Mock;
  let startSiteWrite: jest.Mock;

  beforeEach(() => {
    siteId = 's-1';
    ends = jest.fn();
    startSiteWrite = jest.fn().mockReturnValue(ends);
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([activeSiteInterceptor])),
        provideHttpClientTesting(),
        {
          provide: ActiveSiteService,
          useValue: { siteIdForRequest: () => siteId, startSiteWrite },
        },
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('FR-ORG-002 sends the active site in the X-Site-Id header of a request of a site', () => {
    http.get(URL, { context: withActiveSite() }).subscribe();

    const request = backend.expectOne(URL);
    expect(ACTIVE_SITE_HEADER).toBe('X-Site-Id');
    expect(request.request.headers.get('X-Site-Id')).toBe('s-1');
    request.flush({ data: [] });
  });

  it('FR-ORG-002 reads the active site when the request leaves, not when it was built', () => {
    const reading = http.get(URL, { context: withActiveSite() });
    siteId = 's-2';

    reading.subscribe();

    const request = backend.expectOne(URL);
    expect(request.request.headers.get('X-Site-Id')).toBe('s-2');
    request.flush({ data: [] });
  });

  it('FR-ORG-002 adds no header to a request that is not of a site', () => {
    http.get('/api/v1/sites').subscribe();

    const request = backend.expectOne('/api/v1/sites');
    expect(request.request.headers.has('X-Site-Id')).toBe(false);
    expect(request.request.context.get(SITE_SCOPED)).toBe(false);
    request.flush({ data: [] });
  });

  it('FR-ORG-002 sends a request of a site without the header when there is no active site', () => {
    siteId = null;

    http.get(URL, { context: withActiveSite() }).subscribe();

    const request = backend.expectOne(URL);
    expect(request.request.headers.has('X-Site-Id')).toBe(false);
    request.flush({ data: [] });
  });

  it('FR-ORG-002 does not lock the selector while reading the data of a site', () => {
    http.get(URL, { context: withActiveSite() }).subscribe();

    expect(startSiteWrite).not.toHaveBeenCalled();
    backend.expectOne(URL).flush({ data: [] });
  });

  it('FR-ORG-002 locks the selector until a change on a site is answered', () => {
    http.post(URL, {}, { context: withActiveSite() }).subscribe();

    expect(startSiteWrite).toHaveBeenCalledTimes(1);
    expect(ends).not.toHaveBeenCalled();
    backend.expectOne(URL).flush({ data: {} });
    expect(ends).toHaveBeenCalledTimes(1);
  });

  it('FR-ORG-002 unlocks the selector when a change on a site fails', () => {
    http.put(`${URL}/l-1`, {}, { context: withActiveSite() }).subscribe({ error: () => undefined });

    backend.expectOne(`${URL}/l-1`).error(new ProgressEvent('error'), { status: 0 });

    expect(ends).toHaveBeenCalledTimes(1);
  });

  it('FR-ORG-002 keeps the other values of a context it receives', () => {
    const other = new HttpContextToken(() => 'default');
    const context = withActiveSite(new HttpContext().set(other, 'kept'));

    expect(context.get(SITE_SCOPED)).toBe(true);
    expect(context.get(other)).toBe('kept');
  });
});
