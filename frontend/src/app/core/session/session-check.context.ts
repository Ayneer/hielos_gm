// FR-ACC-003: marks the requests that check the session itself (GET /auth/session). Their
// SESSION_INVALID is an answer for whoever asked (a guard or the check at expiresAt), so
// sessionExpiredInterceptor leaves them alone.

import { HttpContext, HttpContextToken } from '@angular/common/http';

export const SESSION_CHECK = new HttpContextToken<boolean>(() => false);

/** The request context of a check of the session. */
export function sessionCheck(): HttpContext {
  return new HttpContext().set(SESSION_CHECK, true);
}
