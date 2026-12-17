import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { accessRoutes } from './access.routes';
import { ForgotPasswordPage } from './pages/forgot-password/forgot-password.page';
import { ResetPasswordPage } from './pages/reset-password/reset-password.page';
import { SignInPage } from './pages/sign-in/sign-in.page';

// FR-ACC-002 and FR-ACC-009: the paths of the links in the emails (ADR-006) and of the request
// for a new link, under /auth. FR-ACC-001: the sign-in page.

describe('FR-ACC-002 access routes', () => {
  beforeEach(() => {
    jest.spyOn(navigator, 'onLine', 'get').mockReturnValue(true);
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideRouter([{ path: 'auth', children: accessRoutes }])],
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
});
