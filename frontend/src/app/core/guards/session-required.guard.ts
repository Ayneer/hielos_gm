// FR-ACC-003: the screens after signing in open only with a session in force (ADR-009). With one
// in memory the screen opens at once; otherwise, as after a reload, the guard reads it from
// GET /auth/session, and without one it opens the sign-in.

import { inject } from '@angular/core';
import { CanActivateFn } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { CurrentSessionService } from '../session/current-session.service';

export const sessionRequiredGuard: CanActivateFn = () => {
  const currentSession = inject(CurrentSessionService);
  if (currentSession.hasActiveSession()) {
    return true;
  }
  return currentSession.restore().pipe(
    map(() => true),
    catchError((error: unknown) => of(currentSession.signInRedirect(error))),
  );
};
