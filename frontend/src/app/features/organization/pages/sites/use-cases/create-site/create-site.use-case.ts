// FR-ORG-003: creates a site with the name without spaces at the ends. Each attempt carries an
// idempotency key from SaveAttempt (NFR-DATA-003): a retry of the same name after a failure keeps
// the key, so a request that reached the backend twice creates one site. While a creation is in
// progress, another one sends nothing and completes at once.

import { inject, Injectable } from '@angular/core';
import { EMPTY, Observable, tap } from 'rxjs';
import { SaveAttempt } from '../../../../../../shared/model/save-attempt.model';
import { SitesService } from '../../interfaces/sites.service.interface';
import { SiteName } from '../../model/site-name.model';
import { Site } from '../../model/site.model';

@Injectable()
export class CreateSiteUseCase {
  private readonly sitesService = inject(SitesService);
  private readonly attempt = new SaveAttempt<string>();

  execute(name: string): Observable<Site> {
    if (!SiteName.isValid(name)) {
      throw new Error('The name of a site has from 1 to 100 characters.');
    }
    const normalized = SiteName.normalize(name);
    const key = this.attempt.start(normalized);
    if (key === null) {
      return EMPTY;
    }
    return this.sitesService.create(normalized, key).pipe(
      tap({
        next: () => this.attempt.succeeded(),
        error: () => this.attempt.failed(),
        unsubscribe: () => this.attempt.failed(),
      }),
    );
  }
}
