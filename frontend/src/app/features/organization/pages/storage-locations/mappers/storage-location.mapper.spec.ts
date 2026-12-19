import { InventoryUnit } from '../model/inventory-unit.model';
import { StorageLocation } from '../model/storage-location.model';
import { StorageLocationStatus } from '../model/storage-location-status.model';
import { StorageLocationMapper } from './storage-location.mapper';

// FR-ORG-002: the storage locations of the API (StorageLocationResponse of OpenAPI) become the
// model of the page.
describe('FR-ORG-002 StorageLocationMapper', () => {
  it('FR-ORG-002 converts a storage location of the API', () => {
    const location = StorageLocationMapper.toStorageLocation({
      id: 'l-1',
      siteId: 's-1',
      name: 'Congelador 1',
      inventoryUnit: 'KG',
      capacity: '204.500',
      status: 'ACTIVE',
      version: 3,
    });

    expect(location).toEqual(
      new StorageLocation(
        'l-1',
        's-1',
        'Congelador 1',
        InventoryUnit.KG,
        '204.500',
        StorageLocationStatus.ACTIVE,
        3,
      ),
    );
  });
});
