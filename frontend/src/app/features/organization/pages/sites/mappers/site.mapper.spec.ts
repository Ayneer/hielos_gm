import { SiteResponseDto } from '../interfaces/responses/site-response.dto';
import { Site } from '../model/site.model';
import { SiteStatus } from '../model/site-status.model';
import { SiteMapper } from './site.mapper';

// FR-ORG-003: a site of the API (SiteResponse of OpenAPI) as the page sees it, with the version
// it read for the optimistic lock (ADR-001, section 4).
describe('FR-ORG-003 SiteMapper', () => {
  it('FR-ORG-003 converts the answer of the API into a site', () => {
    const dto: SiteResponseDto = {
      id: '3c1d5e7f-9a2b-4c6d-8e0f-1a2b3c4d5e6f',
      name: 'Sede principal',
      status: 'ACTIVE',
      version: 2,
    };

    expect(SiteMapper.toSite(dto)).toEqual(
      new Site('3c1d5e7f-9a2b-4c6d-8e0f-1a2b3c4d5e6f', 'Sede principal', SiteStatus.ACTIVE, 2),
    );
  });
});
