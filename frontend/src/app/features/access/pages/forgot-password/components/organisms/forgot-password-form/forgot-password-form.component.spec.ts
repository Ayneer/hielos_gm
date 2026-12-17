import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ForgotPasswordFormArgs } from '../../../arguments/forgot-password-form.args';
import { ForgotPasswordFormComponent } from './forgot-password-form.component';

// FR-ACC-002: the form that asks for a new password link with the email.

const empty: ForgotPasswordFormArgs = {
  email: '',
  showInvalidEmail: false,
  canSend: false,
  sending: false,
  errorMessage: null,
};

@Component({
  imports: [ForgotPasswordFormComponent],
  template: `<app-forgot-password-form
    [args]="args()"
    (emailChange)="events.push('email:' + $event)"
    (send)="events.push('send')"
  />`,
})
class ForgotPasswordFormHostComponent {
  readonly args = signal<ForgotPasswordFormArgs>(empty);
  readonly events: string[] = [];
}

function render(args: Partial<ForgotPasswordFormArgs> = {}) {
  const fixture = TestBed.createComponent(ForgotPasswordFormHostComponent);
  fixture.componentInstance.args.set({ ...empty, ...args });
  fixture.detectChanges();
  const element = fixture.nativeElement as HTMLElement;
  return {
    fixture,
    element,
    email: element.querySelector('input') as HTMLInputElement,
    send: element.querySelector('button[type="submit"]') as HTMLButtonElement,
  };
}

describe('FR-ACC-002 ForgotPasswordFormComponent', () => {
  it('FR-ACC-002 asks for the email and tells each change', () => {
    const { fixture, element, email } = render();

    expect(element.querySelector('label[for="recovery-email"]')?.textContent?.trim()).toBe(
      'Correo',
    );
    expect(email.type).toBe('email');
    expect(email.getAttribute('autocomplete')).toBe('email');

    email.value = 'ana@hielosgm.co';
    email.dispatchEvent(new Event('input'));
    expect(fixture.componentInstance.events).toEqual(['email:ana@hielosgm.co']);
  });

  it('FR-ACC-002 explains the form of a valid email', () => {
    const { element } = render({ email: 'ana@', showInvalidEmail: true });

    expect(element.querySelector('#recovery-email-error')?.textContent?.trim()).toBe(
      'Escribe un correo con la forma nombre@dominio.co.',
    );
  });

  it('FR-ACC-002 sends only when the presenter allows it', () => {
    expect(render().send.disabled).toBe(true);

    const { fixture, send } = render({ email: 'ana@hielosgm.co', canSend: true });
    send.click();

    expect(fixture.componentInstance.events).toEqual(['send']);
  });

  it('FR-ACC-002 shows that it is sending and the message of a failure', () => {
    const { element, send } = render({
      sending: true,
      errorMessage: 'No hay conexión con el servidor.',
    });

    expect(send.textContent?.trim()).toBe('Enviando…');
    expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe(
      'No hay conexión con el servidor.',
    );
  });

  it('FR-ACC-002 keeps the browser from sending the form by itself and tells the page', () => {
    const { fixture, element } = render({ email: 'ana@hielosgm.co', canSend: true });
    const submit = new Event('submit', { cancelable: true });

    element.querySelector('form')?.dispatchEvent(submit);

    expect(submit.defaultPrevented).toBe(true);
    expect(fixture.componentInstance.events).toContain('send');
  });
});
