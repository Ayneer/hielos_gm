import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { firstValueFrom, throwError } from 'rxjs';
import { ApiErrorDto } from '../../shared/interfaces/api-error.dto';
import { ApiErrorCode } from '../../shared/model/api-error-code.model';
import { ApiError } from '../../shared/model/api-error.model';
import { apiErrorInterceptor } from './api-error.interceptor';

// NFR-UX-001: every failed request reaches the use cases as an ApiError with its code and the
// Spanish detail of the backend, or the text of the frontend when there is no usable answer.

const URL = '/api/v1/sample-sales';

function problem(status: number, code: string, detail = 'Texto del servidor.'): ApiErrorDto {
  return { type: 'about:blank', title: 'Título', status, detail, instance: URL, code };
}

describe('NFR-UX-001 API error interceptor', () => {
  let http: HttpClient;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([apiErrorInterceptor])),
        provideHttpClientTesting(),
      ],
    });
    http = TestBed.inject(HttpClient);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  async function failWith(
    answer: (request: ReturnType<HttpTestingController['expectOne']>) => void,
  ) {
    const result = firstValueFrom(http.post(URL, {}));
    answer(backend.expectOne(URL));
    return result.then(
      () => {
        throw new Error('The request should fail');
      },
      (error: unknown) => error,
    );
  }

  it.each([
    [400, 'INVALID_REQUEST'],
    [404, 'RESOURCE_NOT_FOUND'],
    [409, 'IDEMPOTENCY_KEY_REUSED'],
    [409, 'CONCURRENT_MODIFICATION'],
    [500, 'INTERNAL_ERROR'],
  ] as const)(
    'NFR-UX-001 turns a %i with the code %s into its code and the detail of the backend',
    async (status, code) => {
      const detail = `Texto en español para ${status}.`;
      const error = await failWith((request) =>
        request.flush(problem(status, code, detail), { status, statusText: 'Error' }),
      );

      expect(error).toBeInstanceOf(ApiError);
      expect((error as ApiError).code).toBe(code);
      expect((error as ApiError).message).toBe(detail);
    },
  );

  it('NFR-UX-001 reports a request without answer as a network error, not as saved', async () => {
    const error = await failWith((request) =>
      request.error(new ProgressEvent('error'), { status: 0 }),
    );

    expect(error).toEqual(ApiError.network());
    expect((error as ApiError).code).toBe(ApiErrorCode.NETWORK_ERROR);
    expect((error as ApiError).message).toBe(ApiError.network().message);
  });

  it('NFR-UX-001 shows the Spanish detail of the backend for a code the frontend does not know', async () => {
    const error = await failWith((request) =>
      request.flush(problem(422, 'STOCK_NOT_ENOUGH', 'No hay suficientes bolsas en la sede.'), {
        status: 422,
        statusText: 'Unprocessable Content',
      }),
    );

    expect((error as ApiError).code).toBe(ApiErrorCode.UNKNOWN_ERROR);
    expect((error as ApiError).message).toBe('No hay suficientes bolsas en la sede.');
  });

  it('NFR-UX-001 keeps a known code and uses the generic message when the detail is not text', async () => {
    const error = await failWith((request) =>
      request.flush({ code: 'INTERNAL_ERROR', detail: 42 }, { status: 500, statusText: 'Error' }),
    );

    expect((error as ApiError).code).toBe(ApiErrorCode.INTERNAL_ERROR);
    expect((error as ApiError).message).toBe(ApiError.unknown().message);
  });

  it('NFR-UX-001 uses the generic message for an unknown code without detail', async () => {
    const error = await failWith((request) =>
      request.flush(
        { code: 'STOCK_NOT_ENOUGH', status: 422 },
        { status: 422, statusText: 'Error' },
      ),
    );

    expect(error).toEqual(ApiError.unknown());
    expect((error as ApiError).code).toBe(ApiErrorCode.UNKNOWN_ERROR);
  });

  it.each([
    { description: 'a page of a proxy', body: '<html>Bad Gateway</html>' },
    { description: 'an empty body', body: null },
    { description: 'a body without code', body: { title: 'Error', status: 502 } },
    { description: 'a body whose code is not text', body: { code: 42, detail: 'Texto' } },
  ])('NFR-UX-001 uses the generic message for $description', async ({ body }) => {
    const error = await failWith((request) =>
      request.flush(body, { status: 502, statusText: 'Bad Gateway' }),
    );

    expect(error).toEqual(ApiError.unknown());
    expect((error as ApiError).code).toBe(ApiErrorCode.UNKNOWN_ERROR);
  });

  it('NFR-UX-001 lets a successful response through unchanged', async () => {
    const result = firstValueFrom(http.post(URL, {}));
    backend.expectOne(URL).flush({ id: 'OP-000001' });

    await expect(result).resolves.toEqual({ id: 'OP-000001' });
  });

  it('NFR-UX-001 passes on an error that does not come from HTTP', async () => {
    const original = new TypeError('Broken handler');

    const result = TestBed.runInInjectionContext(() =>
      firstValueFrom(apiErrorInterceptor(null as never, () => throwError(() => original))),
    );

    await expect(result).rejects.toBe(original);
  });
});
