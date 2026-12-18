import { provideHttpClient } from '@angular/common/http';
import { EnvironmentInjector, createEnvironmentInjector } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { SitesService } from '../pages/sites/interfaces/sites.service.interface';
import { SitesHttpService } from '../pages/sites/services/sites-http.service';
import { CreateSiteUseCase } from '../pages/sites/use-cases/create-site/create-site.use-case';
import { ListSitesUseCase } from '../pages/sites/use-cases/list-sites/list-sites.use-case';
import { RenameSiteUseCase } from '../pages/sites/use-cases/rename-site/rename-site.use-case';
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
  });
});
