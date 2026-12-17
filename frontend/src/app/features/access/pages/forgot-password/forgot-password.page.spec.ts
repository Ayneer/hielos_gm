import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { of, throwError } from 'rxjs';
import { APP_ENVIRONMENT } from '../../../../core/config/app-environment';
import { ApiError } from '../../../../shared/model/api-error.model';
import { RequestPasswordRecoveryUseCase } from './use-cases/request-password-recovery/request-password-recovery.use-case';
import { ForgotPasswordPage } from './forgot-password.page';

// FR-ACC-002: the page that asks for a new password link.

describe('FR-ACC-002 ForgotPasswordPage', () => {
  let execute: jest.Mock;
  let harness: RouterTestingHarness;
  let element: HTMLElement;

  function email(): HTMLInputElement {
    return element.querySelector('#recovery-email') as HTMLInputElement;
  }

  function sendButton(): HTMLButtonElement {
    return element.querySelector('button[type="submit"]') as HTMLButtonElement;
  }

  beforeEach(async () => {
    jest.spyOn(navigator, 'onLine', 'get').mockReturnValue(true);
    execute = jest.fn().mockReturnValue(of(undefined));
    TestBed.configureTestingModule({
      providers: [
        { provide: RequestPasswordRecoveryUseCase, useValue: { execute } },
        { provide: APP_ENVIRONMENT, useValue: { name: 'qa', businessName: 'Hielos Prueba' } },
        provideRouter([{ path: 'auth/forgot-password', component: ForgotPasswordPage }]),
      ],
    });
    harness = await RouterTestingHarness.create('/auth/forgot-password');
    element = harness.routeNativeElement as HTMLElement;
  });

  afterEach(() => jest.restoreAllMocks());

  it('FR-ACC-002 asks for the email', () => {
    expect(element.querySelector('h2')?.textContent?.trim()).toBe('Recupera tu contraseña');
    expect(sendButton().disabled).toBe(true);
  });

  it('FR-ACC-002 sends the email and shows the same answer for any account', async () => {
    email().value = 'ana@hielosgm.co';
    email().dispatchEvent(new Event('input'));
    harness.detectChanges();

    sendButton().click();
    await harness.fixture.whenStable();

    expect(execute).toHaveBeenCalledWith('ana@hielosgm.co');
    expect(element.textContent).toContain(
      'Si el correo tiene una cuenta en Hielos Prueba, te enviamos un enlace para crear una contraseña nueva. Vence en 30 minutos.',
    );
    expect(email()).toBeNull();
  });

  it('FR-ACC-002 explains the form of a valid email while the user types', () => {
    email().value = 'ana@hielosgm';
    email().dispatchEvent(new Event('input'));
    harness.detectChanges();

    expect(element.textContent).toContain('Escribe un correo con la forma nombre@dominio.co.');
    expect(sendButton().disabled).toBe(true);
  });

  it('FR-ACC-002 does not send when Enter is pressed with an invalid email', async () => {
    email().value = 'ana@hielosgm';
    email().dispatchEvent(new Event('input'));
    harness.detectChanges();

    element.querySelector('form')?.dispatchEvent(new Event('submit'));
    await harness.fixture.whenStable();

    expect(execute).not.toHaveBeenCalled();
  });

  it('FR-ACC-002 keeps the email and shows the message when the request fails', async () => {
    execute.mockReturnValue(throwError(() => ApiError.network()));
    email().value = 'ana@hielosgm.co';
    email().dispatchEvent(new Event('input'));
    harness.detectChanges();

    sendButton().click();
    await harness.fixture.whenStable();

    expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe(
      ApiError.network().message,
    );
    expect(email().value).toBe('ana@hielosgm.co');

    email().value = 'ana@hielosgm.com';
    email().dispatchEvent(new Event('input'));
    harness.detectChanges();
    expect(element.querySelector('[role="alert"]')).toBeNull();
  });

  it('NFR-UX-003 disables Send without connection', async () => {
    email().value = 'ana@hielosgm.co';
    email().dispatchEvent(new Event('input'));
    harness.detectChanges();
    expect(sendButton().disabled).toBe(false);

    window.dispatchEvent(new Event('offline'));
    await harness.fixture.whenStable();

    expect(sendButton().disabled).toBe(true);
  });
});
