// FR-ACC-001: who signed in, with which roles and until when. It holds nothing of the token, which
// lives only in the HttpOnly cookie (ADR-009); the screen does not keep it yet: reading the
// session in force arrives with FR-ACC-003.

import { RoleAssignment } from './role-assignment.model';

export class SignedInSession {
  constructor(
    readonly userId: string,
    readonly userName: string,
    readonly userEmail: string,
    readonly roles: readonly RoleAssignment[],
    readonly expiresAt: Date,
  ) {}
}
