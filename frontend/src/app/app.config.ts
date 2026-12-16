import { registerLocaleData } from '@angular/common';
import { provideHttpClient, withInterceptors } from '@angular/common/http';
import localeEsCo from '@angular/common/locales/es-CO';
import { ApplicationConfig, LOCALE_ID, provideBrowserGlobalErrorListeners } from '@angular/core';
import { provideRouter, TitleStrategy } from '@angular/router';
import { routes } from './app.routes';
import { BusinessTitleStrategy } from './core/config/business-title.strategy';
import { apiErrorInterceptor } from './core/interceptors/api-error.interceptor';
import { idempotencyInterceptor } from './core/interceptors/idempotency.interceptor';

registerLocaleData(localeEsCo);

export const appConfig: ApplicationConfig = {
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideRouter(routes),
    { provide: TitleStrategy, useClass: BusinessTitleStrategy },
    provideHttpClient(withInterceptors([idempotencyInterceptor, apiErrorInterceptor])),
    { provide: LOCALE_ID, useValue: 'es-CO' },
  ],
};
