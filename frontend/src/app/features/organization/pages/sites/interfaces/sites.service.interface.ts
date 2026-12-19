// FR-ORG-003: the contract of the sites. Use cases depend on it; only the configuration of the
// module knows its HTTP implementation (ADR-001, section 2).

import { Observable } from 'rxjs';
import { IdempotencyKey } from '../../../../../shared/model/idempotency-key.model';
import { Site } from '../model/site.model';

export abstract class SitesService {
  /** The sites of the organization, ordered by name by the backend. */
  abstract list(): Observable<readonly Site[]>;

  /** Creates a site with the name already without spaces at the ends and the key of the attempt. */
  abstract create(name: string, key: IdempotencyKey): Observable<Site>;

  /** Renames a site, sending the version that was read. */
  abstract rename(siteId: string, name: string, version: number): Observable<Site>;

  /** Reads the session again, so the selector of the active site has the current sites (FR-ORG-002). */
  abstract refreshVisibleSites(): Observable<void>;
}
