import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Subject, throwError } from 'rxjs';
import { APP_ENVIRONMENT } from '../../../../core/config/app-environment';
import { ApiError } from '../../../../shared/model/api-error.model';
import { ResetPasswordUseCase } from './use-cases/reset-password/reset-password.use-case';
import { ResetPasswordPage } from './reset-password.page';

// FR-ACC-002 and FR-ACC-009: the page of the link of the email. It shows the form while the link
// may work, the saved state on success and a way to ask for a new link when the link fails.

const secret = 'Hielo-2026 secreto';

describe('FR-ACC-002 ResetPasswordPage', () => {
  let execute: jest.Mock;
  let harness: RouterTestingHarness;

  async function open(url: string): Promise<HTMLElement> {
    harness = await RouterTestingHarness.create(url);
    return harness.routeNativeElement as HTMLElement;
  }

  function input(element: HTMLElement, id: string): HTMLInputElement {
    return element.querySelector(`#${id}`) as HTMLInputElement;
  }

  function type(target: HTMLInputElement, value: string): void {
    target.value = value;
    target.dispatchEvent(new Event('input'));
  }

  async function fillAndSave(element: HTMLElement): Promise<void> {
    type(input(element, 'new-password'), secret);
    type(input(element, 'password-confirmation'), secret);
    harness.detectChanges();
    (element.querySelector('button[type="submit"]') as HTMLButtonElement).click();
    await harness.fixture.whenStable();
  }

  function saveButton(element: HTMLElement): HTMLButtonElement {
    return element.querySelector('button[type="submit"]') as HTMLButtonElement;
  }

  beforeEach(() => {
    jest.spyOn(navigator, 'onLine', 'get').mockReturnValue(true);
    execute = jest.fn();
    TestBed.configureTestingModule({
      providers: [
        { provide: ResetPasswordUseCase, useValue: { execute } },
        { provide: APP_ENVIRONMENT, useValue: { name: 'qa', businessName: 'Hielos Prueba' } },
        provideRouter([
          { path: 'auth/reset-password', component: ResetPasswordPage, data: { purpose: 'reset' } },
          {
            path: 'auth/create-password',
            component: ResetPasswordPage,
            data: { purpose: 'create' },
          },
          { path: 'auth/forgot-password', children: [] },
        ]),
      ],
    });
  });

  afterEach(() => jest.restoreAllMocks());

  it('FR-ACC-002 shows the reset form for the token of the link', async () => {
    const element = await open('/auth/reset-password?token=link-token');

    expect(element.querySelector('h2')?.textContent?.trim()).toBe('Restablece tu contraseña');
    expect(input(element, 'new-password')).not.toBeNull();
    expect(saveButton(element).disabled).toBe(true);
  });

  it('FR-ACC-009 shows the create form with the business name of the environment', async () => {
    const element = await open('/auth/create-password?token=link-token');

    expect(element.querySelector('h2')?.textContent?.trim()).toBe('Crea tu contraseña');
    expect(element.textContent).toContain(
      'Escribe la contraseña con la que vas a ingresar a Hielos Prueba.',
    );
  });

  it('FR-ACC-002 marks the rules while the user types and saves only a valid, repeated password', async () => {
    const element = await open('/auth/reset-password?token=link-token');

    type(input(element, 'new-password'), 'hielo');
    harness.detectChanges();
    const met = Array.from(element.querySelectorAll('li')).map((item) => item.dataset['met']);
    expect(met).toEqual(['false', 'false', 'true', 'false', 'false']);
    expect(saveButton(element).disabled).toBe(true);

    type(input(element, 'new-password'), secret);
    type(input(element, 'password-confirmation'), `${secret}!`);
    harness.detectChanges();
    expect(element.textContent).toContain('Las contraseñas no coinciden.');
    expect(saveButton(element).disabled).toBe(true);

    type(input(element, 'password-confirmation'), secret);
    harness.detectChanges();
    expect(element.textContent).not.toContain('Las contraseñas no coinciden.');
    expect(saveButton(element).disabled).toBe(false);
  });

  it('FR-ACC-002 does not save when Enter is pressed with passwords that do not match', async () => {
    const element = await open('/auth/reset-password?token=link-token');
    type(input(element, 'new-password'), secret);
    type(input(element, 'password-confirmation'), `${secret}x`);
    harness.detectChanges();

    element.querySelector('form')?.dispatchEvent(new Event('submit'));
    await harness.fixture.whenStable();

    expect(execute).not.toHaveBeenCalled();
  });

  it('FR-ACC-002 keeps what was typed when the backend rejects it, and clears the message on typing', async () => {
    execute.mockReturnValue(
      throwError(() => ApiError.fromProblem('PASSWORD_TOO_WEAK', 'La contraseña no cumple.')),
    );
    const element = await open('/auth/reset-password?token=link-token');

    await fillAndSave(element);
    expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe(
      'La contraseña no cumple.',
    );
    expect(input(element, 'new-password').value).toBe(secret);
    expect(saveButton(element).disabled).toBe(false);

    type(input(element, 'password-confirmation'), `${secret}!`);
    harness.detectChanges();
    expect(element.querySelector('[role="alert"]')).toBeNull();
  });

  it('FR-ACC-002 saves with the token and shows the saved state', async () => {
    const answer = new Subject<void>();
    execute.mockReturnValue(answer);
    const element = await open('/auth/reset-password?token=link-token');

    await fillAndSave(element);
    expect(execute.mock.calls[0][0]).toBe('link-token');
    expect(saveButton(element).textContent?.trim()).toBe('Guardando…');

    answer.next();
    answer.complete();
    await harness.fixture.whenStable();
    expect(element.textContent).toContain(
      'Tu contraseña quedó guardada. Ya puedes iniciar sesión.',
    );
    expect(input(element, 'new-password')).toBeNull();
    harness.detectChanges();
    const signIn = element.querySelector('a[href="/auth/login"]') as HTMLAnchorElement;
    expect(signIn.textContent?.trim()).toBe('Iniciar sesión');
  });

  it('FR-ACC-002 shows the message of a used or expired link and offers a new one', async () => {
    execute.mockReturnValue(
      throwError(() => ApiError.fromProblem('PASSWORD_LINK_EXPIRED', 'Este enlace ya venció.')),
    );
    const element = await open('/auth/reset-password?token=link-token');

    await fillAndSave(element);

    expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe(
      'Este enlace ya venció.',
    );
    expect(input(element, 'new-password')).toBeNull();
    const link = element.querySelector('a') as HTMLAnchorElement;
    expect(link.textContent?.trim()).toBe('Pedir un enlace nuevo');
    link.click();
    await harness.fixture.whenStable();
    expect(TestBed.inject(Router).url).toBe('/auth/forgot-password');
  });

  it('FR-ACC-002 rejects a link without token', async () => {
    const element = await open('/auth/reset-password');

    expect(element.textContent).toContain('Este enlace no es válido.');
    expect(execute).not.toHaveBeenCalled();
  });

  it('NFR-UX-003 disables Save without connection, even with a valid password', async () => {
    const element = await open('/auth/reset-password?token=link-token');
    type(input(element, 'new-password'), secret);
    type(input(element, 'password-confirmation'), secret);
    harness.detectChanges();
    expect(saveButton(element).disabled).toBe(false);

    window.dispatchEvent(new Event('offline'));
    await harness.fixture.whenStable();

    expect(saveButton(element).disabled).toBe(true);
  });
});
