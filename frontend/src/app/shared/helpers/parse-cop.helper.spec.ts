import { InvalidMoneyError } from '../model/invalid-money-error.model';
import { Money } from '../model/money.model';
import { formatCop } from './format-cop.helper';
import { parseCop } from './parse-cop.helper';

describe('NFR-DATA-001 parseCop reads amounts typed in Colombian format', () => {
  it.each([
    ['12.333,5', '12333.50'],
    ['12333,50', '12333.50'],
    ['12.333,33', '12333.33'],
    ['$ 12.500', '12500.00'],
    ['$12.500', '12500.00'],
    ['1.000.000', '1000000.00'],
    ['12500', '12500.00'],
    ['0,05', '0.05'],
    ['0', '0.00'],
    ['  $ 1.500  ', '1500.00'],
    ['-$1.500', '-1500.00'],
    ['-1.500,25', '-1500.25'],
    ['- $ 1.500', '-1500.00'],
    ['-0', '0.00'],
  ])('NFR-DATA-001 reads %s as %s', (text, expected) => {
    expect(parseCop(text).toApi()).toBe(expected);
  });

  it.each([
    '12,345',
    'abc',
    '',
    '   ',
    '12.33',
    '12.3333',
    '1.00.000',
    '12,',
    ',50',
    '12,5,0',
    '$',
    '$-12',
    '12 500',
    '1e3',
    '--1',
    '12.500.5',
  ])('NFR-DATA-001 rejects the typed text [%s]', (text) => {
    expect(() => parseCop(text)).toThrow(InvalidMoneyError);
  });

  it('NFR-DATA-001 explains the expected format when the text is rejected', () => {
    expect(() => parseCop('12,345')).toThrow(
      'Invalid COP amount "12,345": use digits, "." for thousands and "," for up to 2 decimals',
    );
  });

  it.each(['12333.33', '12500.00', '-1500.00', '0.05', '1000000.00'])(
    'NFR-DATA-001 reads back what formatCop shows for %s',
    (amount) => {
      const original = Money.parse(amount);
      expect(parseCop(formatCop(original)).equals(original)).toBe(true);
    },
  );
});
