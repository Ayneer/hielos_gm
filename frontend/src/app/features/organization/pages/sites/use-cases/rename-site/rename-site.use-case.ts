// FR-ORG-003: renames a site with the name without spaces at the ends and the version that was
// read, so the backend refuses the change if someone else changed the site since then
// (CONCURRENT_MODIFICATION). PUT /sites/{siteId} carries no idempotency key: sending the same
// name and version twice changes the site once, and the second answer is a conflict.

import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { SitesService } from '../../interfaces/sites.service.interface';
import { SiteName } from '../../model/site-name.model';
import { Site } from '../../model/site.model';

@Injectable()
export class RenameSiteUseCase {
  private readonly sitesService = inject(SitesService);

  execute(site: Site, name: string): Observable<Site> {
    if (!SiteName.isValid(name)) {
      throw new Error('The name of a site has from 1 to 100 characters.');
    }
    return this.sitesService.rename(site.id, SiteName.normalize(name), site.version);
  }
}
