// NFR-DATA-001: exact amounts of Colombian pesos (COP) kept as integer cents in a bigint, so no
// amount ever goes through floating point. The rounding policy matches the Money schema of the
// OpenAPI contract in docs/openapi: products and divisions round to the cent with HALF_UP, and
// roundToPeso() rounds to a whole peso with HALF_UP (a half moves away from zero). Deciding when an
// amount is rounded to the peso belongs to the charging flow (FR-COST-006).

import { InvalidMoneyError } from './invalid-money-error.model';

export class Money {
  static readonly zero = new Money(0n);

  /** Text format of the API: optional minus sign, digits, a dot and exactly 2 decimals. */
  private static readonly API_FORMAT = /^(-?)(\d+)\.(\d{2})$/;
  private static readonly CENTS_PER_PESO = 100n;

  private constructor(readonly cents: bigint) {}

  /** Reads an amount in the API format, for example "12500.00" or "-1500.50". */
  static parse(text: string): Money {
    const match = Money.API_FORMAT.exec(text);
    if (match === null) {
      throw new InvalidMoneyError(
        `Invalid money format "${text}": expected digits, a dot and exactly 2 decimals, for example 12500.00`,
      );
    }
    const [, sign, pesos, cents] = match;
    const absolute = BigInt(pesos) * Money.CENTS_PER_PESO + BigInt(cents);
    return new Money(sign === '-' ? -absolute : absolute);
  }

  static ofCents(cents: bigint): Money {
    return new Money(cents);
  }

  plus(other: Money): Money {
    return new Money(this.cents + other.cents);
  }

  minus(other: Money): Money {
    return new Money(this.cents - other.cents);
  }

  /** Multiplies by an integer quantity; the result is exact. */
  times(quantity: bigint | number): Money {
    return new Money(this.cents * Money.toInteger(quantity, 'quantity'));
  }

  /** Divides by a non-zero integer and rounds the result to the cent with HALF_UP. */
  dividedBy(divisor: bigint | number): Money {
    const integerDivisor = Money.toInteger(divisor, 'divisor');
    if (integerDivisor === 0n) {
      throw new RangeError('Money cannot be divided by zero');
    }
    return new Money(Money.divideHalfUp(this.cents, integerDivisor));
  }

  /** Rounds to a whole peso with HALF_UP: 12333.49 → 12333.00 and 12333.50 → 12334.00. */
  roundToPeso(): Money {
    return new Money(Money.divideHalfUp(this.cents, Money.CENTS_PER_PESO) * Money.CENTS_PER_PESO);
  }

  /** Returns the API text, for example "12500.00"; zero is always "0.00". */
  toApi(): string {
    const negative = this.cents < 0n;
    const absolute = negative ? -this.cents : this.cents;
    const pesos = absolute / Money.CENTS_PER_PESO;
    const cents = (absolute % Money.CENTS_PER_PESO).toString().padStart(2, '0');
    return `${negative ? '-' : ''}${pesos}.${cents}`;
  }

  equals(other: Money): boolean {
    return this.cents === other.cents;
  }

  /** Accepts a bigint or a safe integer number, which is a count and never an amount. */
  private static toInteger(value: bigint | number, name: string): bigint {
    if (typeof value === 'bigint') {
      return value;
    }
    if (!Number.isSafeInteger(value)) {
      throw new RangeError(`Money ${name} must be a safe integer, got ${value}`);
    }
    return BigInt(value);
  }

  /** Divides two integers and rounds the quotient half up, moving a half away from zero. */
  private static divideHalfUp(dividend: bigint, divisor: bigint): bigint {
    const quotient = dividend / divisor;
    const remainder = dividend % divisor;
    const absoluteRemainder = remainder < 0n ? -remainder : remainder;
    const absoluteDivisor = divisor < 0n ? -divisor : divisor;
    if (absoluteRemainder * 2n < absoluteDivisor) {
      return quotient;
    }
    return dividend < 0n === divisor < 0n ? quotient + 1n : quotient - 1n;
  }
}
