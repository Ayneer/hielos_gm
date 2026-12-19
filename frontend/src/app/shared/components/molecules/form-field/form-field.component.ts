// ADR-008: molecule with a label, a text input and its error message, linked for screen readers.
// FR-ORG-002: it may show a hint under the input, also linked, and ask a phone for a keyboard with
// decimals.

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
  protected readonly hintId = computed(() => `${this.args().id}-hint`);
  /** The ids of the hint and of the error that describe the input, or null without them. */
  private readonly describedBy = computed(() => {
    const ids = [
      this.args().hint ? this.hintId() : null,
      this.args().error ? this.errorId() : null,
    ].filter((id) => id !== null);
    return ids.length === 0 ? null : ids.join(' ');
  });
  protected readonly inputArgs = computed<TextInputArgs>(() => ({
    id: this.args().id,
    type: this.args().type,
    value: this.args().value,
    autocomplete: this.args().autocomplete,
    inputMode: this.args().inputMode,
    invalid: Boolean(this.args().error),
    describedBy: this.describedBy(),
  }));

  protected changeValue(value: string): void {
    this.valueChange.emit(value);
  }
}
