// ADR-010: every successful answer of the API with a body comes inside the envelope data: an object
// for a resource, an array for a collection. Errors are Problem Details without the envelope, and
// answers without a body (202, 204) have none. The services unwrap data here, in one place, before
// their mappers; meta, for paging, arrives with the first paged list.

import { map, OperatorFunction } from 'rxjs';

/** Envelope of a successful answer of the API, as the OpenAPI contract describes it. */
export interface ApiResponse<T> {
  data: T;
}

/** Takes the resource or the collection out of the envelope of the answer. */
export function unwrapData<T>(): OperatorFunction<ApiResponse<T>, T> {
  return map((response) => response.data);
}
