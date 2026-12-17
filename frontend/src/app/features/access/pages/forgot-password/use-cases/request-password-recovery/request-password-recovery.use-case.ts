// FR-ACC-002: asks for a new password link for an email. The backend answers the same whether the
// email has an account or not, so the screen never learns which emails exist.

import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { PasswordsService } from '../../../../shared/interfaces/passwords.service.interface';
import { EmailAddress } from '../../../../shared/model/email-address.model';

@Injectable()
export class RequestPasswordRecoveryUseCase {
  private readonly passwordsService = inject(PasswordsService);

  execute(email: string): Observable<void> {
    if (!EmailAddress.isValid(email)) {
      throw new Error('The email must have the form name@domain.tld.');
    }
    return this.passwordsService.requestRecoveryLink(EmailAddress.normalize(email));
  }
}
