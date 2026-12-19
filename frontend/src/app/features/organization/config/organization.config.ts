// FR-ORG-003: the providers of the organization module. This is the only place that knows the
// HTTP implementation of the sites contract (ADR-001, section 2).

import { EnvironmentProviders, makeEnvironmentProviders } from '@angular/core';
import { SitesService } from '../pages/sites/interfaces/sites.service.interface';
import { SitesHttpService } from '../pages/sites/services/sites-http.service';
import { CreateSiteUseCase } from '../pages/sites/use-cases/create-site/create-site.use-case';
import { ListSitesUseCase } from '../pages/sites/use-cases/list-sites/list-sites.use-case';
import { RenameSiteUseCase } from '../pages/sites/use-cases/rename-site/rename-site.use-case';

export function provideOrganizationFeature(): EnvironmentProviders {
  return makeEnvironmentProviders([
    { provide: SitesService, useClass: SitesHttpService },
    ListSitesUseCase,
    CreateSiteUseCase,
    RenameSiteUseCase,
  ]);
}
