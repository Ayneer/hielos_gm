// FR-ORG-002: the active site of the tab, which the page of a site follows: each change shows the
// data of the new site (ADR-011). When the backend no longer finds the active site, refresh()
// reads the session again, so the selector keeps only the sites that the user sees now.

import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { VisibleSite } from '../../../../../../shared/model/visible-site.model';
import { StorageLocationsService } from '../../interfaces/storage-locations.service.interface';

@Injectable()
export class FollowActiveSiteUseCase {
  private readonly storageLocationsService = inject(StorageLocationsService);

  /** The active site now and after each change; null when the user sees no site. */
  execute(): Observable<VisibleSite | null> {
    return this.storageLocationsService.activeSiteChanges();
  }

  /** Reads again the sites that the user sees. */
  refresh(): Observable<void> {
    return this.storageLocationsService.refreshVisibleSites();
  }
}
