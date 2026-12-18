// FR-ACC-002 and FR-ACC-009: the screens of the password link, under /auth. The paths of the
// links in the emails are fixed by ADR-006: create-password for the initial administrator and
// reset-password for a recovery. FR-ACC-001: the sign-in page, login, like its API route.
// FR-ACC-003: with a session in force, noSessionGuard sends the sign-in and the request for a new
// link to the main screen; the links of the emails stay open.

import { Routes } from '@angular/router';
import { noSessionGuard } from '../../core/guards/no-session.guard';
import { provideAccessFeature } from './config/access.config';
import { ForgotPasswordPage } from './pages/forgot-password/forgot-password.page';
import { ResetPasswordPage } from './pages/reset-password/reset-password.page';
import { SignInPage } from './pages/sign-in/sign-in.page';

export const accessRoutes: Routes = [
  {
    path: '',
    providers: [provideAccessFeature()],
    children: [
      {
        path: 'login',
        component: SignInPage,
        canActivate: [noSessionGuard],
        title: 'Inicia sesión',
      },
      {
        path: 'create-password',
        component: ResetPasswordPage,
        data: { purpose: 'create' },
        title: 'Crea tu contraseña',
      },
      {
        path: 'reset-password',
        component: ResetPasswordPage,
        data: { purpose: 'reset' },
        title: 'Restablece tu contraseña',
      },
      {
        path: 'forgot-password',
        component: ForgotPasswordPage,
        canActivate: [noSessionGuard],
        title: 'Recupera tu contraseña',
      },
    ],
  },
];
