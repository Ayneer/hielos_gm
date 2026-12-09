// NFR-DATA-003: the key of one save attempt, sent in the Idempotency-Key header. It is a random
// UUID version 4, the format of the IdempotencyKey parameter of the OpenAPI contract in
// docs/openapi. It is built with crypto.getRandomValues instead of crypto.randomUUID, because
// browsers only offer randomUUID on HTTPS or localhost, and the app is also tried from a phone on
// the local network.

/** Fills the given bytes with random values and returns them, like crypto.getRandomValues. */
export type RandomBytes = (bytes: Uint8Array<ArrayBuffer>) => Uint8Array<ArrayBuffer>;

export class IdempotencyKey {
  private static readonly BYTES = 16;

  private constructor(readonly value: string) {}

  /** Creates a new random key, for example "7f3c2a9e-1b4d-4c8e-9a6f-2d5e8b1c0a73". */
  static generate(
    randomBytes: RandomBytes = (bytes) => crypto.getRandomValues(bytes),
  ): IdempotencyKey {
    const bytes = randomBytes(new Uint8Array(IdempotencyKey.BYTES));
    // RFC 9562: the high half of byte 6 is the version (4) and the two high bits of byte 8 are
    // the variant (10).
    bytes[6] = (bytes[6] & 0x0f) | 0x40;
    bytes[8] = (bytes[8] & 0x3f) | 0x80;
    const hex = Array.from(bytes, (byte) => byte.toString(16).padStart(2, '0')).join('');
    return new IdempotencyKey(
      [hex.slice(0, 8), hex.slice(8, 12), hex.slice(12, 16), hex.slice(16, 20), hex.slice(20)].join(
        '-',
      ),
    );
  }

  equals(other: IdempotencyKey): boolean {
    return this.value === other.value;
  }

  toString(): string {
    return this.value;
  }
}
