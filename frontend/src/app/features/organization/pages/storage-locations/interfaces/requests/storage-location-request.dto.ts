/** Body of POST /storage-locations: the StorageLocationRequest schema of OpenAPI (FR-ORG-002). */
export interface StorageLocationRequestDto {
  name: string;
  inventoryUnit: 'KG';
  /** Decimal string with a point (StorageCapacity of OpenAPI). */
  capacity: string;
}
