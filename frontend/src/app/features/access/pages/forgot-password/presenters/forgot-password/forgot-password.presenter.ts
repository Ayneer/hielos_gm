// FR-ACC-002: asks for a new password link with the email that the page already validated, and
// tells the page what to show. The backend answers the same whether the email has an account or
// not, so the page shows one message after any accepted request.

import { inject } from '@angular/core';
import { ApiError } from '../../../../../../shared/model/api-error.model';
import { RequestPasswordRecoveryUseCase } from '../../use-cases/request-password-recovery/request-password-recovery.use-case';
import { ForgotPasswordView } from '../../interfaces/forgot-password.view';

export class ForgotPasswordPresenter {
  private readonly requestPasswordRecoveryUseCase = inject(RequestPasswordRecoveryUseCase);

  /** Created by its page, which passes itself as the view: `new Presenter(this)`. */
  constructor(private readonly view: ForgotPasswordView) {}

  send(email: string): void {
    this.view.showSending(true);
    this.requestPasswordRecoveryUseCase.execute(email).subscribe({
      next: () => this.view.showSent(),
      error: (error: unknown) => {
        this.view.showSending(false);
        this.view.showError((error instanceof ApiError ? error : ApiError.unknown()).message);
      },
      complete: () => this.view.showSending(false),
    });
  }
}
