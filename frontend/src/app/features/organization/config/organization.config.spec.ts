import { provideHttpClient } from '@angular/common/http';
import { EnvironmentInjector, createEnvironmentInjector } from '@angular/core';
import { TestBed } from '@angular/core/testing';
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
import { provideOrganizationFeature } from './organization.config';

describe('FR-ORG-003 provideOrganizationFeature', () => {
  it('FR-ORG-003 binds the sites contract to its HTTP service and provides the use cases', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient()] });
    const injector = createEnvironmentInjector(
      [provideOrganizationFeature()],
      TestBed.inject(EnvironmentInjector),
    );

    expect(injector.get(SitesService)).toBeInstanceOf(SitesHttpService);
    expect(injector.get(ListSitesUseCase)).toBeInstanceOf(ListSitesUseCase);
    expect(injector.get(CreateSiteUseCase)).toBeInstanceOf(CreateSiteUseCase);
    expect(injector.get(RenameSiteUseCase)).toBeInstanceOf(RenameSiteUseCase);
    expect(injector.get(RefreshVisibleSitesUseCase)).toBeInstanceOf(RefreshVisibleSitesUseCase);
  });

  it('FR-ORG-002 binds the storage locations contract to its HTTP service and provides the use cases', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient()] });
    const injector = createEnvironmentInjector(
      [provideOrganizationFeature()],
      TestBed.inject(EnvironmentInjector),
    );

    expect(injector.get(StorageLocationsService)).toBeInstanceOf(StorageLocationsHttpService);
    expect(injector.get(FollowActiveSiteUseCase)).toBeInstanceOf(FollowActiveSiteUseCase);
    expect(injector.get(ListStorageLocationsUseCase)).toBeInstanceOf(ListStorageLocationsUseCase);
    expect(injector.get(CreateStorageLocationUseCase)).toBeInstanceOf(CreateStorageLocationUseCase);
    expect(injector.get(UpdateStorageLocationUseCase)).toBeInstanceOf(UpdateStorageLocationUseCase);
  });
});
