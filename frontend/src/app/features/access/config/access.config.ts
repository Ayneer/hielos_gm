// FR-ACC-002: the providers of the access module. This is the only place that knows the HTTP
// implementation of the passwords contract (ADR-001, section 2).

import { EnvironmentProviders, makeEnvironmentProviders } from '@angular/core';
import { PasswordsService } from '../interfaces/passwords.service.interface';
import { PasswordsHttpService } from '../services/passwords-http.service';
import { RequestPasswordRecoveryUseCase } from '../use-cases/request-password-recovery.use-case';
import { ResetPasswordUseCase } from '../use-cases/reset-password.use-case';

export function provideAccessFeature(): EnvironmentProviders {
  return makeEnvironmentProviders([
    { provide: PasswordsService, useClass: PasswordsHttpService },
    ResetPasswordUseCase,
    RequestPasswordRecoveryUseCase,
  ]);
}
