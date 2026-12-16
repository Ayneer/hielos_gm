import { provideHttpClient } from '@angular/common/http';
import { EnvironmentInjector, createEnvironmentInjector } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { PasswordsService } from '../interfaces/passwords.service.interface';
import { PasswordsHttpService } from '../services/passwords-http.service';
import { RequestPasswordRecoveryUseCase } from '../use-cases/request-password-recovery.use-case';
import { ResetPasswordUseCase } from '../use-cases/reset-password.use-case';
import { provideAccessFeature } from './access.config';

describe('FR-ACC-002 provideAccessFeature', () => {
  it('FR-ACC-002 binds the passwords contract to its HTTP service and provides the use cases', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient()] });
    const injector = createEnvironmentInjector(
      [provideAccessFeature()],
      TestBed.inject(EnvironmentInjector),
    );

    expect(injector.get(PasswordsService)).toBeInstanceOf(PasswordsHttpService);
    expect(injector.get(ResetPasswordUseCase)).toBeInstanceOf(ResetPasswordUseCase);
    expect(injector.get(RequestPasswordRecoveryUseCase)).toBeInstanceOf(
      RequestPasswordRecoveryUseCase,
    );
  });
});
