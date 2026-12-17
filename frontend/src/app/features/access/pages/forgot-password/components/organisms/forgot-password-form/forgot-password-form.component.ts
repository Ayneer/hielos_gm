// FR-ACC-002: organism with the form that asks for a new password link: the email, the message of
// a failure and Send. The presenter of the page keeps the state.

import { Component, computed, input, output } from '@angular/core';
import { AlertComponent } from '../../../../../../../shared/components/atoms/alert/alert.component';
import { ButtonComponent } from '../../../../../../../shared/components/atoms/button/button.component';
import { FormFieldComponent } from '../../../../../../../shared/components/molecules/form-field/form-field.component';
import { ButtonArgs } from '../../../../../../../shared/arguments/button.args';
import { FormFieldArgs } from '../../../../../../../shared/arguments/form-field.args';
import { ForgotPasswordFormArgs } from '../../../arguments/forgot-password-form.args';

@Component({
  imports: [AlertComponent, ButtonComponent, FormFieldComponent],
  selector: 'app-forgot-password-form',
  templateUrl: './forgot-password-form.component.html',
})
export class ForgotPasswordFormComponent {
  readonly args = input.required<ForgotPasswordFormArgs>();
  readonly emailChange = output<string>();
  readonly send = output<void>();

  protected readonly emailArgs = computed<FormFieldArgs>(() => ({
    id: 'recovery-email',
    label: 'Correo',
    type: 'email',
    value: this.args().email,
    autocomplete: 'email',
    error: this.args().showInvalidEmail
      ? 'Escribe un correo con la forma nombre@dominio.co.'
      : null,
  }));
  protected readonly sendArgs = computed<ButtonArgs>(() => ({
    label: 'Enviar enlace',
    type: 'submit',
    disabled: !this.args().canSend,
    busy: this.args().sending,
    busyLabel: 'Enviando…',
  }));

  protected changeEmail(email: string): void {
    this.emailChange.emit(email);
  }

  /** The page decides whether to send; the browser never sends the form by itself. */
  protected submitForm(event: Event): void {
    event.preventDefault();
    this.send.emit();
  }
}
