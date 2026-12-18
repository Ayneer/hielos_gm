import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { NEVER, Observable, of, throwError } from 'rxjs';
import { ApiError } from '../../shared/model/api-error.model';
import { UserSession } from '../../shared/model/user-session.model';
import { CurrentSessionService } from '../session/current-session.service';
import { noSessionGuard } from './no-session.guard';

// FR-ACC-003: with a session in force the sign-in and the request for a new password link make no
// sense, so they send the user back to the main screen. Without one, they open as always.

@Component({ template: 'Inicio' })
class HomeScreen {}

@Component({ template: 'Ingreso' })
class SignInScreen {}

const session = new UserSession('u-1', 'Ana Gómez', 'admin@hielosgm.co', [], new Date());

class FakeCurrentSession {
  active = false;
  answer: Observable<UserSession> = NEVER;
  readonly restore = jest.fn((): Observable<UserSession> => this.answer);

  knowsNoSession = false;

  hasActiveSession(): boolean {
    return this.active;
  }

  knowsThereIsNoSession(): boolean {
    return this.knowsNoSession;
  }
}

describe('FR-ACC-003 no session guard', () => {
  let currentSession: FakeCurrentSession;

  beforeEach(() => {
    currentSession = new FakeCurrentSession();
    TestBed.configureTestingModule({
      providers: [
        { provide: CurrentSessionService, useValue: currentSession },
        provideRouter([
          { path: '', component: HomeScreen },
          { path: 'auth/login', component: SignInScreen, canActivate: [noSessionGuard] },
        ]),
      ],
    });
  });

  it('FR-ACC-003 sends the user to the main screen with a session in force in memory', async () => {
    currentSession.active = true;

    const harness = await RouterTestingHarness.create('/auth/login');

    expect(TestBed.inject(Router).url).toBe('/');
    expect(harness.routeNativeElement?.textContent).toBe('Inicio');
    expect(currentSession.restore).not.toHaveBeenCalled();
  });

  it('FR-ACC-003 opens the screen at once when the session was just closed or ended', async () => {
    currentSession.knowsNoSession = true;

    const harness = await RouterTestingHarness.create('/auth/login');

    expect(harness.routeNativeElement?.textContent).toBe('Ingreso');
    expect(currentSession.restore).not.toHaveBeenCalled();
  });

  it('FR-ACC-003 sends the user to the main screen when the backend still has the session', async () => {
    currentSession.answer = of(session);
    await RouterTestingHarness.create('/auth/login');

    expect(TestBed.inject(Router).url).toBe('/');
  });

  it.each([
    { reason: 'the backend has no session', error: ApiError.fromProblem('SESSION_INVALID', 'T.') },
    { reason: 'the session cannot be read', error: ApiError.network() },
  ])('FR-ACC-003 opens the screen when $reason', async ({ error }) => {
    currentSession.answer = throwError(() => error);
    const harness = await RouterTestingHarness.create('/auth/login');

    expect(TestBed.inject(Router).url).toBe('/auth/login');
    expect(harness.routeNativeElement?.textContent).toBe('Ingreso');
  });
});
