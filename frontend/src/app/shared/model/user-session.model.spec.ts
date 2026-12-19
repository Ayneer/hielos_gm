import { RoleAssignment } from './role-assignment.model';
import { RoleName } from './role-name.model';
import { RoleScope } from './role-scope.model';
import { UserSession } from './user-session.model';
import { VisibleSite } from './visible-site.model';

// FR-ACC-003: the session lasts until its expiresAt, fixed at 24 hours by the backend (ADR-009).
describe('FR-ACC-003 UserSession knows until when it lasts', () => {
  const expiresAt = new Date('2026-12-18T13:41:00-05:00');
  const session = new UserSession(
    'id',
    'Ana Gómez',
    'admin@hielosgm.co',
    [new RoleAssignment('ADMINISTRATOR', RoleScope.ORGANIZATION, null)],
    expiresAt,
  );

  it('FR-ACC-003 is in force one millisecond before expiresAt', () => {
    const before = new Date(expiresAt.getTime() - 1);

    expect(session.isExpiredAt(before)).toBe(false);
    expect(session.millisecondsLeftAt(before)).toBe(1);
  });

  it('FR-ACC-003 has expired at the very instant of expiresAt', () => {
    expect(session.isExpiredAt(expiresAt)).toBe(true);
    expect(session.millisecondsLeftAt(expiresAt)).toBe(0);
  });

  it('FR-ACC-003 never has negative time left after expiresAt', () => {
    const after = new Date(expiresAt.getTime() + 60_000);

    expect(session.isExpiredAt(after)).toBe(true);
    expect(session.millisecondsLeftAt(after)).toBe(0);
  });

  it('FR-ACC-003 lasts 24 hours from the sign-in', () => {
    const signedInAt = new Date('2026-12-17T13:41:00-05:00');

    expect(session.millisecondsLeftAt(signedInAt)).toBe(24 * 60 * 60 * 1000);
  });
});

// FR-ORG-003: only the Administrator of the organization manages sites, so the menu hides the
// option and the route does not open for anyone else. A role of one site does not count.
describe('FR-ORG-003 UserSession knows the roles of the organization', () => {
  const expiresAt = new Date('2026-12-18T13:41:00-05:00');
  const siteId = '3c1d5e7f-9a2b-4c6d-8e0f-1a2b3c4d5e6f';

  function sessionWith(...roles: RoleAssignment[]): UserSession {
    return new UserSession('id', 'Ana Gómez', 'admin@hielosgm.co', roles, expiresAt);
  }

  it('FR-ORG-003 has the role of the organization when it has it with that scope', () => {
    const session = sessionWith(
      new RoleAssignment('SELLER', RoleScope.SITE, siteId),
      new RoleAssignment('ADMINISTRATOR', RoleScope.ORGANIZATION, null),
    );

    expect(session.hasOrganizationRole(RoleName.ADMINISTRATOR)).toBe(true);
  });

  it('FR-ORG-003 does not have it with that name only for one site', () => {
    const session = sessionWith(new RoleAssignment('ADMINISTRATOR', RoleScope.SITE, siteId));

    expect(session.hasOrganizationRole(RoleName.ADMINISTRATOR)).toBe(false);
  });

  it('FR-ORG-003 does not have it with another role of the organization or with no roles', () => {
    expect(
      sessionWith(new RoleAssignment('AUDITOR', RoleScope.ORGANIZATION, null)).hasOrganizationRole(
        RoleName.ADMINISTRATOR,
      ),
    ).toBe(false);
    expect(sessionWith().hasOrganizationRole(RoleName.ADMINISTRATOR)).toBe(false);
  });
});

// FR-ORG-002: the session brings the sites that the user sees, ordered by name by the backend
// (ADR-011, section 3); the selector of the active site chooses among them.
describe('FR-ORG-002 UserSession knows the sites that the user sees', () => {
  const expiresAt = new Date('2026-12-18T13:41:00-05:00');

  it('FR-ORG-002 keeps the sites in the order of the backend', () => {
    const sites = [new VisibleSite('s-2', 'Sede norte'), new VisibleSite('s-1', 'Sede sur')];

    const session = new UserSession('id', 'Ana Gómez', 'admin@hielosgm.co', [], expiresAt, sites);

    expect(session.sites).toEqual(sites);
  });

  it('FR-ORG-002 sees no site when none is given', () => {
    const session = new UserSession('id', 'Ana Gómez', 'admin@hielosgm.co', [], expiresAt);

    expect(session.sites).toEqual([]);
  });
});
