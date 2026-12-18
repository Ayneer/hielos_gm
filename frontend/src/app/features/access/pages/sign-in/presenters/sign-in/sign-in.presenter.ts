// FR-ACC-001: signs in with what the page already validated and tells the page what to show. The
// presenter decides by the code of the error (ADR-005): INVALID_CREDENTIALS is the same answer for
// an email without account, a wrong password or a user who cannot sign in (ADR-009).

import { inject } from '@angular/core';
import { ApiError } from '../../../../../../shared/model/api-error.model';
import { ApiErrorCode } from '../../../../../../shared/model/api-error-code.model';
import { RawPassword } from '../../../../shared/model/raw-password.model';
import { SignInUseCase } from '../../use-cases/sign-in/sign-in.use-case';
import { SignInView } from '../../interfaces/sign-in.view';

export class SignInPresenter {
  private readonly signInUseCase = inject(SignInUseCase);

  /** Created by its page, which passes itself as the view: `new Presenter(this)`. */
  constructor(private readonly view: SignInView) {}

  signIn(email: string, password: RawPassword): void {
    this.view.showSigningIn(true);
    // FR-ACC-003: after signing in the page keeps signing in while the main screen reads the new
    // session, so a slow network does not allow a second attempt.
    this.signInUseCase.execute(email, password).subscribe({
      next: () => this.view.showSignedIn(),
      error: (error: unknown) => this.showFailure(error),
    });
  }

  private showFailure(error: unknown): void {
    this.view.showSigningIn(false);
    const apiError = error instanceof ApiError ? error : ApiError.unknown();
    if (apiError.code === ApiErrorCode.INVALID_CREDENTIALS) {
      this.view.showRejected(apiError.message);
      return;
    }
    this.view.showError(apiError.message);
  }
}
