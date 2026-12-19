// FR-ORG-003: the screens that only the Administrator of the organization uses, such as the sites,
// open only for that role. Anyone else goes back to the main screen without calling the API, the
// same way the menu hides the option. It runs after sessionRequiredGuard, on the route of the main
// layout, so the session is already in memory. The backend still checks the role on each request
// and answers 403 ACCESS_DENIED (ADR-009, section 7).

import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { RoleName } from '../../shared/model/role-name.model';
import { CurrentSessionService } from '../session/current-session.service';

export const administratorRequiredGuard: CanActivateFn = () => {
  const session = inject(CurrentSessionService).session();
  return session?.hasOrganizationRole(RoleName.ADMINISTRATOR) === true
    ? true
    : inject(Router).parseUrl('/');
};
