import {
  HttpClient,
  HttpContext,
  HttpContextToken,
  provideHttpClient,
  withInterceptors,
} from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { EMPTY, Observable, Subscription, tap } from 'rxjs';
import { IdempotencyKey } from '../../shared/model/idempotency-key.model';
import { SaveAttempt } from '../../shared/model/save-attempt.model';
import {
  IDEMPOTENCY_KEY,
  IDEMPOTENCY_KEY_HEADER,
  idempotencyInterceptor,
  withIdempotencyKey,
} from './idempotency.interceptor';

const SALES_URL = '/api/v1/sample-sales';

interface SampleSale {
  customer: string;
  bags: number;
}

interface SampleSaleResult {
  id: string;
}

// How a feature uses idempotency: the service passes the key in the HttpContext and the use
// case owns the SaveAttempt. Only the tests have this sample; real features follow it.
class SampleSalesHttpService {
  constructor(private readonly http: HttpClient) {}

  register(sale: SampleSale, key: IdempotencyKey): Observable<SampleSaleResult> {
    return this.http.post<SampleSaleResult>(SALES_URL, sale, {
      context: withIdempotencyKey(key),
    });
  }
}

class RegisterSampleSaleUseCase {
  private readonly attempt = new SaveAttempt<SampleSale>();

  constructor(private readonly service: SampleSalesHttpService) {}

  get saving(): boolean {
    return this.attempt.saving;
  }

  execute(sale: SampleSale): Observable<SampleSaleResult> {
    const key = this.attempt.start(sale);
    if (key === null) {
      return EMPTY;
    }
    return this.service.register(sale, key).pipe(
      tap({
        next: () => this.attempt.succeeded(),
        error: () => this.attempt.failed(),
        unsubscribe: () => this.attempt.failed(),
      }),
    );
  }
}

describe('NFR-DATA-003 idempotency interceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([idempotencyInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  it('NFR-DATA-003 sends the key of the request in the Idempotency-Key header', () => {
    const key = IdempotencyKey.generate();

    http.post(SALES_URL, {}, { context: withIdempotencyKey(key) }).subscribe();

    const request = backend.expectOne(SALES_URL);
    expect(IDEMPOTENCY_KEY_HEADER).toBe('Idempotency-Key');
    expect(request.request.headers.get('Idempotency-Key')).toBe(key.value);
    request.flush({});
  });

  it('NFR-DATA-003 adds no header to a request without a key', () => {
    http.get('/api/v1/sample-sales').subscribe();

    const request = backend.expectOne(SALES_URL);
    expect(request.request.headers.has('Idempotency-Key')).toBe(false);
    expect(request.request.context.get(IDEMPOTENCY_KEY)).toBeNull();
    request.flush([]);
  });

  it('NFR-DATA-003 keeps the other values of a context it receives', () => {
    const key = IdempotencyKey.generate();
    const other = new HttpContextToken(() => 'default');
    const context = withIdempotencyKey(key, new HttpContext().set(other, 'kept'));

    expect(context.get(IDEMPOTENCY_KEY)).toBe(key);
    expect(context.get(other)).toBe('kept');
  });
});

describe('NFR-DATA-003 a use case with SaveAttempt (double tap and network retry)', () => {
  let backend: HttpTestingController;
  let useCase: RegisterSampleSaleUseCase;
  const sale: SampleSale = { customer: 'Tienda La Esquina', bags: 10 };

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([idempotencyInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    backend = TestBed.inject(HttpTestingController);
    useCase = new RegisterSampleSaleUseCase(new SampleSalesHttpService(TestBed.inject(HttpClient)));
  });

  afterEach(() => backend.verify());

  function networkFailure(): void {
    backend.expectOne(SALES_URL).error(new ProgressEvent('error'), { status: 0 });
  }

  it('NFR-DATA-003 sends a single request when the user taps Save twice', () => {
    const results: SampleSaleResult[] = [];

    useCase.execute(sale).subscribe((result) => results.push(result));
    useCase.execute(sale).subscribe((result) => results.push(result));

    expect(useCase.saving).toBe(true);
    backend.expectOne(SALES_URL).flush({ id: 'sale-1' });
    expect(results).toEqual([{ id: 'sale-1' }]);
    expect(useCase.saving).toBe(false);
  });

  it('NFR-DATA-003 sends the same key when the user retries after a network failure', () => {
    const errors: unknown[] = [];

    useCase.execute(sale).subscribe({ error: (error: unknown) => errors.push(error) });
    const first = backend.expectOne(SALES_URL);
    const firstKey = first.request.headers.get('Idempotency-Key');
    first.error(new ProgressEvent('error'), { status: 0 });

    expect(errors).toHaveLength(1);
    expect(useCase.saving).toBe(false);

    useCase.execute({ ...sale }).subscribe();
    const retry = backend.expectOne(SALES_URL);
    expect(retry.request.headers.get('Idempotency-Key')).toBe(firstKey);
    retry.flush({ id: 'sale-1' });
  });

  it('NFR-DATA-003 does not retry by itself after a network failure', () => {
    useCase.execute(sale).subscribe({ error: () => undefined });

    networkFailure();

    backend.expectNone(SALES_URL);
  });

  it('NFR-DATA-003 sends a new key when the data changed before the retry', () => {
    useCase.execute(sale).subscribe({ error: () => undefined });
    const first = backend.expectOne(SALES_URL);
    const firstKey = first.request.headers.get('Idempotency-Key');
    first.error(new ProgressEvent('error'), { status: 0 });

    useCase.execute({ ...sale, bags: 12 }).subscribe();
    const changed = backend.expectOne(SALES_URL);

    expect(changed.request.headers.get('Idempotency-Key')).not.toBe(firstKey);
    changed.flush({ id: 'sale-2' });
  });

  it('NFR-DATA-003 sends a new key for the next sale after a success', () => {
    useCase.execute(sale).subscribe();
    const first = backend.expectOne(SALES_URL);
    const firstKey = first.request.headers.get('Idempotency-Key');
    first.flush({ id: 'sale-1' });

    useCase.execute(sale).subscribe();
    const next = backend.expectOne(SALES_URL);

    expect(next.request.headers.get('Idempotency-Key')).not.toBe(firstKey);
    next.flush({ id: 'sale-2' });
  });

  it('NFR-DATA-003 lets the user save again with the same key after leaving a save in progress', () => {
    const subscription: Subscription = useCase.execute(sale).subscribe();
    const first = backend.expectOne(SALES_URL);
    const firstKey = first.request.headers.get('Idempotency-Key');

    subscription.unsubscribe();

    expect(first.cancelled).toBe(true);
    expect(useCase.saving).toBe(false);
    useCase.execute(sale).subscribe();
    const retry = backend.expectOne(SALES_URL);
    expect(retry.request.headers.get('Idempotency-Key')).toBe(firstKey);
    retry.flush({ id: 'sale-1' });
  });

  it('NFR-DATA-003 keeps the key after an error answered by the server', () => {
    useCase.execute(sale).subscribe({ error: () => undefined });
    const first = backend.expectOne(SALES_URL);
    const firstKey = first.request.headers.get('Idempotency-Key');
    first.flush({ code: 'SERVER_ERROR' }, { status: 503, statusText: 'Service Unavailable' });

    useCase.execute(sale).subscribe();
    const retry = backend.expectOne(SALES_URL);

    expect(retry.request.headers.get('Idempotency-Key')).toBe(firstKey);
    retry.flush({ id: 'sale-1' });
  });
});
