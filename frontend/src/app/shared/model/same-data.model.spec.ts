import { Money } from './money.model';
import { sameData } from './same-data.model';

function sale(bags = 10) {
  return {
    customer: 'Tienda La Esquina',
    bags,
    total: Money.parse(`${bags * 2500}.00`),
    lines: [{ product: 'Bolsa de hielo 5 kg', quantity: bags }],
  };
}

describe('NFR-DATA-003 sameData compares the data of a save in depth', () => {
  it('NFR-DATA-003 finds equal data in different objects', () => {
    expect(sameData(sale(), sale())).toBe(true);
  });

  it('NFR-DATA-003 ignores the order of the fields', () => {
    expect(sameData({ a: 1, b: 'x' }, { b: 'x', a: 1 })).toBe(true);
  });

  it('NFR-DATA-003 tells apart a change in a nested field', () => {
    const changed = sale();
    const other = { ...changed, lines: [{ product: 'Bolsa de hielo 5 kg', quantity: 11 }] };

    expect(sameData(changed, other)).toBe(false);
  });

  it('NFR-DATA-003 compares amounts of Money by their cents', () => {
    expect(sameData(Money.parse('12500.00'), Money.parse('12500.00'))).toBe(true);
    expect(sameData(Money.parse('12500.00'), Money.parse('12500.01'))).toBe(false);
  });

  it('NFR-DATA-003 tells apart a value object from a plain object with the same fields', () => {
    expect(sameData(Money.parse('1.00'), { cents: 100n })).toBe(false);
  });

  it('NFR-DATA-003 compares primitives by value', () => {
    expect(sameData(1, 1)).toBe(true);
    expect(sameData(1, '1')).toBe(false);
    expect(sameData(10n, 10n)).toBe(true);
    expect(sameData(Number.NaN, Number.NaN)).toBe(true);
    expect(sameData(null, null)).toBe(true);
    expect(sameData(undefined, null)).toBe(false);
    expect(sameData(null, {})).toBe(false);
    expect(sameData({}, null)).toBe(false);
  });

  it('NFR-DATA-003 compares lists element by element', () => {
    expect(sameData([1, 2], [1, 2])).toBe(true);
    expect(sameData([1, 2], [2, 1])).toBe(false);
    expect(sameData([1, 2], [1, 2, 3])).toBe(false);
    expect(sameData([1], { 0: 1 })).toBe(false);
  });

  it('NFR-DATA-003 tells apart a missing field from a field with another value', () => {
    expect(sameData({ a: 1 }, { a: 1, b: undefined })).toBe(false);
    expect(sameData({ a: 1, b: undefined }, { a: 1, c: undefined })).toBe(false);
  });

  it('NFR-DATA-003 compares dates by their instant', () => {
    expect(sameData(new Date('2026-12-09T10:00:00Z'), new Date('2026-12-09T10:00:00Z'))).toBe(true);
    expect(sameData(new Date('2026-12-09T10:00:00Z'), new Date('2026-12-09T10:00:01Z'))).toBe(
      false,
    );
  });
});
