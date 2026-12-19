import { StorageLocationName } from './storage-location-name.model';

// FR-ORG-002: the name of a storage location, as the backend checks it
// (STORAGE_LOCATION_NAME_INVALID): it is kept without spaces at the ends and has from 1 to 100
// characters.
describe('FR-ORG-002 StorageLocationName', () => {
  it('FR-ORG-002 removes the spaces at the ends and keeps the ones inside', () => {
    expect(StorageLocationName.normalize('  Congelador  1 \n')).toBe('Congelador  1');
  });

  it.each([
    ['one character', 'A'],
    ['a usual name', 'Congelador 1'],
    ['100 characters', 'a'.repeat(100)],
    ['100 characters with spaces at the ends', ` ${'a'.repeat(100)} `],
  ])('FR-ORG-002 accepts %s', (...[, name]) => {
    expect(StorageLocationName.isValid(name)).toBe(true);
  });

  it.each([
    ['an empty name', ''],
    ['only spaces', '   '],
    ['101 characters', 'a'.repeat(101)],
  ])('FR-ORG-002 rejects %s', (...[, name]) => {
    expect(StorageLocationName.isValid(name)).toBe(false);
  });

  it('FR-ORG-002 knows when a name is too long, but not when it is only empty', () => {
    expect(StorageLocationName.isTooLong('a'.repeat(101))).toBe(true);
    expect(StorageLocationName.isTooLong(` ${'a'.repeat(100)} `)).toBe(false);
    expect(StorageLocationName.isTooLong('')).toBe(false);
  });
});
