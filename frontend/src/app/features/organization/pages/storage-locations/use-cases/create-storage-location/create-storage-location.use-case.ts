// FR-ORG-002: creates a storage location in the active site with the name without spaces at the
// ends, the unit kg (the only one of the business) and the capacity as the backend receives it. Each
// attempt carries an idempotency key from SaveAttempt (NFR-DATA-003): a retry of the same data
// after a failure keeps the key, so a request that reached the backend twice creates one storage
// location. While a creation is in progress, another one sends nothing and completes at once.

import { inject, Injectable } from '@angular/core';
import { EMPTY, Observable, tap } from 'rxjs';
import { SaveAttempt } from '../../../../../../shared/model/save-attempt.model';
import { StorageLocationsService } from '../../interfaces/storage-locations.service.interface';
import { InventoryUnit } from '../../model/inventory-unit.model';
import { StorageCapacity } from '../../model/storage-capacity.model';
import { StorageLocationName } from '../../model/storage-location-name.model';
import { StorageLocation } from '../../model/storage-location.model';

@Injectable()
export class CreateStorageLocationUseCase {
  private readonly storageLocationsService = inject(StorageLocationsService);
  private readonly attempt = new SaveAttempt<{ name: string; capacity: string }>();

  execute(name: string, typedCapacity: string): Observable<StorageLocation> {
    const capacity = StorageCapacity.toApi(typedCapacity);
    if (!StorageLocationName.isValid(name) || capacity === null) {
      throw new Error(
        'A storage location needs a name of 1 to 100 characters and a valid capacity.',
      );
    }
    const normalized = StorageLocationName.normalize(name);
    const key = this.attempt.start({ name: normalized, capacity });
    if (key === null) {
      return EMPTY;
    }
    return this.storageLocationsService.create(normalized, InventoryUnit.KG, capacity, key).pipe(
      tap({
        next: () => this.attempt.succeeded(),
        error: () => this.attempt.failed(),
        unsubscribe: () => this.attempt.failed(),
      }),
    );
  }
}
