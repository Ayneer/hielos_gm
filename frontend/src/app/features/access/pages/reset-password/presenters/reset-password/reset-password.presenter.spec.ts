import { TestBed } from '@angular/core/testing';
import { Subject, throwError } from 'rxjs';
import { ApiError } from '../../../../../../shared/model/api-error.model';
import { NewPassword } from '../../../../shared/model/new-password.model';
import { ResetPasswordUseCase } from '../../use-cases/reset-password/reset-password.use-case';
import { ResetPasswordPresenter } from './reset-password.presenter';
import { ResetPasswordView } from '../../interfaces/reset-password.view';

// FR-ACC-002 and FR-ACC-009: the presenter sends the password with the token of the link and
// tells the page what to show; the page validates what the user types.

const password = NewPassword.of('Hielo-2026 secreto');

function viewDouble(): jest.Mocked<ResetPasswordView> {
  return {
    showSaving: jest.fn(),
    showSaved: jest.fn(),
    showLinkRejected: jest.fn(),
    showError: jest.fn(),
  };
}

function presenterWith(execute: jest.Mock, view: ResetPasswordView): ResetPasswordPresenter {
  TestBed.configureTestingModule({
    providers: [{ provide: ResetPasswordUseCase, useValue: { execute } }],
  });
  return TestBed.runInInjectionContext(() => new ResetPasswordPresenter(view));
}

describe('FR-ACC-002 ResetPasswordPresenter', () => {
  it('FR-ACC-002 saves with the token and tells the page that it is saving and then saved', () => {
    const answer = new Subject<void>();
    const execute = jest.fn().mockReturnValue(answer);
    const view = viewDouble();

    presenterWith(execute, view).save('link-token', password);

    expect(execute).toHaveBeenCalledWith('link-token', password);
    expect(view.showSaving).toHaveBeenLastCalledWith(true);
    expect(view.showSaved).not.toHaveBeenCalled();

    answer.next();
    answer.complete();
    expect(view.showSaved).toHaveBeenCalledTimes(1);
    expect(view.showSaving).toHaveBeenLastCalledWith(false);
    expect(view.showError).not.toHaveBeenCalled();
  });

  it.each(['PASSWORD_LINK_INVALID', 'PASSWORD_LINK_EXPIRED'])(
    'FR-ACC-002 tells the page that the link no longer works when the answer is %s',
    (code) => {
      const execute = jest
        .fn()
        .mockReturnValue(throwError(() => ApiError.fromProblem(code, 'Este enlace ya venció.')));
      const view = viewDouble();

      presenterWith(execute, view).save('link-token', password);

      expect(view.showLinkRejected).toHaveBeenCalledWith('Este enlace ya venció.');
      expect(view.showError).not.toHaveBeenCalled();
      expect(view.showSaving).toHaveBeenLastCalledWith(false);
    },
  );

  it.each([
    ['PASSWORD_TOO_WEAK', 'La contraseña no cumple las reglas.'],
    ['INTERNAL_ERROR', 'Ocurrió un error inesperado.'],
  ])('FR-ACC-002 tells the page the message of a %s answer', (code, detail) => {
    const execute = jest.fn().mockReturnValue(throwError(() => ApiError.fromProblem(code, detail)));
    const view = viewDouble();

    presenterWith(execute, view).save('link-token', password);

    expect(view.showError).toHaveBeenCalledWith(detail);
    expect(view.showLinkRejected).not.toHaveBeenCalled();
    expect(view.showSaved).not.toHaveBeenCalled();
    expect(view.showSaving).toHaveBeenLastCalledWith(false);
  });

  it('FR-ACC-002 never tells the page that it saved without connection', () => {
    const execute = jest.fn().mockReturnValue(throwError(() => ApiError.network()));
    const view = viewDouble();

    presenterWith(execute, view).save('link-token', password);

    expect(view.showError).toHaveBeenCalledWith(ApiError.network().message);
    expect(view.showSaved).not.toHaveBeenCalled();
  });

  it('FR-ACC-002 shows the generic message for an error that is not an ApiError', () => {
    const execute = jest.fn().mockReturnValue(throwError(() => new Error('boom')));
    const view = viewDouble();

    presenterWith(execute, view).save('link-token', password);

    expect(view.showError).toHaveBeenCalledWith(ApiError.unknown().message);
  });
});
