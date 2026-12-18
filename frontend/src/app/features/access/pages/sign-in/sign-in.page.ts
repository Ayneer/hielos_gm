// FR-ACC-001: the sign-in page. The page checks the form of the email and that the password is not
// empty while the user types, and keeps the state of the screen; its presenter signs in and tells
// the page what to show through SignInView. The password rules of FR-ACC-002 do not apply here.
// Sign in waits for the connection (NFR-UX-003). After signing in the page opens the main screen;
// the session itself stays in the HttpOnly cookie (ADR-009). FR-ACC-003: when the session ended
// by itself, the navigation brings the detail of the backend and the page shows it as a notice.
// While signing in, a loading layer covers the screen and the page is inert, so no link or field
// can be used until the main screen opens or the attempt fails.

import { Component, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { APP_ENVIRONMENT } from '../../../../core/config/app-environment';
import { ConnectionStatusService } from '../../../../core/connection/connection-status.service';
import { AlertArgs } from '../../../../shared/arguments/alert.args';
import { LoadingOverlayArgs } from '../../../../shared/arguments/loading-overlay.args';
import { AlertComponent } from '../../../../shared/components/atoms/alert/alert.component';
import { LoadingOverlayComponent } from '../../../../shared/components/atoms/loading-overlay/loading-overlay.component';
import { SessionEndedNotice } from '../../../../shared/model/session-ended-notice.model';
import { SignInFormArgs } from './arguments/sign-in-form.args';
import { SignInFormComponent } from './components/organisms/sign-in-form/sign-in-form.component';
import { EmailAddress } from '../../shared/model/email-address.model';
import { RawPassword } from '../../shared/model/raw-password.model';
import { SignInPresenter } from './presenters/sign-in/sign-in.presenter';
import { SignInView } from './interfaces/sign-in.view';

@Component({
  imports: [SignInFormComponent, AlertComponent, LoadingOverlayComponent],
  selector: 'app-sign-in-page',
  templateUrl: './sign-in.page.html',
})
export class SignInPage implements SignInView {
  private readonly router = inject(Router);
  private readonly online = inject(ConnectionStatusService).online;
  private readonly presenter = new SignInPresenter(this);

  protected readonly businessName = inject(APP_ENVIRONMENT).businessName;
  // A layout created by this navigation renders the page once the navigation has ended, so the
  // page reads the navigation in progress or, if there is none, the one that brought it here.
  protected readonly sessionEndedMessage = SessionEndedNotice.read(
    (this.router.currentNavigation() ?? this.router.lastSuccessfulNavigation())?.extras.state,
  );
  protected readonly noticeArgs: AlertArgs = { tone: 'info' };
  protected readonly signingInArgs: LoadingOverlayArgs = { message: 'Ingresando…' };
  protected readonly email = signal('');
  protected readonly password = signal('');
  protected readonly signingIn = signal(false);
  protected readonly errorMessage = signal<string | null>(null);

  private readonly emailValid = computed(() => EmailAddress.isValid(this.email()));

  protected readonly formArgs = computed<SignInFormArgs>(() => ({
    email: this.email(),
    password: this.password(),
    showInvalidEmail: this.email().trim() !== '' && !this.emailValid(),
    canSignIn: this.online() && this.emailValid() && this.password() !== '' && !this.signingIn(),
    signingIn: this.signingIn(),
    errorMessage: this.errorMessage(),
  }));

  protected changeEmail(text: string): void {
    this.email.set(text);
    this.errorMessage.set(null);
  }

  protected changePassword(text: string): void {
    this.password.set(text);
    this.errorMessage.set(null);
  }

  protected signIn(): void {
    if (this.formArgs().canSignIn) {
      this.errorMessage.set(null);
      this.presenter.signIn(this.email(), RawPassword.of(this.password()));
    }
  }

  showSigningIn(signingIn: boolean): void {
    this.signingIn.set(signingIn);
  }

  showSignedIn(): void {
    // The main screen first reads the new session; if it does not open, the user may try again.
    void this.router.navigateByUrl('/').then(() => this.signingIn.set(false));
  }

  showRejected(message: string): void {
    this.password.set('');
    this.errorMessage.set(message);
  }

  showError(message: string): void {
    this.errorMessage.set(message);
  }
}
