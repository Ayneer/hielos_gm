// NFR-DATA-003: puts the idempotency key of a request in the Idempotency-Key header, the
// IdempotencyKey parameter of the OpenAPI contract in docs/openapi. The HTTP service of a feature
// passes the key that its use case got from SaveAttempt with withIdempotencyKey(key); requests
// without a key go out unchanged. There is no automatic retry: after a network failure the
// screen shows the error and the user decides to save again, with the same key.

import { HttpContext, HttpContextToken, HttpInterceptorFn } from '@angular/common/http';
import { IdempotencyKey } from '../../shared/model/idempotency-key.model';

export const IDEMPOTENCY_KEY_HEADER = 'Idempotency-Key';

export const IDEMPOTENCY_KEY = new HttpContextToken<IdempotencyKey | null>(() => null);

/** The request context that carries this key, keeping the other values of the given context. */
export function withIdempotencyKey(key: IdempotencyKey, context = new HttpContext()): HttpContext {
  return context.set(IDEMPOTENCY_KEY, key);
}

export const idempotencyInterceptor: HttpInterceptorFn = (request, next) => {
  const key = request.context.get(IDEMPOTENCY_KEY);
  if (key === null) {
    return next(request);
  }
  return next(request.clone({ setHeaders: { [IDEMPOTENCY_KEY_HEADER]: key.value } }));
};
