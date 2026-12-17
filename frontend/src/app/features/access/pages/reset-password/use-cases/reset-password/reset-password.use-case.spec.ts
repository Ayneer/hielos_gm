import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of, throwError } from 'rxjs';
import { ApiError } from '../../../../../../shared/model/api-error.model';
import { PasswordsService } from '../../../../shared/interfaces/passwords.service.interface';
import { NewPassword } from '../../../../shared/model/new-password.model';
import { ResetPasswordUseCase } from './reset-password.use-case';

function passwordsServiceDouble(): jest.Mocked<PasswordsService> {
  return { requestRecoveryLink: jest.fn(), saveNewPassword: jest.fn() };
}

function useCase(passwordsService: PasswordsService): ResetPasswordUseCase {
  TestBed.configureTestingModule({
    providers: [{ provide: PasswordsService, useValue: passwordsService }, ResetPasswordUseCase],
  });
  return TestBed.inject(ResetPasswordUseCase);
}

describe('FR-ACC-002 ResetPasswordUseCase', () => {
  it('FR-ACC-002 saves the new password with the token of the link', async () => {
    const passwordsService = passwordsServiceDouble();
    passwordsService.saveNewPassword.mockReturnValue(of(undefined));
    const password = NewPassword.of('Hielo-2026');

    await firstValueFrom(useCase(passwordsService).execute('token', password));

    expect(passwordsService.saveNewPassword).toHaveBeenCalledWith('token', password);
  });

  it('FR-ACC-002 passes on the error of the link', async () => {
    const passwordsService = passwordsServiceDouble();
    const error = ApiError.fromProblem('PASSWORD_LINK_EXPIRED', 'Este enlace ya venció.');
    passwordsService.saveNewPassword.mockReturnValue(throwError(() => error));

    await expect(
      firstValueFrom(useCase(passwordsService).execute('token', NewPassword.of('Hielo-2026'))),
    ).rejects.toBe(error);
  });
});
