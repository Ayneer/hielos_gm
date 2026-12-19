import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { FormFieldArgs } from '../../../arguments/form-field.args';
import { FormFieldComponent } from './form-field.component';

// ADR-008: the form field molecule: a label, a text input and its error message, linked for
// screen readers.

@Component({
  imports: [FormFieldComponent],
  template: '<app-form-field [args]="args()" (valueChange)="typed.push($event)" />',
})
class FormFieldHostComponent {
  readonly args = signal<FormFieldArgs>({ id: 'email', label: 'Correo', type: 'email', value: '' });
  readonly typed: string[] = [];
}

function render(args: FormFieldArgs) {
  const fixture = TestBed.createComponent(FormFieldHostComponent);
  fixture.componentInstance.args.set(args);
  fixture.detectChanges();
  const element = fixture.nativeElement as HTMLElement;
  return { fixture, element, input: element.querySelector('input') as HTMLInputElement };
}

describe('FR-ACC-002 FormFieldComponent', () => {
  it('FR-ACC-002 labels the input and tells each change', () => {
    const { fixture, element, input } = render({
      id: 'email',
      label: 'Correo',
      type: 'email',
      value: '',
      autocomplete: 'email',
    });

    expect(element.querySelector('label')?.getAttribute('for')).toBe('email');
    expect(element.querySelector('label')?.textContent?.trim()).toBe('Correo');
    expect(input.getAttribute('autocomplete')).toBe('email');
    expect(element.querySelector('.invalid-feedback')).toBeNull();

    input.value = 'ana@hielosgm.co';
    input.dispatchEvent(new Event('input'));
    expect(fixture.componentInstance.typed).toEqual(['ana@hielosgm.co']);
  });

  it('FR-ACC-002 shows the error under the input and links it', () => {
    const { element, input } = render({
      id: 'email',
      label: 'Correo',
      type: 'email',
      value: 'ana@',
      error: 'Escribe un correo con la forma nombre@dominio.co.',
    });

    const error = element.querySelector('.invalid-feedback') as HTMLElement;
    expect(error.id).toBe('email-error');
    expect(error.textContent?.trim()).toBe('Escribe un correo con la forma nombre@dominio.co.');
    expect(input.getAttribute('aria-describedby')).toBe('email-error');
    expect(input.getAttribute('aria-invalid')).toBe('true');
  });

  it('FR-ORG-002 shows a hint under the input and links it with the error', () => {
    const { element, input } = render({
      id: 'capacity',
      label: 'Capacidad (kg)',
      type: 'text',
      value: '0',
      inputMode: 'decimal',
      hint: 'Usa coma para los decimales, por ejemplo 1.500,5.',
      error: 'Escribe una capacidad mayor que 0, con hasta 3 decimales.',
    });

    const hint = element.querySelector('.form-text') as HTMLElement;
    expect(hint.id).toBe('capacity-hint');
    expect(hint.textContent?.trim()).toBe('Usa coma para los decimales, por ejemplo 1.500,5.');
    expect(input.getAttribute('aria-describedby')).toBe('capacity-hint capacity-error');
    expect(input.getAttribute('inputmode')).toBe('decimal');
  });

  it('FR-ORG-002 links only the hint while there is no error', () => {
    const { element, input } = render({
      id: 'capacity',
      label: 'Capacidad (kg)',
      type: 'text',
      value: '',
      hint: 'Usa coma para los decimales, por ejemplo 1.500,5.',
    });

    expect(element.querySelector('.invalid-feedback')).toBeNull();
    expect(input.getAttribute('aria-describedby')).toBe('capacity-hint');
  });
});
