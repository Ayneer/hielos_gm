// FR-ORG-002: edits the name and the capacity of a storage location of the active site, with the
// name without spaces at the ends, the capacity as the backend receives it and the version that
// was read, so the backend refuses the change if someone else changed it since then
// (CONCURRENT_MODIFICATION). The unit is not edited. PUT carries no idempotency key: sending the
// same data and version twice changes the storage location once.

import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { StorageLocationsService } from '../../interfaces/storage-locations.service.interface';
import { StorageCapacity } from '../../model/storage-capacity.model';
import { StorageLocationName } from '../../model/storage-location-name.model';
import { StorageLocation } from '../../model/storage-location.model';

@Injectable()
export class UpdateStorageLocationUseCase {
  private readonly storageLocationsService = inject(StorageLocationsService);

  execute(
    location: StorageLocation,
    name: string,
    typedCapacity: string,
  ): Observable<StorageLocation> {
    const capacity = StorageCapacity.toApi(typedCapacity);
    if (!StorageLocationName.isValid(name) || capacity === null) {
      throw new Error(
        'A storage location needs a name of 1 to 100 characters and a valid capacity.',
      );
    }
    return this.storageLocationsService.update(
      location.id,
      StorageLocationName.normalize(name),
      capacity,
      location.version,
    );
  }
}
