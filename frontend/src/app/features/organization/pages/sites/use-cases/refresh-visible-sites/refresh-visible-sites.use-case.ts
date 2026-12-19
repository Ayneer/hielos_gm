// FR-ORG-002: reads the session again after a site was created or renamed, so the selector of the
// active site shows the sites that the user sees now, without reloading the page (ADR-011).

import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { SitesService } from '../../interfaces/sites.service.interface';

@Injectable()
export class RefreshVisibleSitesUseCase {
  private readonly sitesService = inject(SitesService);

  execute(): Observable<void> {
    return this.sitesService.refreshVisibleSites();
  }
}
