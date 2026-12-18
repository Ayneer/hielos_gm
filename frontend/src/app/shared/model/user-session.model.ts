// FR-ACC-001 and FR-ACC-003: who signed in, with which roles and until when. It holds nothing of
// the token, which lives only in the HttpOnly cookie (ADR-009). The sign-in answer and the session
// read on reload bring the same fields; CurrentSessionService keeps it in memory while it lasts.

import { RoleAssignment } from './role-assignment.model';

export class UserSession {
  constructor(
    readonly userId: string,
    readonly userName: string,
    readonly userEmail: string,
    readonly roles: readonly RoleAssignment[],
    readonly expiresAt: Date,
  ) {}

  /** True from the instant of expiresAt on: the backend no longer accepts the cookie. */
  isExpiredAt(now: Date): boolean {
    return now.getTime() >= this.expiresAt.getTime();
  }

  /** Milliseconds left until expiresAt from now; zero once it has expired. */
  millisecondsLeftAt(now: Date): number {
    return Math.max(this.expiresAt.getTime() - now.getTime(), 0);
  }
}
