import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of } from 'rxjs';
import { StorageLocationsService } from '../../interfaces/storage-locations.service.interface';
import { ListStorageLocationsUseCase } from './list-storage-locations.use-case';

// FR-ORG-002: the storage locations of the active site, in the order of the backend.
describe('FR-ORG-002 ListStorageLocationsUseCase', () => {
  it('FR-ORG-002 asks the service for the storage locations of the active site', async () => {
    const list = jest.fn().mockReturnValue(of([]));
    TestBed.configureTestingModule({
      providers: [
        ListStorageLocationsUseCase,
        { provide: StorageLocationsService, useValue: { list } },
      ],
    });

    expect(await firstValueFrom(TestBed.inject(ListStorageLocationsUseCase).execute())).toEqual([]);
    expect(list).toHaveBeenCalledTimes(1);
  });
});
