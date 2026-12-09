import { IdempotencyKey } from './idempotency-key.model';
import { Money } from './money.model';
import { SaveAttempt } from './save-attempt.model';

interface SaleInput {
  customer: string;
  bags: number;
  total: Money;
  lines: { product: string; quantity: number }[];
}

function sale(bags = 10): SaleInput {
  return {
    customer: 'Tienda La Esquina',
    bags,
    total: Money.parse(`${bags * 2500}.00`),
    lines: [{ product: 'Bolsa de hielo 5 kg', quantity: bags }],
  };
}

function keyOf(key: IdempotencyKey | null): string {
  if (key === null) {
    throw new Error('Expected a key, got null');
  }
  return key.value;
}

describe('NFR-DATA-003 SaveAttempt gives one key per save attempt', () => {
  it('NFR-DATA-003 gives a key to the first save', () => {
    const attempt = new SaveAttempt<SaleInput>();

    expect(attempt.start(sale())).toBeInstanceOf(IdempotencyKey);
    expect(attempt.saving).toBe(true);
  });

  it('NFR-DATA-003 blocks a double tap while the save is in progress', () => {
    const attempt = new SaveAttempt<SaleInput>();

    attempt.start(sale());

    expect(attempt.start(sale())).toBeNull();
    expect(attempt.start(sale(12))).toBeNull();
    expect(attempt.saving).toBe(true);
  });

  it('NFR-DATA-003 reuses the key when the same data is retried after a network failure', () => {
    const attempt = new SaveAttempt<SaleInput>();
    const first = keyOf(attempt.start(sale()));

    attempt.failed();

    expect(attempt.saving).toBe(false);
    expect(keyOf(attempt.start(sale()))).toBe(first);
  });

  it('NFR-DATA-003 keeps the same key through several failed retries', () => {
    const attempt = new SaveAttempt<SaleInput>();
    const first = keyOf(attempt.start(sale()));

    for (let retry = 0; retry < 3; retry++) {
      attempt.failed();
      expect(keyOf(attempt.start(sale()))).toBe(first);
    }
  });

  it('NFR-DATA-003 uses a new key when the data changed before the retry', () => {
    const attempt = new SaveAttempt<SaleInput>();
    const first = keyOf(attempt.start(sale(10)));

    attempt.failed();
    const second = keyOf(attempt.start(sale(12)));

    expect(second).not.toBe(first);
    attempt.failed();
    expect(keyOf(attempt.start(sale(12)))).toBe(second);
  });

  it('NFR-DATA-003 uses a new key for the next save after a success, even with the same data', () => {
    const attempt = new SaveAttempt<SaleInput>();
    const first = keyOf(attempt.start(sale()));

    attempt.succeeded();

    expect(attempt.saving).toBe(false);
    expect(keyOf(attempt.start(sale()))).not.toBe(first);
  });

  it('NFR-DATA-003 is not saving before the first save', () => {
    expect(new SaveAttempt<SaleInput>().saving).toBe(false);
  });

  it('NFR-DATA-003 gives separate keys to separate attempts', () => {
    const first = new SaveAttempt<SaleInput>();
    const second = new SaveAttempt<SaleInput>();

    expect(keyOf(first.start(sale()))).not.toBe(keyOf(second.start(sale())));
  });
});
