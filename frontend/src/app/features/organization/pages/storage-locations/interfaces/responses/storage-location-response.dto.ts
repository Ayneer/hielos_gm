/**
 * A storage location inside data of GET and POST /storage-locations and of
 * GET and PUT /storage-locations/{storageLocationId}: StorageLocationResponse of OpenAPI
 * (FR-ORG-002, ADR-010).
 */
export interface StorageLocationResponseDto {
  id: string;
  /** Always the active site of the request. */
  siteId: string;
  name: string;
  inventoryUnit: 'KG';
  /** Decimal string with a point and 3 decimals (StorageCapacity of OpenAPI). */
  capacity: string;
  status: 'ACTIVE';
  version: number;
}
