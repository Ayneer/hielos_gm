import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of } from 'rxjs';
import { SitesService } from '../../interfaces/sites.service.interface';
import { RefreshVisibleSitesUseCase } from './refresh-visible-sites.use-case';

// FR-ORG-002: after a site is created or renamed, the session is read again, so the selector of
// the active site shows the sites that the user sees now (ADR-011).
describe('FR-ORG-002 RefreshVisibleSitesUseCase', () => {
  it('FR-ORG-002 asks the service to read the sites of the session again', async () => {
    const refreshVisibleSites = jest.fn().mockReturnValue(of(undefined));
    TestBed.configureTestingModule({
      providers: [
        RefreshVisibleSitesUseCase,
        { provide: SitesService, useValue: { refreshVisibleSites } },
      ],
    });

    await firstValueFrom(TestBed.inject(RefreshVisibleSitesUseCase).execute(), {
      defaultValue: undefined,
    });

    expect(refreshVisibleSites).toHaveBeenCalledTimes(1);
  });
});
