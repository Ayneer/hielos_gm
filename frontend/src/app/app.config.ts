import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import localeEsCo from '@angular/common/locales/es-CO';
import { ApplicationConfig, LOCALE_ID, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, TitleStrategy } from '@angular/router';
import { routes } from './app.routes';
import { BusinessTitleStrategy } from './core/config/business-title.strategy';
import { activeSiteInterceptor } from './core/interceptors/active-site.interceptor';
import { apiErrorInterceptor } from './core/interceptors/api-error.interceptor';
import { idempotencyInterceptor } from './core/interceptors/idempotency.interceptor';
import { sessionExpiredInterceptor } from './core/interceptors/session-expired.interceptor';

registerLocaleData(localeEsCo);

// The answers cross the interceptors in reverse order: apiErrorInterceptor turns a failure into
// ApiError before sessionExpiredInterceptor reads its code (FR-ACC-003). activeSiteInterceptor adds
// X-Site-Id to the requests of a site (FR-ORG-002).

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    { provide: TitleStrategy, useClass: BusinessTitleStrategy },
    provideHttpClient(
      withInterceptors([
        idempotencyInterceptor,
        activeSiteInterceptor,
        sessionExpiredInterceptor,
        apiErrorInterceptor,
      ]),
    ),
    { provide: LOCALE_ID, useValue: 'es-CO' },
  ],
};
