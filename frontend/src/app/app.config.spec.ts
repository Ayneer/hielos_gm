import { HttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { appConfig } from './app.config';
import { withIdempotencyKey } from './core/interceptors/idempotency.interceptor';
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
