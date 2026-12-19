import { InventoryUnit } from './inventory-unit.model';
import { StorageLocation } from './storage-location.model';
import { StorageLocationStatus } from './storage-location-status.model';

// FR-ORG-002: a storage location of the active site as the page shows it, with the version that was
// read for the optimistic lock (ADR-001, section 4).
describe('FR-ORG-002 StorageLocation', () => {
  it('FR-ORG-002 keeps the data of the backend', () => {
    const location = new StorageLocation(
      'l-1',
      's-1',
      'Congelador 1',
      InventoryUnit.KG,
      '1500.250',
      StorageLocationStatus.ACTIVE,
      2,
    );

    expect(location.id).toBe('l-1');
    expect(location.siteId).toBe('s-1');
    expect(location.name).toBe('Congelador 1');
    expect(location.inventoryUnit).toBe(InventoryUnit.KG);
    expect(location.capacity).toBe('1500.250');
    expect(location.status).toBe(StorageLocationStatus.ACTIVE);
    expect(location.version).toBe(2);
  });

  it('FR-ORG-002 has only the unit kg and the state ACTIVE for now', () => {
    expect(Object.values(InventoryUnit)).toEqual(['KG']);
    expect(Object.values(StorageLocationStatus)).toEqual(['ACTIVE']);
  });
});
