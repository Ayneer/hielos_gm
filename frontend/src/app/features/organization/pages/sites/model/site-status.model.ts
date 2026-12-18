// FR-ORG-003: the state of a site, as the API sends it (SiteResponse.status). A site is born
// ACTIVE; disabling a site arrives later.

export enum SiteStatus {
  ACTIVE = 'ACTIVE',
}
