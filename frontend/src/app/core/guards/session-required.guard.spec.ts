import { TestBed } from '@angular/core/testing';
import { provideRouter, RedirectCommand, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { Component, signal } from '@angular/core';
import { NEVER, Observable, of, throwError } from 'rxjs';
import { ApiError } from '../../shared/model/api-error.model';
import { UserSession } from '../../shared/model/user-session.model';
import { CurrentSessionService } from '../session/current-session.service';
import { sessionRequiredGuard } from './session-required.guard';

// FR-ACC-003: the screens after signing in open only with a session in force. With one in memory
// they open at once; otherwise, as on a reload, the guard reads it from the backend, and without
// one it opens the sign-in.

@Component({ template: 'Pantalla protegida' })
class ProtectedScreen {}

@Component({ template: 'Ingreso' })
class SignInScreen {}

const ENDED = 'Tu sesión terminó. Inicia sesión de nuevo.';
const session = new UserSession('u-1', 'Ana Gómez', 'admin@hielosgm.co', [], new Date());

class FakeCurrentSession {
  active = false;
  answer: Observable<UserSession> = NEVER;
  readonly session = signal<UserSession | null>(null);
  readonly restore = jest.fn((): Observable<UserSession> => this.answer);
  readonly signInRedirect = jest.fn(
    () =>
      new RedirectCommand(TestBed.inject(Router).parseUrl('/auth/login'), {
        state: { from: 'guard' },
      }),
  );

  hasActiveSession(): boolean {
    return this.active;
  }
}

describe('FR-ACC-003 session required guard', () => {
  let currentSession: FakeCurrentSession;

  beforeEach(() => {
    currentSession = new FakeCurrentSession();
    TestBed.configureTestingModule({
      providers: [
        { provide: CurrentSessionService, useValue: currentSession },
        provideRouter([
          { path: 'auth/login', component: SignInScreen },
          { path: '', component: ProtectedScreen, canActivate: [sessionRequiredGuard] },
        ]),
      ],
    });
  });

  it('FR-ACC-003 opens the screen at once with a session in force in memory', async () => {
    currentSession.active = true;

    const harness = await RouterTestingHarness.create('/');

    expect(harness.routeNativeElement?.textContent).toBe('Pantalla protegida');
    expect(currentSession.restore).not.toHaveBeenCalled();
  });

  it('FR-ACC-003 reads the session from the backend on a reload and opens the screen', async () => {
    currentSession.answer = of(session);
    const harness = await RouterTestingHarness.create('/');

    expect(currentSession.restore).toHaveBeenCalledTimes(1);
    expect(harness.routeNativeElement?.textContent).toBe('Pantalla protegida');
  });

  it('FR-ACC-003 opens the sign-in when the backend has no session in force', async () => {
    const rejection = ApiError.fromProblem('SESSION_INVALID', ENDED);
    currentSession.answer = throwError(() => rejection);
    const harness = await RouterTestingHarness.create('/');

    expect(currentSession.signInRedirect).toHaveBeenCalledWith(rejection);
    expect(TestBed.inject(Router).url).toBe('/auth/login');
    expect(harness.routeNativeElement?.textContent).toBe('Ingreso');
  });

  it('FR-ACC-003 opens the sign-in when the session cannot be read', async () => {
    currentSession.answer = throwError(() => ApiError.network());
    await RouterTestingHarness.create('/');

    expect(TestBed.inject(Router).url).toBe('/auth/login');
  });
});
