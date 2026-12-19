// FR-ORG-002: the state of a storage location, as the API sends it (StorageLocationResponse.status).
// It is born ACTIVE; disabling it arrives with FR-ORG-001.

export enum StorageLocationStatus {
  ACTIVE = 'ACTIVE',
}
