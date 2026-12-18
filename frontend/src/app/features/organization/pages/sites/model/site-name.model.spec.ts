import { SiteName } from './site-name.model';

// FR-ORG-003: the name of a site, as the backend checks it (SiteName of OpenAPI): it is kept
// without spaces at the ends and has from 1 to 100 characters. Whether another site already has
// it only the backend knows (SITE_NAME_TAKEN).
describe('FR-ORG-003 SiteName', () => {
  it('FR-ORG-003 removes the spaces at the ends and keeps the ones inside', () => {
    expect(SiteName.normalize('  Sede  principal \n')).toBe('Sede  principal');
  });

  it.each([
    ['one character', 'A'],
    ['a usual name', 'Sede principal'],
    ['100 characters', 'a'.repeat(100)],
    ['100 characters with spaces at the ends', ` ${'a'.repeat(100)} `],
  ])('FR-ORG-003 accepts %s', (...[, name]) => {
    expect(SiteName.isValid(name)).toBe(true);
  });

  it.each([
    ['an empty name', ''],
    ['only spaces', '   '],
    ['101 characters', 'a'.repeat(101)],
  ])('FR-ORG-003 rejects %s', (...[, name]) => {
    expect(SiteName.isValid(name)).toBe(false);
  });

  it('FR-ORG-003 knows when a name is too long, but not when it is only empty', () => {
    expect(SiteName.isTooLong('a'.repeat(101))).toBe(true);
    expect(SiteName.isTooLong(` ${'a'.repeat(100)} `)).toBe(false);
    expect(SiteName.isTooLong('')).toBe(false);
  });

  it('FR-ORG-003 has the limit of the backend', () => {
    expect(SiteName.MAX_LENGTH).toBe(100);
  });
});
