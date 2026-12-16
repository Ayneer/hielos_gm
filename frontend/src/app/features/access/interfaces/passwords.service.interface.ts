// FR-ACC-002: the contract of the password link. Use cases depend on it; only the configuration of
// the module knows its HTTP implementation (ADR-001, section 2).

import { Observable } from 'rxjs';
import { NewPassword } from '../model/new-password.model';

export abstract class PasswordsService {
  /** Asks for a new link for the email. Completes whether the email has an account or not. */
  abstract requestRecoveryLink(email: string): Observable<void>;

  /** Saves the new password with the token of the link, which then stops working. */
  abstract saveNewPassword(token: string, password: NewPassword): Observable<void>;
}
