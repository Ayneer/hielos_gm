import { StorageCapacity } from './storage-capacity.model';

// FR-ORG-002: the capacity of a storage location in kg, typed in Colombian format, as the money
// (NFR-DATA-001): dots between groups of three digits and a comma before the decimals. The backend
// receives it as a decimal string with a point (StorageCapacity of OpenAPI) and checks it: greater
// than 0, with up to 3 decimals and up to 999999999.999 (STORAGE_CAPACITY_INVALID). It never goes
// through floating point.
describe('FR-ORG-002 StorageCapacity', () => {
  it.each([
    ['an integer', '204', '204'],
    ['a comma before the decimals', '204,5', '204.5'],
    ['three decimals', '0,001', '0.001'],
    ['dots between thousands', '1.500,25', '1500.25'],
    ['the largest capacity', '999.999.999,999', '999999999.999'],
    ['spaces at the ends', ' 1500 ', '1500'],
    ['zeros on the left', '007,50', '7.50'],
  ])('FR-ORG-002 reads %s', (...[, typed, sent]) => {
    expect(StorageCapacity.toApi(typed)).toBe(sent);
    expect(StorageCapacity.isValid(typed)).toBe(true);
  });

  it.each([
    ['an empty text', ''],
    ['zero', '0'],
    ['zero with decimals', '0,000'],
    ['four decimals', '1,0005'],
    ['more than the largest capacity', '1.000.000.000'],
    ['a point as decimal separator', '204.5'],
    ['dots in the wrong place', '1.50,5'],
    ['a negative number', '-5'],
    ['letters', '12 kg'],
    ['a comma without decimals', '12,'],
  ])('FR-ORG-002 rejects %s', (...[, typed]) => {
    expect(StorageCapacity.toApi(typed)).toBeNull();
    expect(StorageCapacity.isValid(typed)).toBe(false);
  });

  it.each([
    ['204.000', '204'],
    ['204.500', '204,5'],
    ['1500.250', '1.500,25'],
    ['999999999.999', '999.999.999,999'],
    ['0.001', '0,001'],
    ['12', '12'],
  ])('FR-ORG-002 shows %s of the backend as %s', (...[api, shown]) => {
    expect(StorageCapacity.format(api)).toBe(shown);
  });

  it('FR-ORG-002 tells when a typed capacity is the same as the saved one', () => {
    expect(StorageCapacity.sameAs('204,5', '204.500')).toBe(true);
    expect(StorageCapacity.sameAs('1.500', '1500.000')).toBe(true);
    expect(StorageCapacity.sameAs('204,6', '204.500')).toBe(false);
    expect(StorageCapacity.sameAs('', '204.500')).toBe(false);
  });
});
