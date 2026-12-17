import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of } from 'rxjs';
import { PasswordsService } from '../../../../shared/interfaces/passwords.service.interface';
import { RequestPasswordRecoveryUseCase } from './request-password-recovery.use-case';

function passwordsServiceDouble(): jest.Mocked<PasswordsService> {
  return { requestRecoveryLink: jest.fn(), saveNewPassword: jest.fn() };
}

function useCase(passwordsService: PasswordsService): RequestPasswordRecoveryUseCase {
  TestBed.configureTestingModule({
    providers: [
      { provide: PasswordsService, useValue: passwordsService },
      RequestPasswordRecoveryUseCase,
    ],
  });
  return TestBed.inject(RequestPasswordRecoveryUseCase);
}

describe('FR-ACC-002 RequestPasswordRecoveryUseCase', () => {
  it('FR-ACC-002 asks for the link with the email without spaces around', async () => {
    const passwordsService = passwordsServiceDouble();
    passwordsService.requestRecoveryLink.mockReturnValue(of(undefined));

    await firstValueFrom(useCase(passwordsService).execute('  ana@hielosgm.co '));

    expect(passwordsService.requestRecoveryLink).toHaveBeenCalledWith('ana@hielosgm.co');
  });

  it('FR-ACC-002 refuses an email that the backend would reject, without calling it', () => {
    const passwordsService = passwordsServiceDouble();

    expect(() => useCase(passwordsService).execute('ana@')).toThrow(
      new Error('The email must have the form name@domain.tld.'),
    );
    expect(passwordsService.requestRecoveryLink).not.toHaveBeenCalled();
  });
});
