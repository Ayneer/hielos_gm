// NFR-UX-001: body of every error answer of the API, Problem Details (RFC 9457) with the extension
// code, the Problem schema of the OpenAPI contract in docs/openapi (ADR-005). Only the
// apiErrorInterceptor reads it; the screens get an ApiError instead.

/** Error body of the API, as the Problem schema describes it. */
export interface ApiErrorDto {
  type: string;
  title: string;
  status: number;
  detail: string;
  instance: string;
  code: string;
}
