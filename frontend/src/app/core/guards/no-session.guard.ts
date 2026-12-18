// FR-ACC-003: with a session in force the sign-in and the request for a new password link make no
// sense, so they send the user to the main screen. The links of the emails (create-password and
// reset-password) stay open: their token is used once, and resetting the password closes every
// session of the user (FR-ACC-002). Without a session, or when it cannot be read, the screen opens.
// When the application already knows there is no session (it was just closed or ended), the screen
// opens without asking the backend.

import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { CurrentSessionService } from '../session/current-session.service';

export const noSessionGuard: CanActivateFn = () => {
  const currentSession = inject(CurrentSessionService);
  const home = inject(Router).parseUrl('/');
  if (currentSession.hasActiveSession()) {
    return home;
  }
  if (currentSession.knowsThereIsNoSession()) {
    return true;
  }
  return currentSession.restore().pipe(
    map(() => home),
    catchError(() => of(true)),
  );
};
