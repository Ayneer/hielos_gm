// FR-ACC-002: values that change by environment (dev, qa, pdn, like the profiles of the backend,
// ADR-006), such as the business name that the screens show. Each environment has its own file in
// environments/; angular.json replaces environment.ts with the one of qa or pdn when building.

import { InjectionToken } from '@angular/core';
import { environment } from './environments/environment';

export interface AppEnvironment {
  /** Environment the build is for. */
  readonly name: 'dev' | 'qa' | 'pdn';
  /** Name of the business that screens, headers and the browser tab show. */
  readonly businessName: string;
}

export const APP_ENVIRONMENT = new InjectionToken<AppEnvironment>('APP_ENVIRONMENT', {
  providedIn: 'root',
  factory: () => environment,
});
