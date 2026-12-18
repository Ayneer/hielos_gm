import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of } from 'rxjs';
import { SessionsService } from '../../interfaces/sessions.service.interface';
import { RawPassword } from '../../../../shared/model/raw-password.model';
import { UserSession } from '../../../../../../shared/model/user-session.model';
import { SignInUseCase } from './sign-in.use-case';

// FR-ACC-001: signs in with the email and the typed password. The password rules of FR-ACC-002
// do not apply here (ADR-009, section 4).

describe('FR-ACC-001 SignInUseCase', () => {
  const session = new UserSession('id', 'Ana Gómez', 'ana@hielosgm.co', [], new Date());
  let signIn: jest.Mock;
  let useCase: SignInUseCase;

  beforeEach(() => {
    signIn = jest.fn().mockReturnValue(of(session));
    TestBed.configureTestingModule({
      providers: [{ provide: SessionsService, useValue: { signIn } }, SignInUseCase],
    });
    useCase = TestBed.inject(SignInUseCase);
  });

  it('FR-ACC-001 sends the email without spaces around and the password as typed', async () => {
    const password = RawPassword.of(' corta ');

    await expect(firstValueFrom(useCase.execute('  ana@hielosgm.co ', password))).resolves.toBe(
      session,
    );

    expect(signIn).toHaveBeenCalledWith('ana@hielosgm.co', password);
  });

  it('FR-ACC-001 rejects an email without the form name@domain.tld before calling the backend', () => {
    expect(() => useCase.execute('ana@hielosgm', RawPassword.of('Hielo-2026'))).toThrow(
      'The email must have the form name@domain.tld.',
    );
    expect(signIn).not.toHaveBeenCalled();
  });
});
