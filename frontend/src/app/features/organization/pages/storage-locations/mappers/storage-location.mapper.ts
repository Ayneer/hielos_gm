// FR-ORG-002: converts the storage locations of the API (StorageLocationResponse of OpenAPI) into
// the model of the page.

import { StorageLocationResponseDto } from '../interfaces/responses/storage-location-response.dto';
import { InventoryUnit } from '../model/inventory-unit.model';
import { StorageLocation } from '../model/storage-location.model';
import { StorageLocationStatus } from '../model/storage-location-status.model';

/** Conversion of the storage locations of the API. Abstract: it only has static members. */
export abstract class StorageLocationMapper {
  static toStorageLocation(dto: StorageLocationResponseDto): StorageLocation {
    return new StorageLocation(
      dto.id,
      dto.siteId,
      dto.name,
      InventoryUnit[dto.inventoryUnit],
      dto.capacity,
      StorageLocationStatus[dto.status],
      dto.version,
    );
  }
}
