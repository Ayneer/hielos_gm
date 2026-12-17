// FR-ACC-001: the contract of the session. Use cases depend on it; only the configuration of the
// module knows its HTTP implementation (ADR-001, section 2).

import { Observable } from 'rxjs';
import { RawPassword } from '../../../shared/model/raw-password.model';
import { SignedInSession } from '../model/signed-in-session.model';

export abstract class SessionsService {
  /** Opens a session with the email and the typed password. The token stays in the cookie. */
  abstract signIn(email: string, password: RawPassword): Observable<SignedInSession>;
}
