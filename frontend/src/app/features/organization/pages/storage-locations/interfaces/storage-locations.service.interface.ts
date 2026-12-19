// FR-ORG-002: the contract of the storage locations of the active site. Use cases depend on it;
// only the configuration of the module knows its HTTP implementation (ADR-001, section 2). It also
// tells the active site of the tab, which the page follows, and reads again the sites that the
// user sees (ADR-011).

import { Observable } from 'rxjs';
import { IdempotencyKey } from '../../../../../shared/model/idempotency-key.model';
import { VisibleSite } from '../../../../../shared/model/visible-site.model';
import { InventoryUnit } from '../model/inventory-unit.model';
import { StorageLocation } from '../model/storage-location.model';

export abstract class StorageLocationsService {
  /** The storage locations of the active site, ordered by name by the backend. */
  abstract list(): Observable<readonly StorageLocation[]>;

  /** Creates a storage location in the active site with the key of the attempt. */
  abstract create(
    name: string,
    inventoryUnit: InventoryUnit,
    capacity: string,
    key: IdempotencyKey,
  ): Observable<StorageLocation>;

  /** Edits the name and the capacity of a storage location, sending the version that was read. */
  abstract update(
    storageLocationId: string,
    name: string,
    capacity: string,
    version: number,
  ): Observable<StorageLocation>;

  /** The active site of the tab now and after each change; null when the user sees no site. */
  abstract activeSiteChanges(): Observable<VisibleSite | null>;

  /** Reads the session again, so the sites that the user sees are the current ones. */
  abstract refreshVisibleSites(): Observable<void>;
}
