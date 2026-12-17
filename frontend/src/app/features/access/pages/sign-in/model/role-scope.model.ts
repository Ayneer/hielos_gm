// FR-ACC-001: what a role of the user covers, as the API sends it (RoleAssignment of OpenAPI).

export enum RoleScope {
  /** The whole organization; the role has no site. */
  ORGANIZATION = 'ORGANIZATION',
  /** One site only. */
  SITE = 'SITE',
}
