// NFR-UX-001: turns every failed request into an ApiError, so that use cases and presenters only
// see a stable code and its Spanish message (ADR-005). An answer without status is a network
// error; Problem Details bring their code and the Spanish detail of the backend; any other answer
// is an unknown error. Errors that do not come from HTTP pass unchanged.

import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';
import { ApiErrorDto } from '../../shared/interfaces/api-error.dto';
import { ApiError } from '../../shared/model/api-error.model';

function isProblem(body: unknown): body is Pick<ApiErrorDto, 'code'> & Partial<ApiErrorDto> {
  return (
    typeof body === 'object' &&
    body !== null &&
    typeof (body as { code?: unknown }).code === 'string'
  );
}

function toApiError(response: HttpErrorResponse): ApiError {
  if (response.status === 0) {
    return ApiError.network();
  }
  const body: unknown = response.error;
  if (isProblem(body)) {
    return ApiError.fromProblem(
      body.code,
      typeof body.detail === 'string' ? body.detail : undefined,
    );
  }
  return ApiError.unknown();
}

export const apiErrorInterceptor: HttpInterceptorFn = (request, next) =>
  next(request).pipe(
    catchError((error: unknown) =>
      throwError(() => (error instanceof HttpErrorResponse ? toApiError(error) : error)),
    ),
  );
