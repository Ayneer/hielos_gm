import { provideHttpClient } from '@angular/common/http';
import { EnvironmentInjector, createEnvironmentInjector } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { PasswordsService } from '../shared/interfaces/passwords.service.interface';
import { PasswordsHttpService } from '../shared/services/passwords-http.service';
import { SessionsService } from '../pages/sign-in/interfaces/sessions.service.interface';
import { SessionsHttpService } from '../pages/sign-in/services/sessions-http.service';
import { SignInUseCase } from '../pages/sign-in/use-cases/sign-in/sign-in.use-case';
import { RequestPasswordRecoveryUseCase } from '../pages/forgot-password/use-cases/request-password-recovery/request-password-recovery.use-case';
import { ResetPasswordUseCase } from '../pages/reset-password/use-cases/reset-password/reset-password.use-case';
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

  it('FR-ACC-001 binds the sessions contract to its HTTP service and provides sign-in', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient()] });
    const injector = createEnvironmentInjector(
      [provideAccessFeature()],
      TestBed.inject(EnvironmentInjector),
    );

    expect(injector.get(SessionsService)).toBeInstanceOf(SessionsHttpService);
    expect(injector.get(SignInUseCase)).toBeInstanceOf(SignInUseCase);
  });
});
