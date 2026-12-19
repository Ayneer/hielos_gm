import { ApiErrorCode } from './api-error-code.model';

// NFR-UX-001: each code is sent and read as the same text, so the enum value is its own name.

describe('NFR-UX-001 API error codes', () => {
  it('NFR-UX-001 lists the backend codes and then the frontend codes, once each', () => {
    expect(Object.values(ApiErrorCode)).toEqual([
      'INVALID_REQUEST',
      'RESOURCE_NOT_FOUND',
      'IDEMPOTENCY_KEY_REUSED',
      'CONCURRENT_MODIFICATION',
      'PASSWORD_LINK_INVALID',
      'PASSWORD_LINK_EXPIRED',
      'PASSWORD_TOO_WEAK',
      'INVALID_CREDENTIALS',
      'SESSION_INVALID',
      'ACCESS_DENIED',
      'SITE_NAME_INVALID',
      'SITE_NAME_TAKEN',
      'ACTIVE_SITE_REQUIRED',
      'STORAGE_LOCATION_NAME_INVALID',
      'STORAGE_CAPACITY_INVALID',
      'STORAGE_UNIT_INVALID',
      'MEASUREMENT_UNIT_NAME_INVALID',
      'MEASUREMENT_UNIT_SYMBOL_INVALID',
      'MEASUREMENT_UNIT_NAME_TAKEN',
      'MEASUREMENT_UNIT_SYMBOL_TAKEN',
      'MEASUREMENT_UNIT_IN_USE',
      'INTERNAL_ERROR',
      'NETWORK_ERROR',
      'UNKNOWN_ERROR',
    ]);
  });

  it('NFR-UX-001 uses the name of each code as its value', () => {
    for (const [name, value] of Object.entries(ApiErrorCode)) {
      expect(value).toBe(name);
    }
  });
});
