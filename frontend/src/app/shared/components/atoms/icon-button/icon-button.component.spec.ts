import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { IconButtonArgs } from '../../../arguments/icon-button.args';
import { IconButtonComponent } from './icon-button.component';

// ADR-008: the icon button atom, of touch size (NFR-UX-003). It has no visible text, so its name
// for screen readers is required; it never sends the form that holds it.

@Component({
  imports: [IconButtonComponent],
  template: `<form (submit)="submitted = submitted + 1; $event.preventDefault()">
    <app-icon-button [args]="args()" (pressed)="pressed = pressed + 1" />
  </form>`,
})
class IconButtonHostComponent {
  readonly args = signal<IconButtonArgs>({ icon: 'eye', accessibleName: 'Mostrar contraseña' });
  pressed = 0;
  submitted = 0;
}

function render(args?: IconButtonArgs) {
  const fixture = TestBed.createComponent(IconButtonHostComponent);
  if (args) {
    fixture.componentInstance.args.set(args);
  }
  fixture.detectChanges();
  const element = fixture.nativeElement as HTMLElement;
  return { fixture, element, button: element.querySelector('button') as HTMLButtonElement };
}

describe('FR-ACC-001 IconButtonComponent', () => {
  it('FR-ACC-001 tells that it was pressed without sending its form', () => {
    const { fixture, button } = render();

    button.click();

    expect(button.type).toBe('button');
    expect(fixture.componentInstance.pressed).toBe(1);
    expect(fixture.componentInstance.submitted).toBe(0);
  });

  it('FR-ACC-001 has a name for screen readers and hides its drawing from them', () => {
    const { element, button } = render();

    expect(button.getAttribute('aria-label')).toBe('Mostrar contraseña');
    expect(button.textContent?.trim()).toBe('');
    const icon = element.querySelector('svg') as SVGElement;
    expect(icon.getAttribute('aria-hidden')).toBe('true');
    expect(icon.getAttribute('focusable')).toBe('false');
  });

  it('FR-ACC-001 draws a different icon for each name', () => {
    const shapes = (['eye', 'eye-off'] as const).map((icon) => {
      const { element } = render({ icon, accessibleName: icon });
      return element.querySelector('svg')?.innerHTML;
    });

    expect(shapes[0]).toBeTruthy();
    expect(shapes[1]).toBeTruthy();
    expect(shapes[0]).not.toBe(shapes[1]);
  });

  it('FR-ACC-001 says whether it is on and what it changes, only when told', () => {
    expect(render().button.getAttribute('aria-pressed')).toBeNull();
    expect(render().button.getAttribute('aria-controls')).toBeNull();

    const { button } = render({
      icon: 'eye-off',
      accessibleName: 'Ocultar contraseña',
      pressed: true,
      controls: 'password',
    });

    expect(button.getAttribute('aria-pressed')).toBe('true');
    expect(button.getAttribute('aria-controls')).toBe('password');
  });

  it('FR-ACC-001 cannot be pressed while disabled', () => {
    const { fixture, button } = render({
      icon: 'eye',
      accessibleName: 'Mostrar contraseña',
      disabled: true,
    });

    button.click();

    expect(button.disabled).toBe(true);
    expect(fixture.componentInstance.pressed).toBe(0);
  });
});
