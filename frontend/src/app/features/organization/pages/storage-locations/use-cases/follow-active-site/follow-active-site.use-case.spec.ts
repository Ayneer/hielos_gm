import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of } from 'rxjs';
import { VisibleSite } from '../../../../../../shared/model/visible-site.model';
import { StorageLocationsService } from '../../interfaces/storage-locations.service.interface';
import { FollowActiveSiteUseCase } from './follow-active-site.use-case';

// FR-ORG-002: the page follows the active site of the tab, and reads the session again when the
// backend no longer finds the site, so the selector shows the sites that the user sees now.
describe('FR-ORG-002 FollowActiveSiteUseCase', () => {
  const north = new VisibleSite('s-1', 'Sede norte');
  let activeSiteChanges: jest.Mock;
  let refreshVisibleSites: jest.Mock;
  let useCase: FollowActiveSiteUseCase;

  beforeEach(() => {
    activeSiteChanges = jest.fn().mockReturnValue(of(north));
    refreshVisibleSites = jest.fn().mockReturnValue(of(undefined));
    TestBed.configureTestingModule({
      providers: [
        FollowActiveSiteUseCase,
        {
          provide: StorageLocationsService,
          useValue: { activeSiteChanges, refreshVisibleSites },
        },
      ],
    });
    useCase = TestBed.inject(FollowActiveSiteUseCase);
  });

  it('FR-ORG-002 tells the active site and each change', async () => {
    expect(await firstValueFrom(useCase.execute())).toBe(north);
  });

  it('FR-ORG-002 reads again the sites that the user sees', async () => {
    await firstValueFrom(useCase.refresh(), { defaultValue: undefined });

    expect(refreshVisibleSites).toHaveBeenCalledTimes(1);
  });
});
