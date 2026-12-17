import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ResetPasswordFormArgs } from '../../../arguments/reset-password-form.args';
import { PasswordRule } from '../../../../../shared/model/password-rule.model';
import { ResetPasswordFormComponent } from './reset-password-form.component';

// FR-ACC-002: the form with the new password, its confirmation, the rules and Save.

const editing: ResetPasswordFormArgs = {
  password: '',
  confirmation: '',
  unmetRules: Object.values(PasswordRule),
  showMismatch: false,
  canSave: false,
  saving: false,
  errorMessage: null,
};

@Component({
  imports: [ResetPasswordFormComponent],
  template: `<app-reset-password-form
    [args]="args()"
    (passwordChange)="events.push('password:' + $event)"
    (confirmationChange)="events.push('confirmation:' + $event)"
    (save)="events.push('save')"
  />`,
})
class ResetPasswordFormHostComponent {
  readonly args = signal<ResetPasswordFormArgs>(editing);
  readonly events: string[] = [];
}

function render(args: Partial<ResetPasswordFormArgs> = {}) {
  const fixture = TestBed.createComponent(ResetPasswordFormHostComponent);
  fixture.componentInstance.args.set({ ...editing, ...args });
  fixture.detectChanges();
  const element = fixture.nativeElement as HTMLElement;
  const inputs = Array.from(element.querySelectorAll('input'));
  const save = element.querySelector('button[type="submit"]') as HTMLButtonElement;
  return { fixture, element, password: inputs[0], confirmation: inputs[1], save };
}

function type(input: HTMLInputElement, value: string): void {
  input.value = value;
  input.dispatchEvent(new Event('input'));
}

describe('FR-ACC-002 ResetPasswordFormComponent', () => {
  it('FR-ACC-002 has the new password, its confirmation and the rules, and tells each change', () => {
    const { fixture, element, password, confirmation } = render();

    expect(element.querySelector('label[for="new-password"]')?.textContent?.trim()).toBe(
      'Nueva contraseña',
    );
    expect(element.querySelector('label[for="password-confirmation"]')?.textContent?.trim()).toBe(
      'Repite la contraseña',
    );
    expect(password.getAttribute('autocomplete')).toBe('new-password');
    expect(password.getAttribute('aria-describedby')).toBe('password-rules');
    expect(element.querySelectorAll('li')).toHaveLength(5);

    type(password, 'Hielo-2026');
    type(confirmation, 'Hielo-2026');
    expect(fixture.componentInstance.events).toEqual([
      'password:Hielo-2026',
      'confirmation:Hielo-2026',
    ]);
  });

  it('FR-ACC-002 keeps Save disabled until the presenter allows it', () => {
    expect(render().save.disabled).toBe(true);
    expect(render({ canSave: true }).save.disabled).toBe(false);
  });

  it('FR-ACC-002 sends the form with Save', () => {
    const { fixture, save } = render({ canSave: true });

    save.click();

    expect(fixture.componentInstance.events).toEqual(['save']);
  });

  it('FR-ACC-002 shows when the passwords do not match', () => {
    const { element } = render({ showMismatch: true });

    expect(element.querySelector('#password-confirmation-error')?.textContent?.trim()).toBe(
      'Las contraseñas no coinciden.',
    );
  });

  it('FR-ACC-002 shows that it is saving and the message of a failure', () => {
    const { element, save } = render({
      canSave: false,
      saving: true,
      errorMessage: 'No hay conexión con el servidor.',
    });

    expect(save.textContent?.trim()).toBe('Guardando…');
    expect(element.querySelector('[role="alert"]')?.textContent?.trim()).toBe(
      'No hay conexión con el servidor.',
    );
  });

  it('FR-ACC-002 keeps the browser from sending the form by itself and tells the page', () => {
    const { fixture, element } = render({ canSave: true });
    const submit = new Event('submit', { cancelable: true });

    element.querySelector('form')?.dispatchEvent(submit);

    expect(submit.defaultPrevented).toBe(true);
    expect(fixture.componentInstance.events).toContain('save');
  });
});
