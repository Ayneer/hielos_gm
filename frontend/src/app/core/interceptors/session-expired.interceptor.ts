// FR-ACC-003: any route of the API answers 401 SESSION_INVALID when the session expired or was
// closed (ADR-009). This interceptor ends the session in memory, which opens the sign-in with the
// detail of the backend, and still passes the error to the caller. It goes before
// apiErrorInterceptor in the list, so it sees the error already turned into ApiError. The checks
// of the session itself (SESSION_CHECK) are answered by whoever asked.

import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { ApiErrorCode } from '../../shared/model/api-error-code.model';
import { ApiError } from '../../shared/model/api-error.model';
import { CurrentSessionService } from '../session/current-session.service';
import { SESSION_CHECK } from '../session/session-check.context';

export const sessionExpiredInterceptor: HttpInterceptorFn = (request, next) => {
  const currentSession = inject(CurrentSessionService);
  return next(request).pipe(
    catchError((error: unknown) => {
      if (
        !request.context.get(SESSION_CHECK) &&
        error instanceof ApiError &&
        error.code === ApiErrorCode.SESSION_INVALID
      ) {
        currentSession.end(error.message);
      }
      return throwError(() => error);
    }),
  );
};
