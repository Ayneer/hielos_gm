import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Component } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { organizationRoutes } from './organization.routes';
import { SitesPage } from './pages/sites/sites.page';
import { StorageLocationsPage } from './pages/storage-locations/storage-locations.page';

// FR-ORG-003: the page of the sites, with its title, opens only through the guard of the
// Administrator. Without a session in memory that guard sends the user back to the main screen;
// the Administrator opening the page is checked in app.spec.ts, which may simulate the session.
// FR-ORG-002: the page of the storage locations of the active site, the same way.

@Component({ template: 'Inicio' })
class HomeScreen {}

describe('FR-ORG-003 organization routes', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([
          { path: '', component: HomeScreen, pathMatch: 'full' },
          { path: '', children: organizationRoutes },
        ]),
      ],
    });
  });

  it('FR-ORG-003 declares the page of the sites with its title and one guard', () => {
    const page = organizationRoutes[0].children?.[0];

    expect(page?.path).toBe('sites');
    expect(page?.component).toBe(SitesPage);
    expect(page?.title).toBe('Sedes');
    expect(page?.canActivate).toHaveLength(1);
  });

  it('FR-ORG-003 sends a user without the role back to the main screen', async () => {
    const harness = await RouterTestingHarness.create('/sites');

    expect(harness.routeNativeElement?.textContent).toBe('Inicio');
  });

  it('FR-ORG-002 declares the page of the storage locations with its title and one guard', () => {
    const page = organizationRoutes[0].children?.[1];

    expect(page?.path).toBe('storage-locations');
    expect(page?.component).toBe(StorageLocationsPage);
    expect(page?.title).toBe('Almacenamientos');
    expect(page?.canActivate).toHaveLength(1);
  });

  it('FR-ORG-002 sends a user without the role back to the main screen', async () => {
    const harness = await RouterTestingHarness.create('/storage-locations');

    expect(harness.routeNativeElement?.textContent).toBe('Inicio');
  });
});
