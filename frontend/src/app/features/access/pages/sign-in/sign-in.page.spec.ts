import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router, RouterOutlet } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of, Subject, throwError } from 'rxjs';
import { APP_ENVIRONMENT } from '../../../../core/config/app-environment';
import { ApiError } from '../../../../shared/model/api-error.model';
import { ApiErrorCode } from '../../../../shared/model/api-error-code.model';
import { RawPassword } from '../../shared/model/raw-password.model';
import { SessionEndedNotice } from '../../../../shared/model/session-ended-notice.model';
import { UserSession } from '../../../../shared/model/user-session.model';
import { SignInUseCase } from './use-cases/sign-in/sign-in.use-case';
import { SignInPage } from './sign-in.page';

// FR-ACC-001: the sign-in page. Correct sign-in opens the main screen; a rejected one stays on
// the page with the message of the backend.

@Component({ template: '<p id="home">Inicio</p>' })
class HomeStubComponent {}

// FR-ACC-003: a layout that renders the page only after the navigation ends, as AuthLayout does.
@Component({ imports: [RouterOutlet], template: '<router-outlet />' })
class LayoutStubComponent {}

const rejection = 'El correo o la contraseña no son correctos.';
const session = new UserSession('id', 'Ana Gómez', 'admin@hielosgm.co', [], new Date());

describe('FR-ACC-001 SignInPage', () => {
  let execute: jest.Mock;
  let online: jest.SpyInstance;
  let harness: RouterTestingHarness;
  let element: HTMLElement;

  function field(id: string): HTMLInputElement {
    return element.querySelector(`#${id}`) as HTMLInputElement;
  }

  function signInButton(): HTMLButtonElement {
    return element.querySelector('button[type="submit"]') as HTMLButtonElement;
  }

  function type(id: string, text: string): void {
    field(id).value = text;
    field(id).dispatchEvent(new Event('input'));
    harness.detectChanges();
  }

  async function signInWith(email: string, password: string): Promise<void> {
    type('sign-in-email', email);
    type('sign-in-password', password);
    signInButton().click();
    await harness.fixture.whenStable();
    harness.detectChanges();
  }

  beforeEach(async () => {
    online = jest.spyOn(navigator, 'onLine', 'get').mockReturnValue(true);
    execute = jest.fn().mockReturnValue(of(session));
    TestBed.configureTestingModule({
      providers: [
        { provide: SignInUseCase, useValue: { execute } },
        { provide: APP_ENVIRONMENT, useValue: { name: 'qa', businessName: 'Hielos Prueba' } },
        provideRouter([
          { path: 'auth/login', component: SignInPage },
          {
            path: 'layout',
            component: LayoutStubComponent,
            children: [{ path: 'login', component: SignInPage }],
          },
          { path: '', component: HomeStubComponent },
        ]),
      ],
    });
    harness = await RouterTestingHarness.create('/auth/login');
    element = harness.routeNativeElement as HTMLElement;
  });

  afterEach(() => jest.restoreAllMocks());

  it('FR-ACC-001 asks for the email and the password of the business', () => {
    expect(element.querySelector('h2')?.textContent?.trim()).toBe('Inicia sesión');
    expect(element.textContent).toContain(
      'Ingresa con tu correo y tu contraseña de Hielos Prueba.',
    );
    expect(signInButton().disabled).toBe(true);
  });

  it('FR-ACC-001 signs in with valid credentials and opens the main screen', async () => {
    await signInWith('admin@hielosgm.co', 'Hielo-2026 secreto');

    expect(execute).toHaveBeenCalledTimes(1);
    const [email, password] = execute.mock.calls[0] as [string, RawPassword];
    expect(email).toBe('admin@hielosgm.co');
    expect(password).toBeInstanceOf(RawPassword);
    expect(password.reveal()).toBe('Hielo-2026 secreto');
    expect(TestBed.inject(Router).url).toBe('/');
  });

  it('FR-ACC-001 rejects wrong credentials, keeps the email and clears the password', async () => {
    execute.mockReturnValue(
      throwError(() => ApiError.fromProblem(ApiErrorCode.INVALID_CREDENTIALS, rejection)),
    );

    await signInWith('admin@hielosgm.co', 'incorrecta');

    expect(TestBed.inject(Router).url).toBe('/auth/login');
    expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe(rejection);
    expect(field('sign-in-email').value).toBe('admin@hielosgm.co');
    expect(field('sign-in-password').value).toBe('');
    expect(signInButton().disabled).toBe(true);
  });

  it('FR-ACC-001 keeps both fields when the request fails for another reason', async () => {
    execute.mockReturnValue(throwError(() => ApiError.network()));

    await signInWith('admin@hielosgm.co', 'Hielo-2026 secreto');

    expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe(
      ApiError.network().message,
    );
    expect(field('sign-in-password').value).toBe('Hielo-2026 secreto');
    expect(signInButton().disabled).toBe(false);
  });

  it('FR-ACC-001 hides the message of a failure as soon as the user types again', async () => {
    execute.mockReturnValue(
      throwError(() => ApiError.fromProblem(ApiErrorCode.INVALID_CREDENTIALS, rejection)),
    );
    await signInWith('admin@hielosgm.co', 'incorrecta');

    type('sign-in-password', 'H');

    expect(element.querySelector('[role="alert"]')).toBeNull();

    execute.mockReturnValue(throwError(() => ApiError.network()));
    signInButton().click();
    await harness.fixture.whenStable();
    harness.detectChanges();
    type('sign-in-email', 'ana@hielosgm.co');

    expect(element.querySelector('[role="alert"]')).toBeNull();
  });

  it('FR-ACC-001 explains the form of a valid email while the user types', () => {
    type('sign-in-email', 'admin@hielosgm');
    type('sign-in-password', 'Hielo-2026');

    expect(element.textContent).toContain('Escribe un correo con la forma nombre@dominio.co.');
    expect(signInButton().disabled).toBe(true);
  });

  it('FR-ACC-001 does not ask for the password rules of FR-ACC-002', () => {
    type('sign-in-email', 'admin@hielosgm.co');
    type('sign-in-password', 'a');

    expect(element.textContent).not.toContain('Entre 8 y 128 caracteres');
    expect(signInButton().disabled).toBe(false);
  });

  it.each([
    ['an empty password', 'admin@hielosgm.co', ''],
    ['an invalid email', 'admin@', 'Hielo-2026'],
  ])(
    'FR-ACC-001 does not sign in when Enter is pressed with %s',
    async (...[, email, password]) => {
      type('sign-in-email', email);
      type('sign-in-password', password);

      element.querySelector('form')?.dispatchEvent(new Event('submit'));
      await harness.fixture.whenStable();

      expect(execute).not.toHaveBeenCalled();
    },
  );

  it('FR-ACC-001 does not sign in twice while the first attempt is on its way', async () => {
    const answer = new Subject<UserSession>();
    execute.mockReturnValue(answer);

    await signInWith('admin@hielosgm.co', 'Hielo-2026');
    element.querySelector('form')?.dispatchEvent(new Event('submit'));

    expect(execute).toHaveBeenCalledTimes(1);
    expect(signInButton().textContent?.trim()).toBe('Ingresando…');
  });

  it('FR-ACC-001 waits for the connection to sign in (NFR-UX-003)', () => {
    online.mockReturnValue(false);
    window.dispatchEvent(new Event('offline'));
    type('sign-in-email', 'admin@hielosgm.co');
    type('sign-in-password', 'Hielo-2026');

    expect(signInButton().disabled).toBe(true);
  });

  describe('FR-ACC-003 while the main screen reads the new session', () => {
    async function slowMainScreen(): Promise<Subject<boolean>> {
      const entry = new Subject<boolean>();
      const router = TestBed.inject(Router);
      router.resetConfig([
        { path: 'auth/login', component: SignInPage },
        { path: '', component: HomeStubComponent, canActivate: [() => entry] },
      ]);
      type('sign-in-email', 'admin@hielosgm.co');
      type('sign-in-password', 'Hielo-2026 secreto');
      signInButton().click();
      // The navigation waits for the guard, so the test cannot wait until the page is stable.
      await new Promise((resolve) => setTimeout(resolve));
      harness.detectChanges();
      return entry;
    }

    it('FR-ACC-003 keeps Ingresando… and does not sign in twice until the main screen opens', async () => {
      const entry = await slowMainScreen();

      expect(signInButton().textContent?.trim()).toBe('Ingresando…');
      expect(signInButton().disabled).toBe(true);
      element.querySelector('form')?.dispatchEvent(new Event('submit'));
      expect(execute).toHaveBeenCalledTimes(1);

      entry.next(true);
      entry.complete();
      await harness.fixture.whenStable();
      expect(TestBed.inject(Router).url).toBe('/');
    });

    it('FR-ACC-003 covers the page and blocks its links and fields while signing in', async () => {
      const entry = await slowMainScreen();
      const content = element.querySelector('.app-sign-in') as HTMLElement;

      expect(element.querySelector('app-loading-overlay')?.textContent?.trim()).toBe('Ingresando…');
      expect(content.hasAttribute('inert')).toBe(true);
      expect(content.querySelector('a[href="/auth/forgot-password"]')).not.toBeNull();

      entry.next(false);
      entry.complete();
      await harness.fixture.whenStable();
      harness.detectChanges();

      expect(element.querySelector('app-loading-overlay')).toBeNull();
      expect(content.hasAttribute('inert')).toBe(false);
    });

    it('FR-ACC-003 frees the page when the backend rejects the sign-in', async () => {
      execute.mockReturnValue(
        throwError(() => ApiError.fromProblem(ApiErrorCode.INVALID_CREDENTIALS, rejection)),
      );

      await signInWith('admin@hielosgm.co', 'incorrecta');

      expect(element.querySelector('app-loading-overlay')).toBeNull();
      expect(element.querySelector('.app-sign-in')?.hasAttribute('inert')).toBe(false);
    });

    it('FR-ACC-003 lets the user try again when the main screen does not open', async () => {
      const entry = await slowMainScreen();

      entry.next(false);
      entry.complete();
      await harness.fixture.whenStable();
      harness.detectChanges();

      expect(TestBed.inject(Router).url).toBe('/auth/login');
      expect(signInButton().disabled).toBe(false);
      expect(signInButton().textContent?.trim()).toBe('Ingresar');
    });
  });

  describe('FR-ACC-003 notice of a session that ended', () => {
    const ended = 'Tu sesión terminó. Inicia sesión de nuevo.';

    function notice(): HTMLElement | null {
      return element.querySelector('.alert-info');
    }

    async function openSignIn(state?: Record<string, string>, url = '/auth/login'): Promise<void> {
      const router = TestBed.inject(Router);
      await router.navigateByUrl('/');
      await router.navigateByUrl(url, state ? { state } : {});
      harness.detectChanges();
      element = harness.routeNativeElement as HTMLElement;
    }

    it('FR-ACC-003 tells why the user has to sign in again when the session ended by itself', async () => {
      await openSignIn(SessionEndedNotice.state(ended));

      expect(notice()?.textContent?.trim()).toBe(ended);
    });

    it('FR-ACC-003 shows the notice too when a layout renders the page after the navigation', async () => {
      await openSignIn(SessionEndedNotice.state(ended), '/layout/login');

      expect(notice()?.textContent?.trim()).toBe(ended);
    });

    it('FR-ACC-003 shows no notice when the user opens the sign-in or signed out', async () => {
      await openSignIn();

      expect(notice()).toBeNull();
    });
  });
});
