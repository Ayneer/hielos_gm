// FR-ORG-002: puts the active site of the tab in the X-Site-Id header, the ActiveSite parameter of
// the OpenAPI contract (ADR-011). The HTTP service of a feature marks each request on the data of
// a site with withActiveSite(); requests without the mark, such as the session or the sites, go
// out unchanged. The site is read when the request leaves. Without an active site the header is
// left out and the backend answers 400 ACTIVE_SITE_REQUIRED. A change on a site (any method but
// GET) locks the selector of the active site until its answer arrives.

import { HttpContext, HttpContextToken, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { finalize } from 'rxjs';
import { ActiveSiteService } from '../session/active-site.service';

export const ACTIVE_SITE_HEADER = 'X-Site-Id';

export const SITE_SCOPED = new HttpContextToken<boolean>(() => false);

/** The request context of a request of a site, keeping the other values of the given context. */
export function withActiveSite(context = new HttpContext()): HttpContext {
  return context.set(SITE_SCOPED, true);
}

export const activeSiteInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.context.get(SITE_SCOPED)) {
    return next(request);
  }
  const activeSite = inject(ActiveSiteService);
  const siteId = activeSite.siteIdForRequest();
  const sent =
    siteId === null ? request : request.clone({ setHeaders: { [ACTIVE_SITE_HEADER]: siteId } });
  if (request.method === 'GET') {
    return next(sent);
  }
  const end = activeSite.startSiteWrite();
  return next(sent).pipe(finalize(end));
};
