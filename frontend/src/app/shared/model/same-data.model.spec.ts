import { Money } from './money.model';
import { SameData } from './same-data.model';

function sale(bags = 10) {
  return {
    customer: 'Tienda La Esquina',
    bags,
    total: Money.parse(`${bags * 2500}.00`),
    lines: [{ product: 'Bolsa de hielo 5 kg', quantity: bags }],
  };
}

describe('NFR-DATA-003 SameData compares the data of a save in depth', () => {
  it('NFR-DATA-003 finds equal data in different objects', () => {
    expect(SameData.compare(sale(), sale())).toBe(true);
  });

  it('NFR-DATA-003 ignores the order of the fields', () => {
    expect(SameData.compare({ a: 1, b: 'x' }, { b: 'x', a: 1 })).toBe(true);
  });

  it('NFR-DATA-003 tells apart a change in a nested field', () => {
    const changed = sale();
    const other = { ...changed, lines: [{ product: 'Bolsa de hielo 5 kg', quantity: 11 }] };

    expect(SameData.compare(changed, other)).toBe(false);
  });

  it('NFR-DATA-003 compares amounts of Money by their cents', () => {
    expect(SameData.compare(Money.parse('12500.00'), Money.parse('12500.00'))).toBe(true);
    expect(SameData.compare(Money.parse('12500.00'), Money.parse('12500.01'))).toBe(false);
  });

  it('NFR-DATA-003 tells apart a value object from a plain object with the same fields', () => {
    expect(SameData.compare(Money.parse('1.00'), { cents: 100n })).toBe(false);
  });

  it('NFR-DATA-003 compares primitives by value', () => {
    expect(SameData.compare(1, 1)).toBe(true);
    expect(SameData.compare(1, '1')).toBe(false);
    expect(SameData.compare(10n, 10n)).toBe(true);
    expect(SameData.compare(Number.NaN, Number.NaN)).toBe(true);
    expect(SameData.compare(null, null)).toBe(true);
    expect(SameData.compare(undefined, null)).toBe(false);
    expect(SameData.compare(null, {})).toBe(false);
    expect(SameData.compare({}, null)).toBe(false);
  });

  it('NFR-DATA-003 compares lists element by element', () => {
    expect(SameData.compare([1, 2], [1, 2])).toBe(true);
    expect(SameData.compare([1, 2], [2, 1])).toBe(false);
    expect(SameData.compare([1, 2], [1, 2, 3])).toBe(false);
    expect(SameData.compare([1], { 0: 1 })).toBe(false);
  });

  it('NFR-DATA-003 tells apart a missing field from a field with another value', () => {
    expect(SameData.compare({ a: 1 }, { a: 1, b: undefined })).toBe(false);
    expect(SameData.compare({ a: 1, b: undefined }, { a: 1, c: undefined })).toBe(false);
  });

  it('NFR-DATA-003 compares dates by their instant', () => {
    expect(
      SameData.compare(new Date('2026-12-09T10:00:00Z'), new Date('2026-12-09T10:00:00Z')),
    ).toBe(true);
    expect(
      SameData.compare(new Date('2026-12-09T10:00:00Z'), new Date('2026-12-09T10:00:01Z')),
    ).toBe(false);
  });
});
