import { VisibleSite } from './visible-site.model';

// FR-ORG-002: a site that the user sees, as the session brings it (VisibleSite of OpenAPI). The
// selector of the active site lists them.
describe('FR-ORG-002 VisibleSite', () => {
  it('FR-ORG-002 keeps the id and the name of the site', () => {
    const site = new VisibleSite('s-1', 'Sede norte');

    expect(site.id).toBe('s-1');
    expect(site.name).toBe('Sede norte');
  });
});
