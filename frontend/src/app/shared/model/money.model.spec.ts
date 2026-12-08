import { InvalidMoneyError } from './invalid-money-error.model';
import { Money } from './money.model';

function money(text: string): Money {
  return Money.parse(text);
}

describe('NFR-DATA-001 Money keeps exact COP amounts in integer cents', () => {
  it('NFR-DATA-001 adds 0.10 and 0.20 to exactly 0.30', () => {
    expect(money('0.10').plus(money('0.20')).toApi()).toBe('0.30');
    expect(money('0.10').plus(money('0.20')).equals(money('0.30'))).toBe(true);
  });

  it('NFR-DATA-001 adds 0.10 a thousand times to exactly 100.00', () => {
    let total = Money.zero;
    for (let index = 0; index < 1000; index++) {
      total = total.plus(money('0.10'));
    }
    expect(total.toApi()).toBe('100.00');
  });

  it('NFR-DATA-001 subtracts exactly and allows negative amounts', () => {
    expect(money('1.00').minus(money('0.90')).toApi()).toBe('0.10');
    expect(money('1000.00').minus(money('2500.50')).toApi()).toBe('-1500.50');
  });

  it('NFR-DATA-001 divides 37000.00 by 3 to 12333.33', () => {
    expect(money('37000.00').dividedBy(3).toApi()).toBe('12333.33');
  });

  it.each([
    ['0.05', 2n, '0.03'],
    ['0.01', 2n, '0.01'],
    ['-0.05', 2n, '-0.03'],
    ['20.00', 3n, '6.67'],
    ['10.00', 4n, '2.50'],
    ['1.00', -4n, '-0.25'],
    ['-1.00', -3n, '0.33'],
    ['0.05', -2n, '-0.03'],
  ])('NFR-DATA-001 divides %s by %s rounding half up to %s', (amount, divisor, expected) => {
    expect(money(amount).dividedBy(divisor).toApi()).toBe(expected);
  });

  it('NFR-DATA-001 divides 100.00 by 3 and multiplies by 3 without binary error', () => {
    expect(money('100.00').dividedBy(3n).times(3n).toApi()).toBe('99.99');
  });

  it.each([
    ['2500.00', 3, '7500.00'],
    ['0.01', 1000n, '10.00'],
    ['12.34', 0, '0.00'],
    ['12.34', -1n, '-12.34'],
  ])('NFR-DATA-001 multiplies %s by the quantity %s to %s', (amount, quantity, expected) => {
    expect(money(amount).times(quantity).toApi()).toBe(expected);
  });

  it.each([
    ['12333.49', '12333.00'],
    ['12333.50', '12334.00'],
    ['12333.51', '12334.00'],
    ['12334.50', '12335.00'],
    ['12500.00', '12500.00'],
    ['0.49', '0.00'],
    ['0.50', '1.00'],
    ['-0.49', '0.00'],
    ['-0.50', '-1.00'],
    ['-12333.50', '-12334.00'],
    ['-12333.49', '-12333.00'],
  ])('NFR-DATA-001 rounds %s to the peso as %s', (amount, expected) => {
    expect(money(amount).roundToPeso().toApi()).toBe(expected);
  });

  it('NFR-DATA-001 never writes a negative zero', () => {
    expect(money('-0.00').toApi()).toBe('0.00');
    expect(money('-0.49').roundToPeso().toApi()).toBe('0.00');
    expect(money('-0.00').equals(Money.zero)).toBe(true);
    expect(Money.zero.toApi()).toBe('0.00');
  });

  it('NFR-DATA-001 keeps very large amounts exact', () => {
    const large = money('999999999999999999999.99');
    expect(large.plus(money('0.01')).toApi()).toBe('1000000000000000000000.00');
    expect(large.dividedBy(3n).toApi()).toBe('333333333333333333333.33');
  });

  it('NFR-DATA-001 builds an amount from integer cents', () => {
    expect(Money.ofCents(1250000n).toApi()).toBe('12500.00');
    expect(Money.ofCents(-5n).toApi()).toBe('-0.05');
    expect(Money.ofCents(1250000n).cents).toBe(1250000n);
  });

  it('NFR-DATA-001 compares amounts by value', () => {
    expect(money('12500.00').equals(Money.ofCents(1250000n))).toBe(true);
    expect(money('12500.00').equals(money('12500.01'))).toBe(false);
  });

  it.each(['12,5', 'abc', '1e3', '', ' 12.00', '12.00 ', '12.345', '12.5', '12', '.50', '+12.00'])(
    'NFR-DATA-001 rejects the API text [%s]',
    (text) => {
      expect(() => Money.parse(text)).toThrow(InvalidMoneyError);
    },
  );

  it('NFR-DATA-001 explains why an API text is rejected', () => {
    expect(() => Money.parse('12.345')).toThrow('Invalid money format "12.345"');
  });

  it.each([1.5, Number.NaN, Number.MAX_SAFE_INTEGER + 1])(
    'NFR-DATA-001 rejects the non-integer or unsafe quantity %s',
    (quantity) => {
      expect(() => money('1.00').times(quantity)).toThrow(RangeError);
      expect(() => money('1.00').dividedBy(quantity)).toThrow(RangeError);
    },
  );

  it.each([0, 0n])('NFR-DATA-001 rejects dividing by %s', (divisor) => {
    expect(() => money('37000.00').dividedBy(divisor)).toThrow('Money cannot be divided by zero');
  });
});
