/** Body of PUT /sites/{siteId}: the SiteUpdateRequest schema of OpenAPI (FR-ORG-003). */
export interface SiteUpdateRequestDto {
  name: string;
  /** The version of the site that was read (SiteResponse.version). */
  version: number;
}
