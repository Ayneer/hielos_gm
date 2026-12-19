import { provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter, RedirectCommand, Router } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { ApiErrorDto } from '../../shared/interfaces/api-error.dto';
import { CurrentSessionResponseDto } from '../../shared/interfaces/current-session-response.dto';
import { ApiError } from '../../shared/model/api-error.model';
import { RoleScope } from '../../shared/model/role-scope.model';
import { SessionEndedNotice } from '../../shared/model/session-ended-notice.model';
import { VisibleSite } from '../../shared/model/visible-site.model';
import { apiErrorInterceptor } from '../interceptors/api-error.interceptor';
import { BrowserStorageKey, BrowserStorageService } from '../storage/browser-storage.service';
import { CurrentSessionService } from './current-session.service';
import { SESSION_CHECK } from './session-check.context';

// FR-ACC-003: the session in force lives in memory while it lasts (ADR-009). On reload it is read
// again from GET /auth/session; when expiresAt arrives the screen asks the backend and, if the
// session ended, opens the sign-in with the detail of the backend; signing out calls
// POST /auth/logout, which always answers 204 and clears the cookie.

const SESSION_URL = '/api/v1/auth/session';
const LOGOUT_URL = '/api/v1/auth/logout';
const ENDED = 'Tu sesión terminó. Inicia sesión de nuevo.';
const NOW = new Date('2026-12-17T13:41:00-05:00');
const IN_24_HOURS = '2026-12-18T13:41:00-05:00';

function answer(expiresAt = IN_24_HOURS): { data: CurrentSessionResponseDto } {
  return {
    data: {
      user: { id: 'u-1', name: 'Ana Gómez', email: 'admin@hielosgm.co' },
      roles: [{ name: 'ADMINISTRATOR', scope: 'ORGANIZATION', siteId: null }],
      sites: [
        { id: 's-1', name: 'Sede norte' },
        { id: 's-2', name: 'Sede sur' },
      ],
      expiresAt,
    },
  };
}

function problem(code: string, detail: string): ApiErrorDto {
  return { type: 'about:blank', title: 'Título', status: 401, detail, instance: SESSION_URL, code };
}

describe('FR-ACC-003 current session', () => {
  let service: CurrentSessionService;
  let backend: HttpTestingController;
  let router: Router;

  beforeEach(() => {
    jest.useFakeTimers({ now: NOW });
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([apiErrorInterceptor])),
        provideHttpClientTesting(),
        provideRouter([]),
      ],
    });
    service = TestBed.inject(CurrentSessionService);
    backend = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    jest.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
  });

  afterEach(() => {
    backend.verify();
    jest.useRealTimers();
    jest.restoreAllMocks();
  });

  async function restore(expiresAt = IN_24_HOURS): Promise<void> {
    const result = firstValueFrom(service.restore());
    backend.expectOne(SESSION_URL).flush(answer(expiresAt));
    await result;
  }

  function sessionCheck() {
    return backend.expectOne(SESSION_URL);
  }

  function rejectCheck(code = 'SESSION_INVALID', detail = ENDED): void {
    sessionCheck().flush(problem(code, detail), { status: 401, statusText: 'Unauthorized' });
  }

  it('FR-ACC-003 starts without a session in memory', () => {
    expect(service.session()).toBeNull();
    expect(service.hasActiveSession()).toBe(false);
    expect(service.knowsThereIsNoSession()).toBe(false);
  });

  describe('FR-ACC-003 knowing that there is no session, so the sign-in opens without asking', () => {
    it('FR-ACC-003 knows it when the backend says there is no session', async () => {
      const result = firstValueFrom(service.restore()).catch(() => undefined);
      rejectCheck();
      await result;

      expect(service.knowsThereIsNoSession()).toBe(true);
    });

    it('FR-ACC-003 does not know it when the backend could not be reached', async () => {
      const result = firstValueFrom(service.restore()).catch(() => undefined);
      sessionCheck().error(new ProgressEvent('error'), { status: 0 });
      await result;

      expect(service.knowsThereIsNoSession()).toBe(false);
    });

    it('FR-ACC-003 forgets it when a session is read again', async () => {
      const result = firstValueFrom(service.restore()).catch(() => undefined);
      rejectCheck();
      await result;

      await restore();

      expect(service.knowsThereIsNoSession()).toBe(false);
    });

    it('FR-ACC-003 knows it after the session ended or a route sent the user to the sign-in', async () => {
      await restore();
      service.end(ENDED);
      expect(service.knowsThereIsNoSession()).toBe(true);

      await restore();
      service.signInRedirect(ApiError.network());
      expect(service.knowsThereIsNoSession()).toBe(true);
    });
  });

  it('FR-ACC-003 reads the session in force from the backend and keeps it in memory', async () => {
    const result = firstValueFrom(service.restore());
    const request = sessionCheck();
    expect(request.request.method).toBe('GET');
    expect(request.request.context.get(SESSION_CHECK)).toBe(true);
    request.flush(answer());
    const session = await result;

    expect(session.userName).toBe('Ana Gómez');
    expect(session.userEmail).toBe('admin@hielosgm.co');
    expect(session.userId).toBe('u-1');
    expect(session.roles[0].scope).toBe(RoleScope.ORGANIZATION);
    expect(session.roles[0].siteId).toBeNull();
    expect(session.expiresAt).toEqual(new Date(IN_24_HOURS));
    expect(session.sites).toEqual([
      new VisibleSite('s-1', 'Sede norte'),
      new VisibleSite('s-2', 'Sede sur'),
    ]);
    expect(service.session()).toBe(session);
    expect(service.hasActiveSession()).toBe(true);
  });

  it('FR-ACC-003 passes the rejection of the backend to the caller and keeps nothing', async () => {
    const result = firstValueFrom(service.restore()).catch((error: unknown) => error);
    rejectCheck();

    expect(await result).toEqual(ApiError.fromProblem('SESSION_INVALID', ENDED));
    expect(service.session()).toBeNull();
  });

  it('FR-ACC-003 is no longer in force at the instant of expiresAt', async () => {
    await restore();

    jest.setSystemTime(new Date(IN_24_HOURS));

    expect(service.hasActiveSession()).toBe(false);
  });

  describe('FR-ACC-003 when expiresAt arrives', () => {
    it('FR-ACC-003 asks the backend and opens the sign-in with its detail when the session ended', async () => {
      await restore();

      jest.advanceTimersByTime(24 * 60 * 60 * 1000 - 1);
      backend.expectNone(SESSION_URL);
      jest.advanceTimersByTime(1);
      rejectCheck();

      expect(service.session()).toBeNull();
      expect(router.navigateByUrl).toHaveBeenCalledWith('/auth/login', {
        state: SessionEndedNotice.state(ENDED),
      });
    });

    it('FR-ACC-003 opens the sign-in without a notice when the check fails for another reason', async () => {
      await restore();

      jest.advanceTimersByTime(24 * 60 * 60 * 1000);
      sessionCheck().error(new ProgressEvent('error'), { status: 0 });

      expect(service.session()).toBeNull();
      expect(router.navigateByUrl).toHaveBeenCalledWith('/auth/login', {});
    });

    it('FR-ACC-003 keeps the session that the backend still accepts and checks again a minute later', async () => {
      await restore();

      jest.advanceTimersByTime(24 * 60 * 60 * 1000);
      sessionCheck().flush(answer(IN_24_HOURS));
      expect(service.session()).not.toBeNull();
      expect(router.navigateByUrl).not.toHaveBeenCalled();

      jest.advanceTimersByTime(59_999);
      backend.expectNone(SESSION_URL);
      jest.advanceTimersByTime(1);
      rejectCheck();

      expect(service.session()).toBeNull();
    });

    it('FR-ACC-003 follows the expiresAt of the last session read', async () => {
      await restore();
      await restore('2026-12-17T14:41:00-05:00');

      jest.advanceTimersByTime(60 * 60 * 1000);
      rejectCheck();

      expect(service.session()).toBeNull();
    });
  });

  describe('FR-ACC-003 when a request of the API says the session ended', () => {
    it('FR-ACC-003 forgets the session and opens the sign-in with the detail of the backend', async () => {
      await restore();

      service.end(ENDED);

      expect(service.session()).toBeNull();
      expect(router.navigateByUrl).toHaveBeenCalledWith('/auth/login', {
        state: SessionEndedNotice.state(ENDED),
      });
      jest.advanceTimersByTime(24 * 60 * 60 * 1000);
      backend.expectNone(SESSION_URL);
    });

    it('FR-ORG-002 forgets the active site of the tab, so the next user starts in the first site', async () => {
      await restore();
      const storage = TestBed.inject(BrowserStorageService);
      storage.write(BrowserStorageKey.ACTIVE_SITE_ID, 's-2');

      const result = firstValueFrom(service.signOut(), { defaultValue: undefined });
      backend.expectOne(LOGOUT_URL).flush(null, { status: 204, statusText: 'No Content' });
      await result;

      expect(storage.read(BrowserStorageKey.ACTIVE_SITE_ID)).toBeNull();
    });

    it('FR-ORG-002 forgets the active site of the tab when the session ends by itself', async () => {
      await restore();
      const storage = TestBed.inject(BrowserStorageService);
      storage.write(BrowserStorageKey.ACTIVE_SITE_ID, 's-2');

      service.end(ENDED);

      expect(storage.read(BrowserStorageKey.ACTIVE_SITE_ID)).toBeNull();
    });

    it('FR-ACC-003 does nothing more when the session was already forgotten', async () => {
      await restore();
      service.end(ENDED);

      service.end(ENDED);

      expect(router.navigateByUrl).toHaveBeenCalledTimes(1);
    });
  });

  describe('FR-ACC-003 where a failed check of a route leads', () => {
    it('FR-ACC-003 opens the sign-in with the detail of the backend when the session in memory ended', async () => {
      await restore();

      const redirect = service.signInRedirect(ApiError.fromProblem('SESSION_INVALID', ENDED));

      expect(redirect).toBeInstanceOf(RedirectCommand);
      expect(router.serializeUrl(redirect.redirectTo)).toBe('/auth/login');
      expect(redirect.navigationBehaviorOptions).toEqual({
        state: SessionEndedNotice.state(ENDED),
      });
      expect(service.session()).toBeNull();
    });

    it('FR-ACC-003 opens the sign-in without a notice when there was no session in memory', () => {
      const redirect = service.signInRedirect(ApiError.fromProblem('SESSION_INVALID', ENDED));

      expect(router.serializeUrl(redirect.redirectTo)).toBe('/auth/login');
      expect(redirect.navigationBehaviorOptions).toEqual({});
    });

    it('FR-ACC-003 opens the sign-in without a notice when the check failed for another reason', async () => {
      await restore();

      const redirect = service.signInRedirect(ApiError.network());

      expect(redirect.navigationBehaviorOptions).toEqual({});
      expect(service.session()).toBeNull();
    });
  });

  describe('FR-ACC-003 signing out', () => {
    it('FR-ACC-003 closes the session in the backend, forgets it and opens the sign-in', async () => {
      await restore();

      const result = firstValueFrom(service.signOut(), { defaultValue: undefined });
      const request = backend.expectOne(LOGOUT_URL);
      expect(request.request.method).toBe('POST');
      request.flush(null, { status: 204, statusText: 'No Content' });
      await result;

      expect(service.session()).toBeNull();
      expect(service.knowsThereIsNoSession()).toBe(true);
      expect(router.navigateByUrl).toHaveBeenCalledWith('/auth/login');
      jest.advanceTimersByTime(24 * 60 * 60 * 1000);
      backend.expectNone(SESSION_URL);
    });

    it('FR-ACC-003 keeps the session when the backend could not be reached', async () => {
      await restore();

      const result = firstValueFrom(service.signOut()).catch((error: unknown) => error);
      backend.expectOne(LOGOUT_URL).error(new ProgressEvent('error'), { status: 0 });

      expect(await result).toEqual(ApiError.network());
      expect(service.session()).not.toBeNull();
      expect(router.navigateByUrl).not.toHaveBeenCalled();
    });
  });
});
