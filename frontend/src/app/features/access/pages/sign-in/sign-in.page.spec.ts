import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of, Subject, throwError } from 'rxjs';
import { APP_ENVIRONMENT } from '../../../../core/config/app-environment';
import { ApiError } from '../../../../shared/model/api-error.model';
import { ApiErrorCode } from '../../../../shared/model/api-error-code.model';
import { RawPassword } from '../../shared/model/raw-password.model';
import { SignedInSession } from './model/signed-in-session.model';
import { SignInUseCase } from './use-cases/sign-in/sign-in.use-case';
import { SignInPage } from './sign-in.page';

// FR-ACC-001: the sign-in page. Correct sign-in opens the main screen; a rejected one stays on
// the page with the message of the backend.

@Component({ template: '<p id="home">Inicio</p>' })
class HomeStubComponent {}

const rejection = 'El correo o la contraseña no son correctos.';
const session = new SignedInSession('id', 'Ana Gómez', 'admin@hielosgm.co', [], new Date());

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
    const answer = new Subject<SignedInSession>();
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
});
