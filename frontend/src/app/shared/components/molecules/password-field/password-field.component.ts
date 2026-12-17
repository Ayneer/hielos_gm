// ADR-008 and NFR-SEC-001: molecule for a password. It hides what is typed and has an eye at the
// end of the field to show it for a moment (FR-ACC-001); the value never leaves the field except
// through valueChange.

import { Component, computed, input, output, signal } from '@angular/core';
import { IconButtonArgs } from '../../../arguments/icon-button.args';
import { PasswordFieldArgs } from '../../../arguments/password-field.args';
import { TextInputArgs } from '../../../arguments/text-input.args';
import { IconButtonComponent } from '../../atoms/icon-button/icon-button.component';
import { TextInputComponent } from '../../atoms/text-input/text-input.component';

@Component({
  imports: [IconButtonComponent, TextInputComponent],
  selector: 'app-password-field',
  templateUrl: './password-field.component.html',
  styleUrl: './password-field.component.scss',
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
    endButton: true,
  }));
  protected readonly toggleArgs = computed<IconButtonArgs>(() => ({
    icon: this.visible() ? 'eye-off' : 'eye',
    accessibleName: this.visible() ? 'Ocultar contraseña' : 'Mostrar contraseña',
    pressed: this.visible(),
    controls: this.args().id,
  }));

  protected changeValue(value: string): void {
    this.valueChange.emit(value);
  }

  protected toggleVisibility(): void {
    this.visible.update((visible) => !visible);
  }
}
