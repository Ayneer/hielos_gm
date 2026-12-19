// FR-ORG-002: a site that the user sees, as the sign-in and GET /auth/session bring it in sites
// (VisibleSite of OpenAPI, ADR-011). The Administrator sees every site of the organization; a role
// of one site, only that site. The selector of the active site lists them.

export class VisibleSite {
  constructor(
    readonly id: string,
    readonly name: string,
  ) {}
}
