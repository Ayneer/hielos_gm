import { TestBed } from '@angular/core/testing';
import { Subject, throwError } from 'rxjs';
import { ApiError } from '../../../../../../shared/model/api-error.model';
import { ApiErrorCode } from '../../../../../../shared/model/api-error-code.model';
import { RawPassword } from '../../../../shared/model/raw-password.model';
import { UserSession } from '../../../../../../shared/model/user-session.model';
import { SignInUseCase } from '../../use-cases/sign-in/sign-in.use-case';
import { SignInPresenter } from './sign-in.presenter';
import { SignInView } from '../../interfaces/sign-in.view';

// FR-ACC-001: the presenter signs in with what the page already validated and tells the page what
// to show. A rejection is the same for any cause, so the page never learns which emails exist.

const rejection = 'El correo o la contraseña no son correctos.';

function viewDouble(): jest.Mocked<SignInView> {
  return {
    showSigningIn: jest.fn(),
    showSignedIn: jest.fn(),
    showRejected: jest.fn(),
    showError: jest.fn(),
  };
}

function presenterWith(execute: jest.Mock, view: SignInView): SignInPresenter {
  TestBed.configureTestingModule({
    providers: [{ provide: SignInUseCase, useValue: { execute } }],
  });
  return TestBed.runInInjectionContext(() => new SignInPresenter(view));
}

describe('FR-ACC-001 SignInPresenter', () => {
  const password = RawPassword.of('Hielo-2026 secreto');

  it('FR-ACC-001 signs in and tells the page that it is signing in and then signed in', () => {
    const answer = new Subject<UserSession>();
    const execute = jest.fn().mockReturnValue(answer);
    const view = viewDouble();

    presenterWith(execute, view).signIn('admin@hielosgm.co', password);

    expect(execute).toHaveBeenCalledWith('admin@hielosgm.co', password);
    expect(view.showSigningIn).toHaveBeenLastCalledWith(true);
    expect(view.showSignedIn).not.toHaveBeenCalled();

    answer.next(new UserSession('id', 'Ana Gómez', 'admin@hielosgm.co', [], new Date()));
    answer.complete();
    expect(view.showSignedIn).toHaveBeenCalledTimes(1);
    // FR-ACC-003: the page keeps signing in until the main screen opens.
    expect(view.showSigningIn).toHaveBeenCalledTimes(1);
  });

  it('FR-ACC-001 tells the page the message of the backend when it rejects the credentials', () => {
    const execute = jest
      .fn()
      .mockReturnValue(
        throwError(() => ApiError.fromProblem(ApiErrorCode.INVALID_CREDENTIALS, rejection)),
      );
    const view = viewDouble();

    presenterWith(execute, view).signIn('admin@hielosgm.co', password);

    expect(view.showRejected).toHaveBeenCalledWith(rejection);
    expect(view.showError).not.toHaveBeenCalled();
    expect(view.showSignedIn).not.toHaveBeenCalled();
    expect(view.showSigningIn).toHaveBeenLastCalledWith(false);
  });

  it.each([
    ['a network error', ApiError.network()],
    [
      'an invalid request',
      ApiError.fromProblem(ApiErrorCode.INVALID_REQUEST, 'Solicitud inválida'),
    ],
    ['an internal error', ApiError.fromProblem(ApiErrorCode.INTERNAL_ERROR)],
  ])('FR-ACC-001 tells the page the message of %s and keeps what was typed', (...[, error]) => {
    const execute = jest.fn().mockReturnValue(throwError(() => error));
    const view = viewDouble();

    presenterWith(execute, view).signIn('admin@hielosgm.co', password);

    expect(view.showError).toHaveBeenCalledWith(error.message);
    expect(view.showRejected).not.toHaveBeenCalled();
    expect(view.showSigningIn).toHaveBeenLastCalledWith(false);
  });

  it('FR-ACC-001 shows the generic message for an error that is not an ApiError', () => {
    const execute = jest.fn().mockReturnValue(throwError(() => new Error('boom')));
    const view = viewDouble();

    presenterWith(execute, view).signIn('admin@hielosgm.co', password);

    expect(view.showError).toHaveBeenCalledWith(ApiError.unknown().message);
  });
});
