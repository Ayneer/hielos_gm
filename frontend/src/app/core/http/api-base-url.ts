// ADR-001, section 3: every endpoint lives under /api/v1, in the same origin as the application.
// Services join their path to this value; a test or another environment can provide another one.

import { InjectionToken } from '@angular/core';

export const API_BASE_URL = new InjectionToken<string>('API_BASE_URL', {
  providedIn: 'root',
  factory: () => '/api/v1',
});
