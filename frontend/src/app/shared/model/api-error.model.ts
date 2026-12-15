// NFR-UX-001: a failed request as the screens see it: a stable code to decide what to do and a
// message in Spanish to show, never an HTTP status or a technical identifier (ADR-005). The
// message is the detail of the backend; the frontend only writes its own text when there is no
// usable answer: no connection, an answer that is not Problem Details, or an empty detail.

import { ApiErrorCode } from './api-error-code.model';

/** A failed request, with its code and the message in Spanish that the screen shows. */
export class ApiError extends Error {
  private static readonly NETWORK_MESSAGE =
    'No hay conexión con el servidor. No se pudo confirmar el guardado; revisa tu conexión e intenta de nuevo.';

  private static readonly UNKNOWN_MESSAGE =
    'No pudimos completar la operación. Intenta de nuevo y, si continúa, avisa al administrador.';

  /** Codes that only the frontend gives; an answer of the backend never brings them. */
  private static readonly CLIENT_CODES: readonly string[] = [
    ApiErrorCode.NETWORK_ERROR,
    ApiErrorCode.UNKNOWN_ERROR,
  ];

  private constructor(
    readonly code: ApiErrorCode,
    message: string,
  ) {
    super(message);
    this.name = 'ApiError';
  }

  /**
   * The error of a Problem Details answer: its code, or UNKNOWN_ERROR for a code the frontend
   * does not know yet, and the Spanish detail of the backend, or the generic text if it is empty.
   */
  static fromProblem(code: string, detail?: string): ApiError {
    const text = detail?.trim();
    return new ApiError(
      ApiError.isBackendCode(code) ? code : ApiErrorCode.UNKNOWN_ERROR,
      text ? text : ApiError.UNKNOWN_MESSAGE,
    );
  }

  /** A request without answer: it cannot be presented as saved. */
  static network(): ApiError {
    return new ApiError(ApiErrorCode.NETWORK_ERROR, ApiError.NETWORK_MESSAGE);
  }

  /** An answer that is not Problem Details, for example the page of a proxy. */
  static unknown(): ApiError {
    return new ApiError(ApiErrorCode.UNKNOWN_ERROR, ApiError.UNKNOWN_MESSAGE);
  }

  private static isBackendCode(code: string): code is ApiErrorCode {
    return (
      (Object.values(ApiErrorCode) as string[]).includes(code) &&
      !ApiError.CLIENT_CODES.includes(code)
    );
  }
}
