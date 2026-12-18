// FR-ACC-001: an active role of the user who signed in, shared by the sign-in and the session in
// force (FR-ACC-003). Today only ADMINISTRATOR exists, with the scope of the organization; roles
// by site arrive with FR-ACC-006.

import { RoleScope } from './role-scope.model';

export class RoleAssignment {
  constructor(
    readonly name: string,
    readonly scope: RoleScope,
    /** The site of the role; null when its scope is the organization. */
    readonly siteId: string | null,
  ) {}
}
