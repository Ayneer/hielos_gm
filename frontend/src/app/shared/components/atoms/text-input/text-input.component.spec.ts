import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { TextInputArgs } from '../../../arguments/text-input.args';
import { TextInputComponent } from './text-input.component';

// ADR-008: the text input atom. It shows the value it receives and tells each change; the parent
// keeps the value.

@Component({
  imports: [TextInputComponent],
  template: '<app-text-input [args]="args()" (valueChange)="typed.push($event)" />',
})
class TextInputHostComponent {
  readonly args = signal<TextInputArgs>({ id: 'email', type: 'email', value: '' });
  readonly typed: string[] = [];
}

function render(args: TextInputArgs) {
  const fixture = TestBed.createComponent(TextInputHostComponent);
  fixture.componentInstance.args.set(args);
  fixture.detectChanges();
  const input = (fixture.nativeElement as HTMLElement).querySelector('input') as HTMLInputElement;
  return { fixture, input };
}

describe('FR-ACC-002 TextInputComponent', () => {
  it('FR-ACC-002 shows the value and tells each change', () => {
    const { fixture, input } = render({
      id: 'email',
      type: 'email',
      value: 'ana@',
      autocomplete: 'email',
    });

    expect(input.id).toBe('email');
    expect(input.type).toBe('email');
    expect(input.value).toBe('ana@');
    expect(input.getAttribute('autocomplete')).toBe('email');

    input.value = 'ana@hielosgm.co';
    input.dispatchEvent(new Event('input'));

    expect(fixture.componentInstance.typed).toEqual(['ana@hielosgm.co']);
  });

  it('FR-ACC-002 marks an invalid value and links it to its message', () => {
    const { input } = render({
      id: 'email',
      type: 'email',
      value: 'ana@',
      invalid: true,
      describedBy: 'email-error',
    });

    expect(input.classList).toContain('is-invalid');
    expect(input.getAttribute('aria-invalid')).toBe('true');
    expect(input.getAttribute('aria-describedby')).toBe('email-error');
  });

  it('FR-ACC-002 leaves out the optional attributes when they are not given', () => {
    const { input } = render({ id: 'name', type: 'text', value: '' });

    expect(input.classList).not.toContain('is-invalid');
    expect(input.hasAttribute('aria-invalid')).toBe(false);
    expect(input.hasAttribute('aria-describedby')).toBe(false);
    expect(input.hasAttribute('autocomplete')).toBe(false);
  });

  it('FR-ACC-001 leaves room for a button at the end only when told', () => {
    expect(render({ id: 'email', type: 'email', value: '' }).input.classList).not.toContain(
      'app-text-input-end-button',
    );

    const { input } = render({ id: 'password', type: 'password', value: '', endButton: true });

    expect(input.classList).toContain('app-text-input-end-button');
  });

  it('FR-ORG-002 asks the phone for a keyboard with decimals only when told', () => {
    expect(render({ id: 'name', type: 'text', value: '' }).input.hasAttribute('inputmode')).toBe(
      false,
    );

    const { input } = render({ id: 'capacity', type: 'text', value: '', inputMode: 'decimal' });

    expect(input.getAttribute('inputmode')).toBe('decimal');
  });
});
