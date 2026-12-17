// FR-ACC-002 and FR-ACC-009: sends the new password with the token of the link and tells its page
// what to show. The page validates what the user types and calls save() only with a password
// that follows the rules; the presenter decides by the code of the error (ADR-005) and never
// touches the template. Nothing is shown as saved until the backend confirms it (NFR-UX-003).

import { inject } from '@angular/core';
import { ApiError } from '../../../../../../shared/model/api-error.model';
import { ApiErrorCode } from '../../../../../../shared/model/api-error-code.model';
import { NewPassword } from '../../../../shared/model/new-password.model';
import { ResetPasswordUseCase } from '../../use-cases/reset-password/reset-password.use-case';
import { ResetPasswordView } from '../../interfaces/reset-password.view';

export class ResetPasswordPresenter {
  private static readonly LINK_CODES: readonly ApiErrorCode[] = [
    ApiErrorCode.PASSWORD_LINK_INVALID,
    ApiErrorCode.PASSWORD_LINK_EXPIRED,
  ];

  private readonly resetPasswordUseCase = inject(ResetPasswordUseCase);

  /** Created by its page, which passes itself as the view: `new Presenter(this)`. */
  constructor(private readonly view: ResetPasswordView) {}

  save(token: string, password: NewPassword): void {
    this.view.showSaving(true);
    this.resetPasswordUseCase.execute(token, password).subscribe({
      next: () => this.view.showSaved(),
      error: (error: unknown) => this.showFailure(error),
      complete: () => this.view.showSaving(false),
    });
  }

  private showFailure(error: unknown): void {
    this.view.showSaving(false);
    const apiError = error instanceof ApiError ? error : ApiError.unknown();
    if (ResetPasswordPresenter.LINK_CODES.includes(apiError.code)) {
      this.view.showLinkRejected(apiError.message);
      return;
    }
    this.view.showError(apiError.message);
  }
}
