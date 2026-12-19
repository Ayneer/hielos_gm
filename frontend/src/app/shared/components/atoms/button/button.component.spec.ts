import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ButtonArgs } from '../../../arguments/button.args';
import { ButtonComponent } from './button.component';

// ADR-008: the button atom, of touch size (NFR-UX-003), for sending a form or for an action.

@Component({
  imports: [ButtonComponent],
  template: `<form (submit)="submitted = submitted + 1; $event.preventDefault()">
    <app-button [args]="args()" (pressed)="pressed = pressed + 1" />
  </form>`,
})
class ButtonHostComponent {
  readonly args = signal<ButtonArgs>({ label: 'Guardar', type: 'submit' });
  pressed = 0;
  submitted = 0;
}

function render(args: ButtonArgs) {
  const fixture = TestBed.createComponent(ButtonHostComponent);
  fixture.componentInstance.args.set(args);
  fixture.detectChanges();
  const button = (fixture.nativeElement as HTMLElement).querySelector(
    'button',
  ) as HTMLButtonElement;
  return { fixture, button };
}

describe('FR-ACC-002 ButtonComponent', () => {
  it('FR-ACC-002 sends its form and tells that it was pressed', () => {
    const { fixture, button } = render({ label: 'Guardar', type: 'submit' });

    button.click();

    expect(button.type).toBe('submit');
    expect(button.textContent?.trim()).toBe('Guardar');
    expect(button.classList).toContain('btn-primary');
    expect(fixture.componentInstance.submitted).toBe(1);
    expect(fixture.componentInstance.pressed).toBe(1);
  });

  it('FR-ACC-002 is a plain button with another look when asked', () => {
    const { fixture, button } = render({
      label: 'Mostrar',
      type: 'button',
      look: 'outline-secondary',
    });

    button.click();

    expect(button.type).toBe('button');
    expect(button.classList).toContain('btn-outline-secondary');
    expect(fixture.componentInstance.submitted).toBe(0);
    expect(fixture.componentInstance.pressed).toBe(1);
  });

  it('FR-ACC-002 cannot be pressed while disabled', () => {
    const { button } = render({ label: 'Guardar', type: 'submit', disabled: true });

    expect(button.disabled).toBe(true);
  });

  it('FR-ACC-002 shows that the action is in progress and cannot be pressed again', () => {
    const { button } = render({
      label: 'Guardar',
      type: 'submit',
      busyLabel: 'Guardando…',
      busy: true,
    });

    expect(button.disabled).toBe(true);
    expect(button.getAttribute('aria-busy')).toBe('true');
    expect(button.textContent?.trim()).toBe('Guardando…');
  });

  it('FR-ACC-003 shows a spinner only while the action is in progress', () => {
    const busy = render({
      label: 'Ingresar',
      type: 'submit',
      busyLabel: 'Ingresando…',
      busy: true,
    });
    const spinner = busy.button.querySelector('.spinner-border');

    expect(spinner).not.toBeNull();
    expect(spinner?.getAttribute('aria-hidden')).toBe('true');

    const idle = render({ label: 'Ingresar', type: 'submit' });
    expect(idle.button.querySelector('.spinner-border')).toBeNull();
  });

  it('FR-ACC-002 keeps its label while busy when there is no busy label', () => {
    const { button } = render({ label: 'Guardar', type: 'submit', busy: true });

    expect(button.textContent?.trim()).toBe('Guardar');
  });

  it('FR-ACC-002 can have a name for screen readers and a pressed state', () => {
    const { button } = render({
      label: 'Mostrar',
      type: 'button',
      accessibleName: 'Mostrar contraseña',
      pressed: true,
      controls: 'password',
    });

    expect(button.getAttribute('aria-label')).toBe('Mostrar contraseña');
    expect(button.getAttribute('aria-pressed')).toBe('true');
    expect(button.getAttribute('aria-controls')).toBe('password');
  });

  it('FR-ORG-002 shows its Bootstrap icon before the label, hidden from screen readers', () => {
    const { button } = render({ label: 'Nuevo almacenamiento', type: 'button', icon: 'plus-lg' });
    const icon = button.querySelector('i');

    expect(icon?.classList).toContain('bi');
    expect(icon?.classList).toContain('bi-plus-lg');
    expect(icon?.getAttribute('aria-hidden')).toBe('true');
    expect(button.textContent?.trim()).toBe('Nuevo almacenamiento');
    expect(render({ label: 'Guardar', type: 'submit' }).button.querySelector('i')).toBeNull();
  });

  it('FR-ORG-002 shows the spinner instead of its icon while busy', () => {
    const { button } = render({ label: 'Crear', type: 'submit', icon: 'plus-lg', busy: true });

    expect(button.querySelector('i')).toBeNull();
    expect(button.querySelector('.spinner-border')).not.toBeNull();
  });
});
