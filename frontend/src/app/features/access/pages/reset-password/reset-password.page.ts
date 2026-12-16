// FR-ACC-002 and FR-ACC-009: the page of the link of the email, to create the first password
// (/auth/create-password) or reset it (/auth/reset-password). The page validates what the user
// types against the password rules (NewPassword) and keeps the state of the screen; its presenter
// sends the password and tells the page what to show through ResetPasswordView. Save waits for
// the connection (NFR-UX-003).

import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { APP_ENVIRONMENT } from '../../../../core/config/app-environment';
import { ConnectionStatusService } from '../../../../core/connection/connection-status.service';
import { AlertComponent } from '../../../../shared/components/atoms/alert/alert.component';
import { ResetPasswordFormArgs } from '../../arguments/reset-password-form.args';
import { ResetPasswordFormComponent } from '../../components/organisms/reset-password-form/reset-password-form.component';
import { NewPassword } from '../../model/new-password.model';
import { ResetPasswordPresenter } from '../../presenters/reset-password/reset-password.presenter';
import { ResetPasswordView } from '../../presenters/reset-password/reset-password.view';

/** Where the screen is: typing, saved, or with a link that no longer works. */
type ResetPasswordStatus = 'editing' | 'saved' | 'link-rejected';

@Component({
  imports: [AlertComponent, ResetPasswordFormComponent, RouterLink],
  selector: 'app-reset-password-page',
  templateUrl: './reset-password.page.html',
})
export class ResetPasswordPage implements ResetPasswordView {
  /** Own text for a link without token: the backend has not answered anything. */
  private static readonly MISSING_TOKEN_MESSAGE =
    'Este enlace no es válido. Pide uno nuevo con "Olvidé mi contraseña".';

  private readonly route = inject(ActivatedRoute);
  private readonly online = inject(ConnectionStatusService).online;
  private readonly presenter = new ResetPasswordPresenter(this);
  private readonly token = this.route.snapshot.queryParamMap.get('token')?.trim() ?? '';

  protected readonly businessName = inject(APP_ENVIRONMENT).businessName;
  /** The link of the initial administrator creates the first password (FR-ACC-009). */
  protected readonly creating = this.route.snapshot.data['purpose'] === 'create';

  protected readonly password = signal('');
  protected readonly confirmation = signal('');
  protected readonly saving = signal(false);
  protected readonly status = signal<ResetPasswordStatus>(
    this.token === '' ? 'link-rejected' : 'editing',
  );
  protected readonly errorMessage = signal<string | null>(
    this.token === '' ? ResetPasswordPage.MISSING_TOKEN_MESSAGE : null,
  );

  private readonly unmetRules = computed(() => NewPassword.unmetRules(this.password()));
  private readonly passwordsMatch = computed(
    () => this.confirmation() !== '' && this.confirmation() === this.password(),
  );
  private readonly canSave = computed(
    () =>
      this.online() && !this.saving() && this.unmetRules().length === 0 && this.passwordsMatch(),
  );

  protected readonly formArgs = computed<ResetPasswordFormArgs>(() => ({
    password: this.password(),
    confirmation: this.confirmation(),
    unmetRules: this.unmetRules(),
    showMismatch: this.confirmation() !== '' && !this.passwordsMatch(),
    canSave: this.canSave(),
    saving: this.saving(),
    errorMessage: this.errorMessage(),
  }));

  protected changePassword(text: string): void {
    this.password.set(text);
    this.errorMessage.set(null);
  }

  protected changeConfirmation(text: string): void {
    this.confirmation.set(text);
    this.errorMessage.set(null);
  }

  protected save(): void {
    if (this.canSave()) {
      this.errorMessage.set(null);
      this.presenter.save(this.token, NewPassword.of(this.password()));
    }
  }

  showSaving(saving: boolean): void {
    this.saving.set(saving);
  }

  showSaved(): void {
    this.status.set('saved');
  }

  showLinkRejected(message: string): void {
    this.errorMessage.set(message);
    this.status.set('link-rejected');
  }

  showError(message: string): void {
    this.errorMessage.set(message);
  }
}
