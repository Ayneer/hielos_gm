import { TestBed } from '@angular/core/testing';
import { Subject, throwError } from 'rxjs';
import { ApiError } from '../../../../../../shared/model/api-error.model';
import { RequestPasswordRecoveryUseCase } from '../../use-cases/request-password-recovery/request-password-recovery.use-case';
import { ForgotPasswordPresenter } from './forgot-password.presenter';
import { ForgotPasswordView } from '../../interfaces/forgot-password.view';

// FR-ACC-002: the presenter asks for a new link with the email that the page already validated,
// and tells the page what to show.

function viewDouble(): jest.Mocked<ForgotPasswordView> {
  return { showSending: jest.fn(), showSent: jest.fn(), showError: jest.fn() };
}

function presenterWith(execute: jest.Mock, view: ForgotPasswordView): ForgotPasswordPresenter {
  TestBed.configureTestingModule({
    providers: [{ provide: RequestPasswordRecoveryUseCase, useValue: { execute } }],
  });
  return TestBed.runInInjectionContext(() => new ForgotPasswordPresenter(view));
}

describe('FR-ACC-002 ForgotPasswordPresenter', () => {
  it('FR-ACC-002 asks for the link and tells the page that it is sending and then sent', () => {
    const answer = new Subject<void>();
    const execute = jest.fn().mockReturnValue(answer);
    const view = viewDouble();

    presenterWith(execute, view).send('ana@hielosgm.co');

    expect(execute).toHaveBeenCalledWith('ana@hielosgm.co');
    expect(view.showSending).toHaveBeenLastCalledWith(true);

    answer.next();
    answer.complete();
    expect(view.showSent).toHaveBeenCalledTimes(1);
    expect(view.showSending).toHaveBeenLastCalledWith(false);
  });

  it('FR-ACC-002 tells the page the message when the request fails', () => {
    const execute = jest.fn().mockReturnValue(throwError(() => ApiError.network()));
    const view = viewDouble();

    presenterWith(execute, view).send('ana@hielosgm.co');

    expect(view.showError).toHaveBeenCalledWith(ApiError.network().message);
    expect(view.showSent).not.toHaveBeenCalled();
    expect(view.showSending).toHaveBeenLastCalledWith(false);
  });

  it('FR-ACC-002 shows the generic message for an error that is not an ApiError', () => {
    const execute = jest.fn().mockReturnValue(throwError(() => new Error('boom')));
    const view = viewDouble();

    presenterWith(execute, view).send('ana@hielosgm.co');

    expect(view.showError).toHaveBeenCalledWith(ApiError.unknown().message);
  });
});
