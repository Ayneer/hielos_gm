// FR-ORG-003: a site of the organization as the page shows it. The version is the one that was
// read; renaming sends it back so the backend refuses the change if someone else changed the site
// since then (optimistic lock, ADR-001, section 4).

import { SiteStatus } from './site-status.model';

export class Site {
  constructor(
    readonly id: string,
    readonly name: string,
    readonly status: SiteStatus,
    readonly version: number,
  ) {}
}
