import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of } from 'rxjs';
import { StorageLocationsService } from '../../interfaces/storage-locations.service.interface';
import { InventoryUnit } from '../../model/inventory-unit.model';
import { StorageLocation } from '../../model/storage-location.model';
import { StorageLocationStatus } from '../../model/storage-location-status.model';
import { UpdateStorageLocationUseCase } from './update-storage-location.use-case';

// FR-ORG-002: edits the name and the capacity of a storage location of the active site with the
// version that was read, so the backend refuses the change if someone else changed it since then
// (CONCURRENT_MODIFICATION). The unit is not edited.

const location = new StorageLocation(
  'l-1',
  's-1',
  'Congelador 1',
  InventoryUnit.KG,
  '204.500',
  StorageLocationStatus.ACTIVE,
  4,
);

describe('FR-ORG-002 UpdateStorageLocationUseCase', () => {
  let update: jest.Mock;
  let useCase: UpdateStorageLocationUseCase;

  beforeEach(() => {
    update = jest.fn().mockReturnValue(of(location));
    TestBed.configureTestingModule({
      providers: [
        UpdateStorageLocationUseCase,
        { provide: StorageLocationsService, useValue: { update } },
      ],
    });
    useCase = TestBed.inject(UpdateStorageLocationUseCase);
  });

  it('FR-ORG-002 sends the normalized name, the capacity of the backend and the version read', async () => {
    expect(await firstValueFrom(useCase.execute(location, ' Congelador A ', '1.300,5'))).toBe(
      location,
    );

    expect(update).toHaveBeenCalledWith('l-1', 'Congelador A', '1300.5', 4);
  });

  it.each([
    ['a name that is too long', 'a'.repeat(101), '300'],
    ['a capacity that is not valid', 'Congelador 1', '1,2345'],
  ])('FR-ORG-002 refuses %s, which the page never sends', (...[, name, capacity]) => {
    expect(() => useCase.execute(location, name, capacity)).toThrow();
    expect(update).not.toHaveBeenCalled();
  });
});
