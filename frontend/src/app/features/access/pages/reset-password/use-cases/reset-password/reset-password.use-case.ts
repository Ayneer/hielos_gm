// FR-ACC-002 and FR-ACC-009: saves the password that the user creates or resets with the link of
// the email. The link works once and for 30 minutes; the backend answers PASSWORD_LINK_INVALID,
// PASSWORD_LINK_EXPIRED or PASSWORD_TOO_WEAK, which reach the presenter as ApiError.

import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { PasswordsService } from '../../../../shared/interfaces/passwords.service.interface';
import { NewPassword } from '../../../../shared/model/new-password.model';

@Injectable()
export class ResetPasswordUseCase {
  private readonly passwordsService = inject(PasswordsService);

  execute(token: string, password: NewPassword): Observable<void> {
    return this.passwordsService.saveNewPassword(token, password);
  }
}
