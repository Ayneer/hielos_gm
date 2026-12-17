// FR-ACC-002: organism with the form of a new password: the password with its rules, its
// confirmation, the message of a failure and Save. The presenter of the page keeps the state.

import { Component, computed, input, output } from '@angular/core';
import { AlertComponent } from '../../../../../../../shared/components/atoms/alert/alert.component';
import { ButtonComponent } from '../../../../../../../shared/components/atoms/button/button.component';
import { PasswordFieldComponent } from '../../../../../../../shared/components/molecules/password-field/password-field.component';
import { ButtonArgs } from '../../../../../../../shared/arguments/button.args';
import { PasswordFieldArgs } from '../../../../../../../shared/arguments/password-field.args';
import { PasswordRulesArgs } from '../../../arguments/password-rules.args';
import { ResetPasswordFormArgs } from '../../../arguments/reset-password-form.args';
import { PasswordRulesComponent } from '../password-rules/password-rules.component';

@Component({
  imports: [AlertComponent, ButtonComponent, PasswordFieldComponent, PasswordRulesComponent],
  selector: 'app-reset-password-form',
  templateUrl: './reset-password-form.component.html',
})
export class ResetPasswordFormComponent {
  readonly args = input.required<ResetPasswordFormArgs>();
  readonly passwordChange = output<string>();
  readonly confirmationChange = output<string>();
  readonly save = output<void>();

  protected readonly passwordArgs = computed<PasswordFieldArgs>(() => ({
    id: 'new-password',
    label: 'Nueva contraseña',
    value: this.args().password,
    autocomplete: 'new-password',
    describedBy: 'password-rules',
  }));
  protected readonly rulesArgs = computed<PasswordRulesArgs>(() => ({
    id: 'password-rules',
    unmetRules: this.args().unmetRules,
  }));
  protected readonly confirmationArgs = computed<PasswordFieldArgs>(() => ({
    id: 'password-confirmation',
    label: 'Repite la contraseña',
    value: this.args().confirmation,
    autocomplete: 'new-password',
    error: this.args().showMismatch ? 'Las contraseñas no coinciden.' : null,
  }));
  protected readonly saveArgs = computed<ButtonArgs>(() => ({
    label: 'Guardar contraseña',
    type: 'submit',
    disabled: !this.args().canSave,
    busy: this.args().saving,
    busyLabel: 'Guardando…',
  }));

  protected changePassword(password: string): void {
    this.passwordChange.emit(password);
  }

  protected changeConfirmation(confirmation: string): void {
    this.confirmationChange.emit(confirmation);
  }

  /** The page decides whether to save; the browser never sends the form by itself. */
  protected submitForm(event: Event): void {
    event.preventDefault();
    this.save.emit();
  }
}
