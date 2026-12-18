import { HttpClient, HttpContext, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom } from 'rxjs';
import { ApiErrorDto } from '../../shared/interfaces/api-error.dto';
import { ApiError } from '../../shared/model/api-error.model';
import { CurrentSessionService } from '../session/current-session.service';
import { SESSION_CHECK } from '../session/session-check.context';
import { apiErrorInterceptor } from './api-error.interceptor';
import { sessionExpiredInterceptor } from './session-expired.interceptor';

// FR-ACC-003: any route of the API answers 401 SESSION_INVALID when the session expired or was
// closed (ADR-009). The interceptor then ends the session in memory, which opens the sign-in with
// the detail of the backend, and still passes the error to the caller. The checks of the session
// itself (GET /auth/session) are left to whoever asked.

const URL = '/api/v1/sample-sales';
const ENDED = 'Tu sesión terminó. Inicia sesión de nuevo.';

function problem(status: number, code: string, detail: string): ApiErrorDto {
  return { type: 'about:blank', title: 'Título', status, detail, instance: URL, code };
}

describe('FR-ACC-003 session expired interceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;
  const currentSession = { end: jest.fn() };

  beforeEach(() => {
    currentSession.end.mockClear();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([sessionExpiredInterceptor, apiErrorInterceptor])),
        provideHttpClientTesting(),
        { provide: CurrentSessionService, useValue: currentSession },
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function fail(context?: HttpContext): Promise<unknown> {
    return firstValueFrom(http.get(URL, { context })).catch((error: unknown) => error);
  }

  it('FR-ACC-003 ends the session with the detail of the backend and passes the error on', async () => {
    const result = fail();
    backend
      .expectOne(URL)
      .flush(problem(401, 'SESSION_INVALID', ENDED), { status: 401, statusText: 'Unauthorized' });

    expect(await result).toEqual(ApiError.fromProblem('SESSION_INVALID', ENDED));
    expect(currentSession.end).toHaveBeenCalledWith(ENDED);
  });

  it('FR-ACC-003 leaves the check of the session to whoever asked for it', async () => {
    const result = fail(new HttpContext().set(SESSION_CHECK, true));
    backend
      .expectOne(URL)
      .flush(problem(401, 'SESSION_INVALID', ENDED), { status: 401, statusText: 'Unauthorized' });

    expect(await result).toBeInstanceOf(ApiError);
    expect(currentSession.end).not.toHaveBeenCalled();
  });

  it.each([
    { reason: 'another rejection', status: 401, code: 'INVALID_CREDENTIALS' },
    { reason: 'another error', status: 400, code: 'INVALID_REQUEST' },
  ])('FR-ACC-003 keeps the session on $reason', async ({ status, code }) => {
    const result = fail();
    backend.expectOne(URL).flush(problem(status, code, 'Otro.'), { status, statusText: 'Error' });

    expect(await result).toBeInstanceOf(ApiError);
    expect(currentSession.end).not.toHaveBeenCalled();
  });

  it('FR-ACC-003 keeps the session without connection', async () => {
    const result = fail();
    backend.expectOne(URL).error(new ProgressEvent('error'), { status: 0 });

    expect(await result).toEqual(ApiError.network());
    expect(currentSession.end).not.toHaveBeenCalled();
  });

  it('FR-ACC-003 lets a successful answer pass unchanged', async () => {
    const result = firstValueFrom(http.get(URL));
    backend.expectOne(URL).flush({ data: 'ok' });

    expect(await result).toEqual({ data: 'ok' });
  });
});
