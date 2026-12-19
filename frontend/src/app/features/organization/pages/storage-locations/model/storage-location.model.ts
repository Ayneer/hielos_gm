// FR-ORG-002: a storage location of the active site as the page shows it. The capacity is the
// decimal string of the backend, in its unit; the version is the one that was read, and editing
// sends it back so the backend refuses the change if someone else changed the storage location
// since then (optimistic lock, ADR-001, section 4).

import { InventoryUnit } from './inventory-unit.model';
import { StorageLocationStatus } from './storage-location-status.model';

export class StorageLocation {
  constructor(
    readonly id: string,
    readonly siteId: string,
    readonly name: string,
    readonly inventoryUnit: InventoryUnit,
    /** Decimal string of the backend, with a point ("1500.250"). */
    readonly capacity: string,
    readonly status: StorageLocationStatus,
    readonly version: number,
  ) {}
}
