import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of } from 'rxjs';
import { API_BASE_URL } from '../../../../../core/http/api-base-url';
import { idempotencyInterceptor } from '../../../../../core/interceptors/idempotency.interceptor';
import { CurrentSessionService } from '../../../../../core/session/current-session.service';
import { IdempotencyKey } from '../../../../../shared/model/idempotency-key.model';
import { SiteResponseDto } from '../interfaces/responses/site-response.dto';
import { Site } from '../model/site.model';
import { SiteStatus } from '../model/site-status.model';
import { SitesHttpService } from './sites-http.service';

// FR-ORG-003: the sites over HTTP, as the OpenAPI contract describes them: GET and POST /sites and
// PUT /sites/{siteId}, with the answers inside data (ADR-010). Creating carries the idempotency
// key of the attempt (NFR-DATA-003); renaming carries the version that was read instead.

const siteId = '3c1d5e7f-9a2b-4c6d-8e0f-1a2b3c4d5e6f';
const main: SiteResponseDto = { id: siteId, name: 'Sede principal', status: 'ACTIVE', version: 0 };

describe('FR-ORG-003 SitesHttpService', () => {
  let sitesService: SitesHttpService;
  let httpTestingController: HttpTestingController;
  let restore: jest.Mock;

  beforeEach(() => {
    restore = jest.fn().mockReturnValue(of({}));
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([idempotencyInterceptor])),
        provideHttpClientTesting(),
        { provide: API_BASE_URL, useValue: '/api/v1' },
        { provide: CurrentSessionService, useValue: { session: signal(null), restore } },
        SitesHttpService,
      ],
    });
    sitesService = TestBed.inject(SitesHttpService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpTestingController.verify());

  it('FR-ORG-003 lists the sites of the organization in the order of the backend', async () => {
    const listed = firstValueFrom(sitesService.list());

    const request = httpTestingController.expectOne('/api/v1/sites');
    expect(request.request.method).toBe('GET');
    request.flush({
      data: [main, { id: 's-2', name: 'Sede norte', status: 'ACTIVE', version: 3 }],
    });

    expect(await listed).toEqual([
      new Site(siteId, 'Sede principal', SiteStatus.ACTIVE, 0),
      new Site('s-2', 'Sede norte', SiteStatus.ACTIVE, 3),
    ]);
  });

  it('FR-ORG-003 creates a site with its name and the idempotency key of the attempt', async () => {
    const key = IdempotencyKey.generate();
    const created = firstValueFrom(sitesService.create('Sede principal', key));

    const request = httpTestingController.expectOne('/api/v1/sites');
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ name: 'Sede principal' });
    expect(request.request.headers.get('Idempotency-Key')).toBe(key.value);
    request.flush({ data: main }, { status: 201, statusText: 'Created' });

    expect(await created).toEqual(new Site(siteId, 'Sede principal', SiteStatus.ACTIVE, 0));
  });

  it('FR-ORG-003 renames a site with the version that was read and no idempotency key', async () => {
    const renamed = firstValueFrom(sitesService.rename(siteId, 'Sede centro', 4));

    const request = httpTestingController.expectOne(`/api/v1/sites/${siteId}`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ name: 'Sede centro', version: 4 });
    expect(request.request.headers.has('Idempotency-Key')).toBe(false);
    request.flush({ data: { ...main, name: 'Sede centro', version: 5 } });

    expect(await renamed).toEqual(new Site(siteId, 'Sede centro', SiteStatus.ACTIVE, 5));
  });

  it('FR-ORG-003 encodes the id of the site in the path', () => {
    sitesService.rename('a/b', 'Sede centro', 0).subscribe();

    httpTestingController.expectOne('/api/v1/sites/a%2Fb').flush({ data: main });
  });

  it('FR-ORG-002 reads the session again to know the sites that the user sees now', async () => {
    await firstValueFrom(sitesService.refreshVisibleSites(), { defaultValue: undefined });

    expect(restore).toHaveBeenCalledTimes(1);
  });
});
