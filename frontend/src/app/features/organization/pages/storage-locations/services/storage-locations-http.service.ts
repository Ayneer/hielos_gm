// FR-ORG-002: the storage locations of the active site over HTTP, as the OpenAPI contract
// describes them. Every request is marked with withActiveSite(), so it carries the active site in
// X-Site-Id (ADR-011); a storage location of another site answers 404, like one that does not
// exist. Creating carries the idempotency key of the attempt (NFR-DATA-003); editing carries the
// version that was read and no key. Every answer comes in data (ADR-010); a rejection reaches the
// caller as ApiError through apiErrorInterceptor. The active site and the sites that the user sees
// come from the session in core.

import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { API_BASE_URL } from '../../../../../core/http/api-base-url';
import { ApiResponse, unwrapData } from '../../../../../core/http/api-response';
import { withActiveSite } from '../../../../../core/interceptors/active-site.interceptor';
import { withIdempotencyKey } from '../../../../../core/interceptors/idempotency.interceptor';
import { ActiveSiteService } from '../../../../../core/session/active-site.service';
import { CurrentSessionService } from '../../../../../core/session/current-session.service';
import { IdempotencyKey } from '../../../../../shared/model/idempotency-key.model';
import { VisibleSite } from '../../../../../shared/model/visible-site.model';
import { StorageLocationsService } from '../interfaces/storage-locations.service.interface';
import { StorageLocationRequestDto } from '../interfaces/requests/storage-location-request.dto';
import { StorageLocationUpdateRequestDto } from '../interfaces/requests/storage-location-update-request.dto';
import { StorageLocationResponseDto } from '../interfaces/responses/storage-location-response.dto';
import { StorageLocationMapper } from '../mappers/storage-location.mapper';
import { InventoryUnit } from '../model/inventory-unit.model';
import { StorageLocation } from '../model/storage-location.model';

@Injectable()
export class StorageLocationsHttpService extends StorageLocationsService {
  private readonly httpClient = inject(HttpClient);
  private readonly apiBaseUrl = inject(API_BASE_URL);
  private readonly activeSite = inject(ActiveSiteService);
  private readonly currentSession = inject(CurrentSessionService);

  list(): Observable<readonly StorageLocation[]> {
    return this.httpClient
      .get<ApiResponse<StorageLocationResponseDto[]>>(`${this.apiBaseUrl}/storage-locations`, {
        context: withActiveSite(),
      })
      .pipe(
        unwrapData(),
        map((locations) =>
          locations.map((location) => StorageLocationMapper.toStorageLocation(location)),
        ),
      );
  }

  create(
    name: string,
    inventoryUnit: InventoryUnit,
    capacity: string,
    key: IdempotencyKey,
  ): Observable<StorageLocation> {
    const body: StorageLocationRequestDto = { name, inventoryUnit, capacity };
    return this.httpClient
      .post<ApiResponse<StorageLocationResponseDto>>(`${this.apiBaseUrl}/storage-locations`, body, {
        context: withActiveSite(withIdempotencyKey(key)),
      })
      .pipe(
        unwrapData(),
        map((location) => StorageLocationMapper.toStorageLocation(location)),
      );
  }

  update(
    storageLocationId: string,
    name: string,
    capacity: string,
    version: number,
  ): Observable<StorageLocation> {
    const body: StorageLocationUpdateRequestDto = { name, capacity, version };
    return this.httpClient
      .put<ApiResponse<StorageLocationResponseDto>>(
        `${this.apiBaseUrl}/storage-locations/${encodeURIComponent(storageLocationId)}`,
        body,
        { context: withActiveSite() },
      )
      .pipe(
        unwrapData(),
        map((location) => StorageLocationMapper.toStorageLocation(location)),
      );
  }

  activeSiteChanges(): Observable<VisibleSite | null> {
    return this.activeSite.changes;
  }

  refreshVisibleSites(): Observable<void> {
    return this.currentSession.restore().pipe(map(() => undefined));
  }
}
