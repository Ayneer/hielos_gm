/**
 * Body of PUT /storage-locations/{storageLocationId}: the StorageLocationUpdateRequest schema of
 * OpenAPI (FR-ORG-002). The unit is not edited.
 */
export interface StorageLocationUpdateRequestDto {
  name: string;
  /** Decimal string with a point (StorageCapacity of OpenAPI). */
  capacity: string;
  /** The version of the storage location that was read (StorageLocationResponse.version). */
  version: number;
}
