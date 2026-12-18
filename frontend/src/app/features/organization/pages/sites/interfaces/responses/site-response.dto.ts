/** A site inside data of GET, POST /sites and PUT /sites/{siteId}: SiteResponse of OpenAPI (FR-ORG-003, ADR-010). */
export interface SiteResponseDto {
  id: string;
  name: string;
  status: 'ACTIVE';
  version: number;
}
