import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { PasswordFieldArgs } from '../../../arguments/password-field.args';
import { PasswordFieldComponent } from './password-field.component';

// ADR-008 and NFR-SEC-001: the password field molecule hides what is typed and lets the user show
// it for a moment, to check it before saving.

@Component({
  imports: [PasswordFieldComponent],
  template: '<app-password-field [args]="args()" (valueChange)="typed.push($event)" />',
})
class PasswordFieldHostComponent {
  readonly args = signal<PasswordFieldArgs>({
    id: 'password',
    label: 'Nueva contraseña',
    value: '',
    autocomplete: 'new-password',
  });
  readonly typed: string[] = [];
}

function render(args?: Partial<PasswordFieldArgs>) {
  const fixture = TestBed.createComponent(PasswordFieldHostComponent);
  if (args) {
    fixture.componentInstance.args.update((current) => ({ ...current, ...args }));
  }
  fixture.detectChanges();
  const element = fixture.nativeElement as HTMLElement;
  return {
    fixture,
    element,
    input: element.querySelector('input') as HTMLInputElement,
    toggle: element.querySelector('button') as HTMLButtonElement,
  };
}

describe('FR-ACC-002 PasswordFieldComponent', () => {
  it('FR-ACC-002 hides the password and labels the field', () => {
    const { element, input } = render();

    expect(input.type).toBe('password');
    expect(input.getAttribute('autocomplete')).toBe('new-password');
    expect(element.querySelector('label')?.getAttribute('for')).toBe('password');
    expect(element.querySelector('label')?.textContent?.trim()).toBe('Nueva contraseña');
  });

  it('FR-ACC-002 shows and hides the password with its button', () => {
    const { fixture, input, toggle } = render();

    expect(toggle.type).toBe('button');
    expect(toggle.getAttribute('aria-label')).toBe('Mostrar contraseña');
    expect(toggle.getAttribute('aria-pressed')).toBe('false');
    expect(toggle.getAttribute('aria-controls')).toBe('password');

    toggle.click();
    fixture.detectChanges();
    expect(input.type).toBe('text');
    expect(toggle.getAttribute('aria-label')).toBe('Ocultar contraseña');
    expect(toggle.getAttribute('aria-pressed')).toBe('true');

    toggle.click();
    fixture.detectChanges();
    expect(input.type).toBe('password');
    expect(toggle.getAttribute('aria-label')).toBe('Mostrar contraseña');
  });

  it('FR-ACC-001 puts the eye at the end of the field, with an icon and no text', () => {
    const { fixture, element, input, toggle } = render();
    const box = element.querySelector('.app-password-box') as HTMLElement;

    expect(box.contains(input)).toBe(true);
    expect(box.lastElementChild?.contains(toggle)).toBe(true);
    expect(toggle.textContent?.trim()).toBe('');
    const closedEye = toggle.querySelector('svg')?.innerHTML;

    toggle.click();
    fixture.detectChanges();

    expect(toggle.querySelector('svg')?.innerHTML).not.toBe(closedEye);
  });

  it('FR-ACC-001 keeps what was typed when the password is shown', () => {
    const { fixture, input, toggle } = render({ value: 'Hielo-2026' });

    toggle.click();
    fixture.detectChanges();

    expect(input.type).toBe('text');
    expect(input.value).toBe('Hielo-2026');
  });

  it('FR-ACC-002 tells each change of the typed password', () => {
    const { fixture, input } = render();

    input.value = 'Hielo-2026';
    input.dispatchEvent(new Event('input'));

    expect(fixture.componentInstance.typed).toEqual(['Hielo-2026']);
  });

  it('FR-ACC-002 shows the error under the field and links it', () => {
    const { element, input } = render({ error: 'Las contraseñas no coinciden.' });

    const error = element.querySelector('.invalid-feedback') as HTMLElement;
    expect(error.textContent?.trim()).toBe('Las contraseñas no coinciden.');
    expect(input.getAttribute('aria-describedby')).toBe('password-error');
  });

  it('FR-ACC-002 links the field to a description when there is no error', () => {
    const { element, input } = render({ describedBy: 'password-rules' });

    expect(element.querySelector('.invalid-feedback')).toBeNull();
    expect(input.getAttribute('aria-describedby')).toBe('password-rules');
  });
});
