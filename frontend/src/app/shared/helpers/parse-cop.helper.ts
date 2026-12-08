import { InvalidMoneyError } from '../model/invalid-money-error.model';
import { Money } from '../model/money.model';

// NFR-DATA-001: reads an amount typed in Colombian format: optional minus sign and "$", dots
// between groups of three digits and a comma before up to 2 decimals ("12.333,5", "$ 12.500",
// "1.000.000"). The text is converted to integer cents without going through floating point.

const TYPED_FORMAT = /^(-?)\s*(?:\$\s*)?(\d{1,3}(?:\.\d{3})+|\d+)(?:,(\d{1,2}))?$/;

export function parseCop(text: string): Money {
  const match = TYPED_FORMAT.exec(text.trim());
  if (match === null) {
    throw new InvalidMoneyError(
      `Invalid COP amount "${text}": use digits, "." for thousands and "," for up to 2 decimals`,
    );
  }
  const [, sign, pesos, decimals = ''] = match;
  const cents = BigInt(pesos.replaceAll('.', '')) * 100n + BigInt(decimals.padEnd(2, '0'));
  return Money.ofCents(sign === '-' ? -cents : cents);
}
