import { Routes } from '@angular/router';
import { AuthLayout } from './layouts/auth/auth.layout';
import { MainLayout } from './layouts/main/main.layout';

// Screens without a session (create, reset or recover the password) open inside the auth layout
// (FR-ACC-002); every other screen opens inside the main layout (NFR-UX-003). Each module adds
// its lazy routes as children of its layout.
export const routes: Routes = [
  {
    path: 'auth',
    component: AuthLayout,
    loadChildren: () => import('./features/access/access.routes').then((m) => m.accessRoutes),
  },
  { path: '', component: MainLayout, children: [] },
  { path: '**', redirectTo: '' },
];
