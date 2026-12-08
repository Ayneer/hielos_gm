import { Money } from '../model/money.model';
import { formatCop } from './format-cop.helper';

describe('NFR-DATA-001 formatCop shows amounts in Colombian pesos', () => {
  it.each([
    ['12333.33', '$12.333,33'],
    ['12500.00', '$12.500'],
    ['12333.50', '$12.333,50'],
    ['12333.05', '$12.333,05'],
    ['0.00', '$0'],
    ['0.50', '$0,50'],
    ['999.00', '$999'],
    ['1000.00', '$1.000'],
    ['1000000.00', '$1.000.000'],
    ['123456789.10', '$123.456.789,10'],
    ['-1500.00', '-$1.500'],
    ['-0.05', '-$0,05'],
    ['999999999999999999999.99', '$999.999.999.999.999.999.999,99'],
  ])('NFR-DATA-001 shows %s as %s', (amount, expected) => {
    expect(formatCop(Money.parse(amount))).toBe(expected);
  });

  it('NFR-DATA-001 shows a computed amount without recalculating in floating point', () => {
    const third = Money.parse('37000.00').dividedBy(3n);
    expect(formatCop(third)).toBe('$12.333,33');
    expect(formatCop(Money.parse('0.10').plus(Money.parse('0.20')))).toBe('$0,30');
  });
});
