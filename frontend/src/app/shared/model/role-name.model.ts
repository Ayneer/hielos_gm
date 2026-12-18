// FR-ORG-003: the names of the roles that the frontend checks, as the API sends them in
// RoleAssignment.name. Today only ADMINISTRATOR exists (FR-ACC-001); the roles of the catalog
// arrive with FR-ACC-005.

export enum RoleName {
  /** The Administrator, with the scope of the organization, including future sites. */
  ADMINISTRATOR = 'ADMINISTRATOR',
}
