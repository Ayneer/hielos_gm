// FR-ORG-003: the screens of the organization module, inside the main layout. The page of the
// sites opens under /sites only for the Administrator of the organization; anyone else goes back
// to the main screen (administratorRequiredGuard), and the menu hides the option.
// FR-ORG-002: the page of the storage locations of the active site opens under /storage-locations,
// today also only for the Administrator; FR-ACC-007 opens it to the permissions of each site.

import { Routes } from '@angular/router';
import { administratorRequiredGuard } from '../../core/guards/administrator-required.guard';
import { provideOrganizationFeature } from './config/organization.config';
import { SitesPage } from './pages/sites/sites.page';
import { StorageLocationsPage } from './pages/storage-locations/storage-locations.page';

export const organizationRoutes: Routes = [
  {
    path: '',
    providers: [provideOrganizationFeature()],
    children: [
      {
        path: 'sites',
        component: SitesPage,
        canActivate: [administratorRequiredGuard],
        title: 'Sedes',
      },
      {
        path: 'storage-locations',
        component: StorageLocationsPage,
        canActivate: [administratorRequiredGuard],
        title: 'Almacenamientos',
      },
    ],
  },
];
