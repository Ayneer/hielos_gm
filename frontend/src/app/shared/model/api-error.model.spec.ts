import { ApiErrorCode } from './api-error-code.model';
import { ApiError } from './api-error.model';

// NFR-UX-001: the screens show the Spanish detail of the backend and keep its code to decide what
// to do; the frontend only writes its own text when there is no usable answer (ADR-005).

// Spanish sentences: a capital letter, Spanish letters and punctuation, and a final period.
const UPPER = 'A-ZÁÉÍÓÚÑ';
const LOWER = 'a-záéíóúñü0-9 ,;:¿?¡!()-';
const SPANISH_TEXT = new RegExp(`^[${UPPER}][${LOWER}]*(?:\\. [${UPPER}][${LOWER}]*)*\\.$`);

const BACKEND_CODES = [
  ApiErrorCode.INVALID_REQUEST,
  ApiErrorCode.RESOURCE_NOT_FOUND,
  ApiErrorCode.IDEMPOTENCY_KEY_REUSED,
  ApiErrorCode.CONCURRENT_MODIFICATION,
  ApiErrorCode.INTERNAL_ERROR,
];

describe('NFR-UX-001 API errors show the Spanish detail of the backend', () => {
  it.each(BACKEND_CODES)('NFR-UX-001 keeps the code %s and shows its detail', (code) => {
    const error = ApiError.fromProblem(code, 'Otra persona cambió este registro.');

    expect(error.code).toBe(code);
    expect(error.message).toBe('Otra persona cambió este registro.');
  });

  it('NFR-UX-001 trims the spaces around the detail', () => {
    expect(ApiError.fromProblem('INVALID_REQUEST', '  Revisa la información.  ').message).toBe(
      'Revisa la información.',
    );
  });

  it.each([undefined, '', '   '])(
    'NFR-UX-001 keeps a known code and uses the generic message for the detail %p',
    (detail) => {
      const error = ApiError.fromProblem('CONCURRENT_MODIFICATION', detail);

      expect(error.code).toBe(ApiErrorCode.CONCURRENT_MODIFICATION);
      expect(error.message).toBe(ApiError.unknown().message);
    },
  );

  it('NFR-UX-001 shows the detail of a code that the frontend does not know as UNKNOWN_ERROR', () => {
    const error = ApiError.fromProblem('STOCK_NOT_ENOUGH', 'No hay suficientes bolsas en la sede.');

    expect(error.code).toBe(ApiErrorCode.UNKNOWN_ERROR);
    expect(error.message).toBe('No hay suficientes bolsas en la sede.');
  });

  it.each([undefined, '', '   '])(
    'NFR-UX-001 uses the generic message for an unknown code with the detail %p',
    (detail) => {
      const error = ApiError.fromProblem('STOCK_NOT_ENOUGH', detail);

      expect(error.code).toBe(ApiErrorCode.UNKNOWN_ERROR);
      expect(error.message).toBe(ApiError.unknown().message);
    },
  );

  it.each([ApiErrorCode.NETWORK_ERROR, ApiErrorCode.UNKNOWN_ERROR])(
    'NFR-UX-001 does not accept the frontend code %s from the backend',
    (code) => {
      expect(ApiError.fromProblem(code, 'Texto del servidor.').code).toBe(
        ApiErrorCode.UNKNOWN_ERROR,
      );
    },
  );
});

describe('NFR-UX-001 API errors without a usable answer have their own Spanish text', () => {
  it('NFR-UX-001 does not present a request without connection as saved', () => {
    const error = ApiError.network();

    expect(error.code).toBe(ApiErrorCode.NETWORK_ERROR);
    expect(error.message).toMatch(SPANISH_TEXT);
    expect(error.message).toContain('No hay conexión');
    expect(error.message).toContain('No se pudo confirmar');
  });

  it('NFR-UX-001 asks to try again for an answer it cannot read', () => {
    const error = ApiError.unknown();

    expect(error.code).toBe(ApiErrorCode.UNKNOWN_ERROR);
    expect(error.message).toMatch(SPANISH_TEXT);
    expect(error.message).toContain('Intenta de nuevo');
  });

  it('NFR-UX-001 never shows a code in its own texts', () => {
    for (const error of [ApiError.network(), ApiError.unknown()]) {
      expect(error.message).not.toMatch(/[A-Z]+_[A-Z]+/);
    }
  });

  it('NFR-UX-001 is an Error that the screens can catch by its type', () => {
    const error = ApiError.network();

    expect(error).toBeInstanceOf(Error);
    expect(error).toBeInstanceOf(ApiError);
    expect(error.name).toBe('ApiError');
  });
});
