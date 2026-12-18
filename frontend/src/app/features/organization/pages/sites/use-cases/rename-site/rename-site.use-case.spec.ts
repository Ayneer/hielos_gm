import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of } from 'rxjs';
import { SitesService } from '../../interfaces/sites.service.interface';
import { Site } from '../../model/site.model';
import { SiteStatus } from '../../model/site-status.model';
import { RenameSiteUseCase } from './rename-site.use-case';

// FR-ORG-003: renames a site with the version that was read, so the backend refuses the change
// if someone else changed the site since then (CONCURRENT_MODIFICATION).

const site = new Site('s-1', 'Sede principal', SiteStatus.ACTIVE, 3);
const renamed = new Site('s-1', 'Sede centro', SiteStatus.ACTIVE, 4);

describe('FR-ORG-003 RenameSiteUseCase', () => {
  let rename: jest.Mock;
  let useCase: RenameSiteUseCase;

  beforeEach(() => {
    rename = jest.fn().mockReturnValue(of(renamed));
    TestBed.configureTestingModule({
      providers: [{ provide: SitesService, useValue: { rename } }, RenameSiteUseCase],
    });
    useCase = TestBed.inject(RenameSiteUseCase);
  });

  it('FR-ORG-003 renames the site with the new name without spaces and the version read', async () => {
    expect(await firstValueFrom(useCase.execute(site, ' Sede centro  '))).toBe(renamed);
    expect(rename).toHaveBeenCalledWith('s-1', 'Sede centro', 3);
  });

  it.each([
    ['an empty name', ''],
    ['a name of 101 characters', 'b'.repeat(101)],
  ])('FR-ORG-003 refuses %s before calling the backend', (...[, name]) => {
    expect(() => useCase.execute(site, name)).toThrow(
      'The name of a site has from 1 to 100 characters.',
    );
    expect(rename).not.toHaveBeenCalled();
  });
});
