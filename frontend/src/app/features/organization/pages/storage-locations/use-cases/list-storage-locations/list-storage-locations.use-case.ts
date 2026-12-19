// FR-ORG-002: the storage locations of the active site, ordered by name by the backend. Today only
// the Administrator may read them; anyone else gets 403 ACCESS_DENIED until FR-ACC-007.

import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { StorageLocationsService } from '../../interfaces/storage-locations.service.interface';
import { StorageLocation } from '../../model/storage-location.model';

@Injectable()
export class ListStorageLocationsUseCase {
  private readonly storageLocationsService = inject(StorageLocationsService);

  execute(): Observable<readonly StorageLocation[]> {
    return this.storageLocationsService.list();
  }
}
