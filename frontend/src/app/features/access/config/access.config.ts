// FR-ACC-002 and FR-ACC-001: the providers of the access module. This is the only place that
// knows the HTTP implementations of the passwords and sessions contracts (ADR-001, section 2).

import { EnvironmentProviders, makeEnvironmentProviders } from '@angular/core';
import { PasswordsService } from '../shared/interfaces/passwords.service.interface';
import { PasswordsHttpService } from '../shared/services/passwords-http.service';
import { SessionsService } from '../pages/sign-in/interfaces/sessions.service.interface';
import { SessionsHttpService } from '../pages/sign-in/services/sessions-http.service';
import { SignInUseCase } from '../pages/sign-in/use-cases/sign-in/sign-in.use-case';
import { RequestPasswordRecoveryUseCase } from '../pages/forgot-password/use-cases/request-password-recovery/request-password-recovery.use-case';
import { ResetPasswordUseCase } from '../pages/reset-password/use-cases/reset-password/reset-password.use-case';

export function provideAccessFeature(): EnvironmentProviders {
  return makeEnvironmentProviders([
    { provide: PasswordsService, useClass: PasswordsHttpService },
    ResetPasswordUseCase,
    RequestPasswordRecoveryUseCase,
    { provide: SessionsService, useClass: SessionsHttpService },
    SignInUseCase,
  ]);
}
