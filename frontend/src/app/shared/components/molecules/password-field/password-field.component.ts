// ADR-008 and NFR-SEC-001: molecule for a password. It hides what is typed and has a button to
// show it for a moment; the value never leaves the field except through valueChange.

import { Component, computed, input, output, signal } from '@angular/core';
import { ButtonArgs } from '../../../arguments/button.args';
import { PasswordFieldArgs } from '../../../arguments/password-field.args';
import { TextInputArgs } from '../../../arguments/text-input.args';
import { ButtonComponent } from '../../atoms/button/button.component';
import { TextInputComponent } from '../../atoms/text-input/text-input.component';

@Component({
  imports: [ButtonComponent, TextInputComponent],
  selector: 'app-password-field',
  templateUrl: './password-field.component.html',
})
export class PasswordFieldComponent {
  readonly args = input.required<PasswordFieldArgs>();
  readonly valueChange = output<string>();

  protected readonly visible = signal(false);
  protected readonly errorId = computed(() => `${this.args().id}-error`);
  protected readonly inputArgs = computed<TextInputArgs>(() => ({
    id: this.args().id,
    type: this.visible() ? 'text' : 'password',
    value: this.args().value,
    autocomplete: this.args().autocomplete,
    invalid: Boolean(this.args().error),
    describedBy: this.args().error ? this.errorId() : (this.args().describedBy ?? null),
  }));
  protected readonly toggleArgs = computed<ButtonArgs>(() => ({
    label: this.visible() ? 'Ocultar' : 'Mostrar',
    type: 'button',
    look: 'outline-secondary',
    accessibleName: this.visible() ? 'Ocultar contraseña' : 'Mostrar contraseña',
    pressed: this.visible(),
    controls: this.args().id,
  }));
}
