import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { SignInFormArgs } from '../../../arguments/sign-in-form.args';
import { SignInFormComponent } from './sign-in-form.component';

// FR-ACC-001: the form that signs in with the email and the password.

const empty: SignInFormArgs = {
  email: '',
  password: '',
  showInvalidEmail: false,
  canSignIn: false,
  signingIn: false,
  errorMessage: null,
};

@Component({
  imports: [SignInFormComponent],
  template: `<app-sign-in-form
    [args]="args()"
    (emailChange)="events.push('email:' + $event)"
    (passwordChange)="events.push('password:' + $event)"
    (signIn)="events.push('signIn')"
  />`,
})
class SignInFormHostComponent {
  readonly args = signal<SignInFormArgs>(empty);
  readonly events: string[] = [];
}

function render(args: Partial<SignInFormArgs> = {}) {
  TestBed.configureTestingModule({ providers: [provideRouter([])] });
  const fixture = TestBed.createComponent(SignInFormHostComponent);
  fixture.componentInstance.args.set({ ...empty, ...args });
  fixture.detectChanges();
  const element = fixture.nativeElement as HTMLElement;
  return {
    fixture,
    element,
    email: element.querySelector('#sign-in-email') as HTMLInputElement,
    password: element.querySelector('#sign-in-password') as HTMLInputElement,
    signIn: element.querySelector('button[type="submit"]') as HTMLButtonElement,
  };
}

describe('FR-ACC-001 SignInFormComponent', () => {
  it('FR-ACC-001 asks for the email and the current password and tells each change', () => {
    const { fixture, element, email, password } = render();

    expect(element.querySelector('label[for="sign-in-email"]')?.textContent?.trim()).toBe('Correo');
    expect(element.querySelector('label[for="sign-in-password"]')?.textContent?.trim()).toBe(
      'Contraseña',
    );
    expect(email.type).toBe('email');
    expect(email.getAttribute('autocomplete')).toBe('email');
    expect(password.type).toBe('password');
    expect(password.getAttribute('autocomplete')).toBe('current-password');

    email.value = 'ana@hielosgm.co';
    email.dispatchEvent(new Event('input'));
    password.value = 'Hielo-2026';
    password.dispatchEvent(new Event('input'));
    expect(fixture.componentInstance.events).toEqual([
      'email:ana@hielosgm.co',
      'password:Hielo-2026',
    ]);
  });

  it('FR-ACC-001 lets the user see the typed password with the eye at the end of the field', () => {
    const { fixture, element, password } = render({ password: 'Hielo-2026' });

    (element.querySelector('[aria-label="Mostrar contraseña"]') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(password.type).toBe('text');
    expect(fixture.componentInstance.events).toEqual([]);
  });

  it('FR-ACC-001 explains the form of a valid email', () => {
    const { element } = render({ email: 'ana@', showInvalidEmail: true });

    expect(element.querySelector('#sign-in-email-error')?.textContent?.trim()).toBe(
      'Escribe un correo con la forma nombre@dominio.co.',
    );
  });

  it('FR-ACC-001 signs in only when the page allows it', () => {
    expect(render().signIn.disabled).toBe(true);
    TestBed.resetTestingModule();

    const { fixture, signIn } = render({ canSignIn: true });
    expect(signIn.textContent?.trim()).toBe('Ingresar');
    signIn.click();

    expect(fixture.componentInstance.events).toEqual(['signIn']);
  });

  it('FR-ACC-001 shows that it is signing in and the message of a failure', () => {
    const { element, signIn } = render({
      signingIn: true,
      errorMessage: 'El correo o la contraseña no son correctos.',
    });

    expect(signIn.textContent?.trim()).toBe('Ingresando…');
    expect(signIn.disabled).toBe(true);
    expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe(
      'El correo o la contraseña no son correctos.',
    );
  });

  it('FR-ACC-001 offers to recover a forgotten password', () => {
    const { element } = render();

    const link = element.querySelector('a') as HTMLAnchorElement;
    expect(link.textContent?.trim()).toBe('¿Olvidaste tu contraseña?');
    expect(link.getAttribute('href')).toBe('/auth/forgot-password');
  });

  it('FR-ACC-001 keeps the browser from sending the form by itself and tells the page', () => {
    const { fixture, element } = render({ canSignIn: true });
    const submit = new Event('submit', { cancelable: true });

    element.querySelector('form')?.dispatchEvent(submit);

    expect(submit.defaultPrevented).toBe(true);
    expect(fixture.componentInstance.events).toContain('signIn');
  });
});
