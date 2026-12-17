// FR-ACC-001: organism with the sign-in form: the email, the password with its eye, the message
// of a failure, Sign in and the way to recover a forgotten password. The page keeps the state.

import { Component, computed, input, output } from '@angular/core';
import { RouterLink } from '@angular/router';
import { AlertComponent } from '../../../../../../../shared/components/atoms/alert/alert.component';
import { ButtonComponent } from '../../../../../../../shared/components/atoms/button/button.component';
import { FormFieldComponent } from '../../../../../../../shared/components/molecules/form-field/form-field.component';
import { PasswordFieldComponent } from '../../../../../../../shared/components/molecules/password-field/password-field.component';
import { ButtonArgs } from '../../../../../../../shared/arguments/button.args';
import { FormFieldArgs } from '../../../../../../../shared/arguments/form-field.args';
import { PasswordFieldArgs } from '../../../../../../../shared/arguments/password-field.args';
import { SignInFormArgs } from '../../../arguments/sign-in-form.args';

@Component({
  imports: [
    AlertComponent,
    ButtonComponent,
    FormFieldComponent,
    PasswordFieldComponent,
    RouterLink,
  ],
  selector: 'app-sign-in-form',
  templateUrl: './sign-in-form.component.html',
  styleUrl: './sign-in-form.component.scss',
})
export class SignInFormComponent {
  readonly args = input.required<SignInFormArgs>();
  readonly emailChange = output<string>();
  readonly passwordChange = output<string>();
  readonly signIn = output<void>();

  protected readonly emailArgs = computed<FormFieldArgs>(() => ({
    id: 'sign-in-email',
    label: 'Correo',
    type: 'email',
    value: this.args().email,
    autocomplete: 'email',
    error: this.args().showInvalidEmail
      ? 'Escribe un correo con la forma nombre@dominio.co.'
      : null,
  }));
  protected readonly passwordArgs = computed<PasswordFieldArgs>(() => ({
    id: 'sign-in-password',
    label: 'Contraseña',
    value: this.args().password,
    autocomplete: 'current-password',
  }));
  protected readonly signInArgs = computed<ButtonArgs>(() => ({
    label: 'Ingresar',
    type: 'submit',
    disabled: !this.args().canSignIn,
    busy: this.args().signingIn,
    busyLabel: 'Ingresando…',
  }));

  protected changeEmail(email: string): void {
    this.emailChange.emit(email);
  }

  protected changePassword(password: string): void {
    this.passwordChange.emit(password);
  }

  /** The page decides whether to sign in; the browser never sends the form by itself. */
  protected submitForm(event: Event): void {
    event.preventDefault();
    this.signIn.emit();
  }
}
