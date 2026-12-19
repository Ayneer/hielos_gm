// FR-ORG-003: the sites over HTTP, as the OpenAPI contract describes them. Every answer comes in
// data (ADR-010); a rejection, such as 403 ACCESS_DENIED or 409 SITE_NAME_TAKEN, reaches the
// caller as ApiError through apiErrorInterceptor. Creating carries the idempotency key of the
// attempt (NFR-DATA-003); renaming carries the version that was read and no key, as the contract
// of PUT /sites/{siteId} says. FR-ORG-002: the sites that the user sees come in the session, which
// it reads again through the session service of core.

import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { map, Observable } from 'rxjs';
import { API_BASE_URL } from '../../../../../core/http/api-base-url';
import { ApiResponse, unwrapData } from '../../../../../core/http/api-response';
import { withIdempotencyKey } from '../../../../../core/interceptors/idempotency.interceptor';
import { CurrentSessionService } from '../../../../../core/session/current-session.service';
import { IdempotencyKey } from '../../../../../shared/model/idempotency-key.model';
import { SitesService } from '../interfaces/sites.service.interface';
import { SiteRequestDto } from '../interfaces/requests/site-request.dto';
import { SiteUpdateRequestDto } from '../interfaces/requests/site-update-request.dto';
import { SiteResponseDto } from '../interfaces/responses/site-response.dto';
import { SiteMapper } from '../mappers/site.mapper';
import { Site } from '../model/site.model';

@Injectable()
export class SitesHttpService extends SitesService {
  private readonly httpClient = inject(HttpClient);
  private readonly apiBaseUrl = inject(API_BASE_URL);
  private readonly currentSession = inject(CurrentSessionService);

  list(): Observable<readonly Site[]> {
    return this.httpClient.get<ApiResponse<SiteResponseDto[]>>(`${this.apiBaseUrl}/sites`).pipe(
      unwrapData(),
      map((sites) => sites.map((site) => SiteMapper.toSite(site))),
    );
  }

  create(name: string, key: IdempotencyKey): Observable<Site> {
    const body: SiteRequestDto = { name };
    return this.httpClient
      .post<ApiResponse<SiteResponseDto>>(`${this.apiBaseUrl}/sites`, body, {
        context: withIdempotencyKey(key),
      })
      .pipe(
        unwrapData(),
        map((site) => SiteMapper.toSite(site)),
      );
  }

  rename(siteId: string, name: string, version: number): Observable<Site> {
    const body: SiteUpdateRequestDto = { name, version };
    return this.httpClient
      .put<ApiResponse<SiteResponseDto>>(
        `${this.apiBaseUrl}/sites/${encodeURIComponent(siteId)}`,
        body,
      )
      .pipe(
        unwrapData(),
        map((site) => SiteMapper.toSite(site)),
      );
  }

  refreshVisibleSites(): Observable<void> {
    return this.currentSession.restore().pipe(map(() => undefined));
  }
}
