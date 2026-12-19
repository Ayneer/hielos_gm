import { Component, signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { RoleAssignment } from '../../shared/model/role-assignment.model';
import { RoleScope } from '../../shared/model/role-scope.model';
import { UserSession } from '../../shared/model/user-session.model';
import { CurrentSessionService } from '../session/current-session.service';
import { administratorRequiredGuard } from './administrator-required.guard';

// FR-ORG-003: the screens that only the Administrator of the organization uses open only for
// that role; anyone else goes back to the main screen without calling the API. The session was
// already read by sessionRequiredGuard, on the route of the main layout.

@Component({ template: 'Inicio' })
class HomeScreen {}

@Component({ template: 'Sedes' })
class SitesScreen {}

const expiresAt = new Date(Date.now() + 60 * 60 * 1000);

function sessionWith(...roles: RoleAssignment[]): UserSession {
  return new UserSession('u-1', 'Ana Gómez', 'admin@hielosgm.co', roles, expiresAt);
}

describe('FR-ORG-003 administrator required guard', () => {
  const session = signal<UserSession | null>(null);

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        { provide: CurrentSessionService, useValue: { session } },
        provideRouter([
          { path: '', component: HomeScreen },
          { path: 'sites', component: SitesScreen, canActivate: [administratorRequiredGuard] },
        ]),
      ],
    });
  });

  it('FR-ORG-003 opens the screen for the Administrator of the organization', async () => {
    session.set(sessionWith(new RoleAssignment('ADMINISTRATOR', RoleScope.ORGANIZATION, null)));

    const harness = await RouterTestingHarness.create('/sites');

    expect(harness.routeNativeElement?.textContent).toBe('Sedes');
  });

  it.each([
    ['a role of one site', [new RoleAssignment('SELLER', RoleScope.SITE, 's-1')]],
    ['no roles', []],
  ])('FR-ORG-003 sends a user with %s back to the main screen', async (...[, roles]) => {
    session.set(sessionWith(...roles));

    const harness = await RouterTestingHarness.create('/sites');

    expect(harness.routeNativeElement?.textContent).toBe('Inicio');
  });

  it('FR-ORG-003 sends the user back to the main screen without a session in memory', async () => {
    session.set(null);

    const harness = await RouterTestingHarness.create('/sites');

    expect(harness.routeNativeElement?.textContent).toBe('Inicio');
  });
});
