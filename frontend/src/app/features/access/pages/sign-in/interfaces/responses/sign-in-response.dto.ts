/**
 * Inside data of the 200 of POST /auth/login: the SignInResponse schema of OpenAPI (FR-ACC-001,
 * ADR-010). It never carries the token, which travels only in the HttpOnly cookie (ADR-009).
 */
export interface SignInResponseDto {
  user: { id: string; name: string; email: string };
  roles: { name: string; scope: 'ORGANIZATION' | 'SITE'; siteId: string | null }[];
  /** The sites that the user sees, ordered by name (VisibleSite of OpenAPI, FR-ORG-002). */
  sites: { id: string; name: string }[];
  /** Instant in ISO 8601 with offset (NFR-DATA-005). */
  expiresAt: string;
}
