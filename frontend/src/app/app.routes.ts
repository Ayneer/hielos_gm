import { Routes } from '@angular/router';
import { sessionRequiredGuard } from './core/guards/session-required.guard';
import { AuthLayout } from './layouts/auth/auth.layout';
import { MainLayout } from './layouts/main/main.layout';

// Screens without a session (create, reset or recover the password) open inside the auth layout
// (FR-ACC-002); every other screen opens inside the main layout (NFR-UX-003). Each module adds
// its lazy routes as children of its layout. FR-ACC-003: the main layout opens only with a session
// in force; without one, sessionRequiredGuard opens the sign-in. FR-ORG-003 and FR-ORG-002: the
// organization module declares its own paths, /sites and /storage-locations.
export const routes: Routes = [
  {
    path: 'auth',
    component: AuthLayout,
    loadChildren: () => import('./features/access/access.routes').then((m) => m.accessRoutes),
  },
  {
    path: '',
    component: MainLayout,
    canActivate: [sessionRequiredGuard],
    children: [
      // The main screen is the layout alone; this route keeps it from loading any module.
      { path: '', pathMatch: 'full', children: [] },
      {
        path: '',
        loadChildren: () =>
          import('./features/organization/organization.routes').then((m) => m.organizationRoutes),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
