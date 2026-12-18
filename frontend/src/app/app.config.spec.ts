import { HttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { TitleStrategy } from '@angular/router';
import { appConfig } from './app.config';
import { BusinessTitleStrategy } from './core/config/business-title.strategy';
import { CurrentSessionService } from './core/session/current-session.service';
import { withIdempotencyKey } from './core/interceptors/idempotency.interceptor';
import { ApiError } from './shared/model/api-error.model';
import { IdempotencyKey } from './shared/model/idempotency-key.model';

describe('NFR-DATA-003 application HTTP configuration', () => {
  it('NFR-DATA-003 registers the idempotency interceptor for every HttpClient request', () => {
    TestBed.configureTestingModule({
      providers: [...appConfig.providers, provideHttpClientTesting()],
    });
    const backend = TestBed.inject(HttpTestingController);
    const key = IdempotencyKey.generate();

    TestBed.inject(HttpClient)
      .post('/api/v1/sample-sales', {}, { context: withIdempotencyKey(key) })
      .subscribe();

    const request = backend.expectOne('/api/v1/sample-sales');
    expect(request.request.headers.get('Idempotency-Key')).toBe(key.value);
    request.flush({});
    backend.verify();
  });
});

describe('NFR-UX-001 application HTTP configuration', () => {
  it('NFR-UX-001 registers the API error interceptor for every HttpClient request', async () => {
    TestBed.configureTestingModule({
      providers: [...appConfig.providers, provideHttpClientTesting()],
    });
    const backend = TestBed.inject(HttpTestingController);

    const result = new Promise<unknown>((resolve) => {
      TestBed.inject(HttpClient).get('/api/v1/sample-sales').subscribe({ error: resolve });
    });
    backend.expectOne('/api/v1/sample-sales').error(new ProgressEvent('error'), { status: 0 });

    expect(await result).toEqual(ApiError.network());
    backend.verify();
  });
});

describe('FR-ACC-003 application HTTP configuration', () => {
  it('FR-ACC-003 ends the session when any request of the API says it ended', async () => {
    const currentSession = { end: jest.fn() };
    TestBed.configureTestingModule({
      providers: [
        ...appConfig.providers,
        provideHttpClientTesting(),
        { provide: CurrentSessionService, useValue: currentSession },
      ],
    });
    const backend = TestBed.inject(HttpTestingController);
    const detail = 'Tu sesión terminó. Inicia sesión de nuevo.';

    const result = new Promise<unknown>((resolve) => {
      TestBed.inject(HttpClient).get('/api/v1/sample-sales').subscribe({ error: resolve });
    });
    backend.expectOne('/api/v1/sample-sales').flush(
      {
        type: 'about:blank',
        title: 'Sesión no válida',
        status: 401,
        detail,
        instance: '/api/v1/sample-sales',
        code: 'SESSION_INVALID',
      },
      { status: 401, statusText: 'Unauthorized' },
    );

    expect(await result).toEqual(ApiError.fromProblem('SESSION_INVALID', detail));
    expect(currentSession.end).toHaveBeenCalledWith(detail);
    backend.verify();
  });
});

describe('FR-ACC-002 application title configuration', () => {
  it('FR-ACC-002 titles every screen with the business name of the environment', () => {
    TestBed.configureTestingModule({ providers: appConfig.providers });

    expect(TestBed.inject(TitleStrategy)).toBeInstanceOf(BusinessTitleStrategy);
  });
});
