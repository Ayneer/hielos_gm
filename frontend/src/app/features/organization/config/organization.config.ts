// FR-ORG-003: the providers of the organization module. This is the only place that knows the
// HTTP implementation of the sites contract (ADR-001, section 2). FR-ORG-002: and of the contract
// of the storage locations of the active site.

import { EnvironmentProviders, makeEnvironmentProviders } from '@angular/core';
import { SitesService } from '../pages/sites/interfaces/sites.service.interface';
import { SitesHttpService } from '../pages/sites/services/sites-http.service';
import { CreateSiteUseCase } from '../pages/sites/use-cases/create-site/create-site.use-case';
import { ListSitesUseCase } from '../pages/sites/use-cases/list-sites/list-sites.use-case';
import { RefreshVisibleSitesUseCase } from '../pages/sites/use-cases/refresh-visible-sites/refresh-visible-sites.use-case';
import { RenameSiteUseCase } from '../pages/sites/use-cases/rename-site/rename-site.use-case';
import { StorageLocationsService } from '../pages/storage-locations/interfaces/storage-locations.service.interface';
import { StorageLocationsHttpService } from '../pages/storage-locations/services/storage-locations-http.service';
import { CreateStorageLocationUseCase } from '../pages/storage-locations/use-cases/create-storage-location/create-storage-location.use-case';
import { FollowActiveSiteUseCase } from '../pages/storage-locations/use-cases/follow-active-site/follow-active-site.use-case';
import { ListStorageLocationsUseCase } from '../pages/storage-locations/use-cases/list-storage-locations/list-storage-locations.use-case';
import { UpdateStorageLocationUseCase } from '../pages/storage-locations/use-cases/update-storage-location/update-storage-location.use-case';

export function provideOrganizationFeature(): EnvironmentProviders {
  return makeEnvironmentProviders([
    { provide: SitesService, useClass: SitesHttpService },
    ListSitesUseCase,
    CreateSiteUseCase,
    RenameSiteUseCase,
    RefreshVisibleSitesUseCase,
    { provide: StorageLocationsService, useClass: StorageLocationsHttpService },
    FollowActiveSiteUseCase,
    ListStorageLocationsUseCase,
    CreateStorageLocationUseCase,
    UpdateStorageLocationUseCase,
  ]);
}
