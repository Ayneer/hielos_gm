// FR-ORG-003: converts the sites of the API (SiteResponse of OpenAPI) into the model of the page.

import { SiteResponseDto } from '../interfaces/responses/site-response.dto';
import { Site } from '../model/site.model';
import { SiteStatus } from '../model/site-status.model';

/** Conversion of the sites of the API. Abstract: it only has static members. */
export abstract class SiteMapper {
  static toSite(dto: SiteResponseDto): Site {
    return new Site(dto.id, dto.name, SiteStatus[dto.status], dto.version);
  }
}
