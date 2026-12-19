// NFR-UX-001: stable codes of a failed request (ADR-005). The first seventeen are the ErrorCode schema of
// the OpenAPI contract, in the same order; NETWORK_ERROR and UNKNOWN_ERROR only exist in the
// frontend, for a request without answer or with an answer it cannot read. Screens use the code
// to decide what to do, never to choose the text: the text is the detail of the backend.

/** Code of a failed request, as the backend sends it in the code field of Problem Details. */
export enum ApiErrorCode {
  INVALID_REQUEST = 'INVALID_REQUEST',
  RESOURCE_NOT_FOUND = 'RESOURCE_NOT_FOUND',
  IDEMPOTENCY_KEY_REUSED = 'IDEMPOTENCY_KEY_REUSED',
  CONCURRENT_MODIFICATION = 'CONCURRENT_MODIFICATION',
  PASSWORD_LINK_INVALID = 'PASSWORD_LINK_INVALID',
  PASSWORD_LINK_EXPIRED = 'PASSWORD_LINK_EXPIRED',
  PASSWORD_TOO_WEAK = 'PASSWORD_TOO_WEAK',
  INVALID_CREDENTIALS = 'INVALID_CREDENTIALS',
  SESSION_INVALID = 'SESSION_INVALID',
  ACCESS_DENIED = 'ACCESS_DENIED',
  SITE_NAME_INVALID = 'SITE_NAME_INVALID',
  SITE_NAME_TAKEN = 'SITE_NAME_TAKEN',
  ACTIVE_SITE_REQUIRED = 'ACTIVE_SITE_REQUIRED',
  STORAGE_LOCATION_NAME_INVALID = 'STORAGE_LOCATION_NAME_INVALID',
  STORAGE_CAPACITY_INVALID = 'STORAGE_CAPACITY_INVALID',
  STORAGE_UNIT_INVALID = 'STORAGE_UNIT_INVALID',
  INTERNAL_ERROR = 'INTERNAL_ERROR',
  NETWORK_ERROR = 'NETWORK_ERROR',
  UNKNOWN_ERROR = 'UNKNOWN_ERROR',
}
