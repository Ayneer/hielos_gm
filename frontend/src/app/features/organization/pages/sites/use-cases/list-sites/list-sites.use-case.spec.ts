import { TestBed } from '@angular/core/testing';
import { firstValueFrom, of } from 'rxjs';
import { SitesService } from '../../interfaces/sites.service.interface';
import { Site } from '../../model/site.model';
import { SiteStatus } from '../../model/site-status.model';
import { ListSitesUseCase } from './list-sites.use-case';

// FR-ORG-003: the sites of the organization, as the backend orders them (by name).
describe('FR-ORG-003 ListSitesUseCase', () => {
  it('FR-ORG-003 lists the sites through the contract of the service', async () => {
    const sites = [new Site('s-1', 'Sede principal', SiteStatus.ACTIVE, 0)];
    const list = jest.fn().mockReturnValue(of(sites));
    TestBed.configureTestingModule({
      providers: [{ provide: SitesService, useValue: { list } }, ListSitesUseCase],
    });

    expect(await firstValueFrom(TestBed.inject(ListSitesUseCase).execute())).toBe(sites);
    expect(list).toHaveBeenCalledTimes(1);
  });
});
