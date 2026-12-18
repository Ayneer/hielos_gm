// FR-ACC-001: signs in with the email and the typed password. The password rules of FR-ACC-002
// do not apply here (ADR-009, section 4): any non-empty password goes to the backend, which
// answers the same INVALID_CREDENTIALS for any cause.

import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { SessionsService } from '../../interfaces/sessions.service.interface';
import { EmailAddress } from '../../../../shared/model/email-address.model';
import { RawPassword } from '../../../../shared/model/raw-password.model';
import { UserSession } from '../../../../../../shared/model/user-session.model';

@Injectable()
export class SignInUseCase {
  private readonly sessionsService = inject(SessionsService);

  execute(email: string, password: RawPassword): Observable<UserSession> {
    if (!EmailAddress.isValid(email)) {
      throw new Error('The email must have the form name@domain.tld.');
    }
    return this.sessionsService.signIn(EmailAddress.normalize(email), password);
  }
}
