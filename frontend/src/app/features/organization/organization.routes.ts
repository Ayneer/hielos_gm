// FR-ORG-003: the screens of the organization module, inside the main layout. The page of the
// sites opens under /sites only for the Administrator of the organization; anyone else goes back
// to the main screen (administratorRequiredGuard), and the menu hides the option.

import { Routes } from '@angular/router';
import { administratorRequiredGuard } from '../../core/guards/administrator-required.guard';
import { provideOrganizationFeature } from './config/organization.config';
import { SitesPage } from './pages/sites/sites.page';

export const organizationRoutes: Routes = [
  {
    path: '',
    providers: [provideOrganizationFeature()],
    children: [
      {
        path: '',
        component: SitesPage,
        canActivate: [administratorRequiredGuard],
        title: 'Sedes',
      },
    ],
  },
];
