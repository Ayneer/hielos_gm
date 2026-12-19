import type { Page } from '@playwright/test';

// FR-ACC-003: the session of the browser tests, simulated with page.route and the answers of the
// OpenAPI contract. GET /auth/session answers the session in force or 401 SESSION_INVALID; the
// token itself would travel only in the HttpOnly cookie (ADR-009). FR-ORG-002: the session also
// brings the sites that the user sees.

export const sessionUrl = '**/api/v1/auth/session';
export const sessionEnded = 'Tu sesión terminó. Inicia sesión de nuevo.';
export const userName = 'Ana Gómez';

/** A role of the session, as RoleAssignment of OpenAPI. */
export interface SessionRole {
  name: string;
  scope: 'ORGANIZATION' | 'SITE';
  siteId: string | null;
}

/** The Administrator of the organization, the only role that exists today (FR-ACC-001). */
export const administrator: SessionRole = {
  name: 'ADMINISTRATOR',
  scope: 'ORGANIZATION',
  siteId: null,
};

/** A site that the user sees, as VisibleSite of OpenAPI (FR-ORG-002). */
export interface SessionSite {
  id: string;
  name: string;
}

/** The body of a session in force, inside data (ADR-010). */
export function activeSession(
  expiresAt = new Date(Date.now() + 24 * 60 * 60 * 1000),
  roles: SessionRole[] = [administrator],
  sites: SessionSite[] = [],
) {
  return {
    data: {
      user: {
        id: '0b6f2d1e-4a3c-4f5e-9d8b-7c6a5b4e3d2f',
        name: userName,
        email: 'admin@hielosgm.co',
      },
      roles,
      sites,
      expiresAt: expiresAt.toISOString(),
    },
  };
}

/** The 401 SESSION_INVALID of any route of the API without a session in force. */
export const sessionInvalid = {
  status: 401,
  contentType: 'application/problem+json',
  body: JSON.stringify({
    type: 'about:blank',
    title: 'Sesión no válida',
    status: 401,
    detail: sessionEnded,
    instance: '/api/v1/auth/session',
    code: 'SESSION_INVALID',
  }),
};

/**
 * The browser has a session in force, of the Administrator unless other roles are given, who sees
 * the sites given (none unless told, FR-ORG-002).
 */
export async function simulateSession(
  page: Page,
  expiresAt?: Date,
  roles?: SessionRole[],
  sites?: SessionSite[],
): Promise<void> {
  await page.route(sessionUrl, (route) =>
    route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify(activeSession(expiresAt, roles, sites)),
    }),
  );
}

/** The browser has no session: it never signed in, it signed out or the session expired. */
export async function simulateNoSession(page: Page): Promise<void> {
  await page.route(sessionUrl, (route) => route.fulfill(sessionInvalid));
}
