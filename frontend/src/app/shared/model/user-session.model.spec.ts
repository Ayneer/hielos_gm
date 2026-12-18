import { RoleAssignment } from './role-assignment.model';
import { RoleScope } from './role-scope.model';
import { UserSession } from './user-session.model';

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
