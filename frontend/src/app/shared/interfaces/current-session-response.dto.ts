/**
 * Inside data of the 200 of GET /auth/session: the CurrentSessionResponse schema of OpenAPI
 * (FR-ACC-003, ADR-010), the same fields as the sign-in answer. It never carries the token, which
 * travels only in the HttpOnly cookie (ADR-009).
 */
export interface CurrentSessionResponseDto {
  user: { id: string; name: string; email: string };
  roles: { name: string; scope: 'ORGANIZATION' | 'SITE'; siteId: string | null }[];
  /** The sites that the user sees, ordered by name (VisibleSite of OpenAPI, FR-ORG-002). */
  sites: { id: string; name: string }[];
  /** Instant in ISO 8601 with offset (NFR-DATA-005). */
  expiresAt: string;
}
