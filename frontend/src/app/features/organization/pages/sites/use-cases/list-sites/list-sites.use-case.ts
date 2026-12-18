// FR-ORG-003: the sites of the organization, ordered by name by the backend. Only the
// Administrator may read them; anyone else gets 403 ACCESS_DENIED.

import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { SitesService } from '../../interfaces/sites.service.interface';
import { Site } from '../../model/site.model';

@Injectable()
export class ListSitesUseCase {
  private readonly sitesService = inject(SitesService);

  execute(): Observable<readonly Site[]> {
    return this.sitesService.list();
  }
}
