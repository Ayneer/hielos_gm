import {
  HttpErrorResponse,
  HttpInterceptorFn,
  HttpResponse,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of, throwError } from 'rxjs';
import { accessRoutes } from './access.routes';
import { ForgotPasswordPage } from './pages/forgot-password/forgot-password.page';
import { ResetPasswordPage } from './pages/reset-password/reset-password.page';
import { SignInPage } from './pages/sign-in/sign-in.page';

// FR-ACC-002 and FR-ACC-009: the paths of the links in the emails (ADR-006) and of the request
// for a new link, under /auth. FR-ACC-001: the sign-in page. FR-ACC-003: with a session in force,
// the sign-in and the request for a new link send the user to the main screen.

@Component({ template: 'Inicio' })
class HomeScreen {}

// The backend of GET /auth/session: the session in force, or 401 without one.
let activeSession = false;
const sessionBackend: HttpInterceptorFn = (request, next) => {
  if (!request.url.endsWith('/auth/session')) {
    return next(request);
  }
  if (!activeSession) {
    return throwError(() => new HttpErrorResponse({ status: 401, url: request.url }));
  }
  const expiresAt = new Date(Date.now() + 60 * 60 * 1000).toISOString();
  const user = { id: 'u-1', name: 'Ana Gómez', email: 'admin@hielosgm.co' };
  return of(
    new HttpResponse({ status: 200, body: { data: { user, roles: [], sites: [], expiresAt } } }),
  );
};

describe('FR-ACC-002 access routes', () => {
  beforeEach(() => {
    activeSession = false;
    jest.spyOn(navigator, 'onLine', 'get').mockReturnValue(true);
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([sessionBackend])),
        provideRouter([
          { path: 'auth', children: accessRoutes },
          { path: '', component: HomeScreen },
        ]),
      ],
    });
  });

  afterEach(() => jest.restoreAllMocks());

  it.each([
    ['/auth/reset-password?token=t', ResetPasswordPage, 'Restablece tu contraseña'],
    ['/auth/create-password?token=t', ResetPasswordPage, 'Crea tu contraseña'],
    ['/auth/forgot-password', ForgotPasswordPage, 'Recupera tu contraseña'],
    ['/auth/login', SignInPage, 'Inicia sesión'],
  ])('FR-ACC-002 opens %s', async (url, page, title) => {
    const harness = await RouterTestingHarness.create(url);

    expect(harness.routeDebugElement?.componentInstance).toBeInstanceOf(page);
    expect(document.title).toBe(title);
    expect(TestBed.inject(Router).url).toBe(url);
  });

  it.each(['/auth/login', '/auth/forgot-password'])(
    'FR-ACC-003 sends the user to the main screen from %s with a session in force',
    async (url) => {
      activeSession = true;

      const harness = await RouterTestingHarness.create(url);

      expect(TestBed.inject(Router).url).toBe('/');
      expect(harness.routeNativeElement?.textContent).toBe('Inicio');
    },
  );

  it.each([
    ['/auth/reset-password?token=t', ResetPasswordPage],
    ['/auth/create-password?token=t', ResetPasswordPage],
  ])(
    'FR-ACC-003 opens the link of the email %s even with a session in force',
    async (url, page) => {
      activeSession = true;

      const harness = await RouterTestingHarness.create(url);

      expect(harness.routeDebugElement?.componentInstance).toBeInstanceOf(page);
      expect(TestBed.inject(Router).url).toBe(url);
    },
  );
});
