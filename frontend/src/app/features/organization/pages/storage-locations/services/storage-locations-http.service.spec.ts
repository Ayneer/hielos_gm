import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of } from 'rxjs';
import { API_BASE_URL } from '../../../../../core/http/api-base-url';
import { activeSiteInterceptor } from '../../../../../core/interceptors/active-site.interceptor';
import { idempotencyInterceptor } from '../../../../../core/interceptors/idempotency.interceptor';
import { ActiveSiteService } from '../../../../../core/session/active-site.service';
import { CurrentSessionService } from '../../../../../core/session/current-session.service';
import { IdempotencyKey } from '../../../../../shared/model/idempotency-key.model';
import { VisibleSite } from '../../../../../shared/model/visible-site.model';
import { StorageLocationResponseDto } from '../interfaces/responses/storage-location-response.dto';
import { InventoryUnit } from '../model/inventory-unit.model';
import { StorageLocationsHttpService } from './storage-locations-http.service';

// FR-ORG-002: the storage locations of the active site over HTTP, as the OpenAPI contract
// describes them. Every request carries the active site in X-Site-Id (ADR-011); creating carries
// the key of the attempt (NFR-DATA-003) and editing the version that was read, without a key.

const URL = '/api/v1/storage-locations';
const north = new VisibleSite('s-1', 'Sede norte');

const freezer: StorageLocationResponseDto = {
  id: 'l-1',
  siteId: 's-1',
  name: 'Congelador 1',
  inventoryUnit: 'KG',
  capacity: '204.500',
  status: 'ACTIVE',
  version: 0,
};

describe('FR-ORG-002 StorageLocationsHttpService', () => {
  let service: StorageLocationsHttpService;
  let backend: HttpTestingController;
  let restore: jest.Mock;

  beforeEach(() => {
    restore = jest.fn().mockReturnValue(of({}));
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([idempotencyInterceptor, activeSiteInterceptor])),
        provideHttpClientTesting(),
        { provide: API_BASE_URL, useValue: '/api/v1' },
        { provide: CurrentSessionService, useValue: { session: signal(null), restore } },
        {
          provide: ActiveSiteService,
          useValue: {
            siteIdForRequest: () => 's-1',
            startSiteWrite: () => () => undefined,
            changes: of(north),
          },
        },
        StorageLocationsHttpService,
      ],
    });
    service = TestBed.inject(StorageLocationsHttpService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('FR-ORG-002 lists the storage locations of the active site', async () => {
    const listed = firstValueFrom(service.list());

    const request = backend.expectOne(URL);
    expect(request.request.method).toBe('GET');
    expect(request.request.headers.get('X-Site-Id')).toBe('s-1');
    request.flush({ data: [freezer] });

    const [location] = await listed;
    expect(location.name).toBe('Congelador 1');
    expect(location.capacity).toBe('204.500');
  });

  it('FR-ORG-002 creates a storage location in the active site with the key of the attempt', async () => {
    const key = IdempotencyKey.generate();
    const created = firstValueFrom(service.create('Congelador 1', InventoryUnit.KG, '204.5', key));

    const request = backend.expectOne(URL);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      name: 'Congelador 1',
      inventoryUnit: 'KG',
      capacity: '204.5',
    });
    expect(request.request.headers.get('X-Site-Id')).toBe('s-1');
    expect(request.request.headers.get('Idempotency-Key')).toBe(key.value);
    request.flush({ data: freezer }, { status: 201, statusText: 'Created' });

    expect((await created).id).toBe('l-1');
  });

  it('FR-ORG-002 edits a storage location of the active site with the version that was read', async () => {
    const updated = firstValueFrom(service.update('l/1', 'Congelador A', '300', 4));

    const request = backend.expectOne(`${URL}/l%2F1`);
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ name: 'Congelador A', capacity: '300', version: 4 });
    expect(request.request.headers.get('X-Site-Id')).toBe('s-1');
    expect(request.request.headers.has('Idempotency-Key')).toBe(false);
    request.flush({ data: { ...freezer, name: 'Congelador A', version: 5 } });

    expect((await updated).version).toBe(5);
  });

  it('FR-ORG-002 follows the active site of the tab', async () => {
    expect(await firstValueFrom(service.activeSiteChanges())).toBe(north);
  });

  it('FR-ORG-002 reads the session again to know the sites that the user sees now', async () => {
    await firstValueFrom(service.refreshVisibleSites(), { defaultValue: undefined });

    expect(restore).toHaveBeenCalledTimes(1);
  });
});
