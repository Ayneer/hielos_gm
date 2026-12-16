// FR-ACC-002: the page that asks for a new password link. The page validates the email while the
// user types (EmailAddress) and keeps the state of the screen; its presenter sends the request and
// tells the page what to show through ForgotPasswordView. Send waits for the connection
// (NFR-UX-003).

import { Component, computed, inject, signal } from '@angular/core';
import { APP_ENVIRONMENT } from '../../../../core/config/app-environment';
import { ConnectionStatusService } from '../../../../core/connection/connection-status.service';
import { AlertComponent } from '../../../../shared/components/atoms/alert/alert.component';
import { ForgotPasswordFormArgs } from '../../arguments/forgot-password-form.args';
import { ForgotPasswordFormComponent } from '../../components/organisms/forgot-password-form/forgot-password-form.component';
import { EmailAddress } from '../../model/email-address.model';
import { ForgotPasswordPresenter } from '../../presenters/forgot-password/forgot-password.presenter';
import { ForgotPasswordView } from '../../presenters/forgot-password/forgot-password.view';

@Component({
  imports: [AlertComponent, ForgotPasswordFormComponent],
  selector: 'app-forgot-password-page',
  templateUrl: './forgot-password.page.html',
})
export class ForgotPasswordPage implements ForgotPasswordView {
  private readonly online = inject(ConnectionStatusService).online;
  private readonly presenter = new ForgotPasswordPresenter(this);

  protected readonly businessName = inject(APP_ENVIRONMENT).businessName;
  protected readonly email = signal('');
  protected readonly sending = signal(false);
  protected readonly sent = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  private readonly emailValid = computed(() => EmailAddress.isValid(this.email()));

  protected readonly formArgs = computed<ForgotPasswordFormArgs>(() => ({
    email: this.email(),
    showInvalidEmail: this.email().trim() !== '' && !this.emailValid(),
    canSend: this.online() && this.emailValid() && !this.sending(),
    sending: this.sending(),
    errorMessage: this.errorMessage(),
  }));

  protected changeEmail(text: string): void {
    this.email.set(text);
    this.errorMessage.set(null);
  }

  protected send(): void {
    if (this.formArgs().canSend) {
      this.errorMessage.set(null);
      this.presenter.send(this.email());
    }
  }

  showSending(sending: boolean): void {
    this.sending.set(sending);
  }

  showSent(): void {
    this.sent.set(true);
  }

  showError(message: string): void {
    this.errorMessage.set(message);
  }
}
