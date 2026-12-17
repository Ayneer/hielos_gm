// ADR-008: molecule with a label, a text input and its error message, linked for screen readers.

import { Component, computed, input, output } from '@angular/core';
import { FormFieldArgs } from '../../../arguments/form-field.args';
import { TextInputArgs } from '../../../arguments/text-input.args';
import { TextInputComponent } from '../../atoms/text-input/text-input.component';

@Component({
  imports: [TextInputComponent],
  selector: 'app-form-field',
  templateUrl: './form-field.component.html',
})
export class FormFieldComponent {
  readonly args = input.required<FormFieldArgs>();
  readonly valueChange = output<string>();

  protected readonly errorId = computed(() => `${this.args().id}-error`);
  protected readonly inputArgs = computed<TextInputArgs>(() => ({
    id: this.args().id,
    type: this.args().type,
    value: this.args().value,
    autocomplete: this.args().autocomplete,
    invalid: Boolean(this.args().error),
    describedBy: this.args().error ? this.errorId() : null,
  }));

  protected changeValue(value: string): void {
    this.valueChange.emit(value);
  }
}
