import { IdempotencyKey } from './idempotency-key.model';

type RandomBytes = NonNullable<Parameters<typeof IdempotencyKey.generate>[0]>;

const UUID_V4 = /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/;

function fixedBytes(...values: number[]): RandomBytes {
  return (bytes) => {
    bytes.set(values);
    return bytes;
  };
}

describe('NFR-DATA-003 IdempotencyKey is a random UUID v4', () => {
  it('NFR-DATA-003 generates a key in the UUID v4 format', () => {
    expect(IdempotencyKey.generate().value).toMatch(UUID_V4);
  });

  it('NFR-DATA-003 generates a different key every time', () => {
    const keys = new Set(Array.from({ length: 1000 }, () => IdempotencyKey.generate().value));

    expect(keys.size).toBe(1000);
  });

  it('NFR-DATA-003 writes the 16 random bytes as hexadecimal groups of 8-4-4-4-12', () => {
    const random = fixedBytes(
      0x7f,
      0x3c,
      0x2a,
      0x9e,
      0x1b,
      0x4d,
      0x4c,
      0x8e,
      0x9a,
      0x6f,
      0x2d,
      0x5e,
      0x8b,
      0x1c,
      0x0a,
      0x73,
    );

    expect(IdempotencyKey.generate(random).value).toBe('7f3c2a9e-1b4d-4c8e-9a6f-2d5e8b1c0a73');
  });

  it('NFR-DATA-003 sets the version 4 and the variant bits whatever the random bytes are', () => {
    expect(IdempotencyKey.generate(fixedBytes(...new Array(16).fill(0xff))).value).toBe(
      'ffffffff-ffff-4fff-bfff-ffffffffffff',
    );
    expect(IdempotencyKey.generate(fixedBytes(...new Array(16).fill(0x00))).value).toBe(
      '00000000-0000-4000-8000-000000000000',
    );
  });

  it('NFR-DATA-003 asks the random source for exactly 16 bytes', () => {
    const sizes: number[] = [];

    IdempotencyKey.generate((bytes) => {
      sizes.push(bytes.length);
      return bytes;
    });

    expect(sizes).toEqual([16]);
  });

  it('NFR-DATA-003 writes the key as text and compares keys by value', () => {
    const key = IdempotencyKey.generate(fixedBytes(...new Array(16).fill(0x11)));
    const same = IdempotencyKey.generate(fixedBytes(...new Array(16).fill(0x11)));

    expect(String(key)).toBe('11111111-1111-4111-9111-111111111111');
    expect(key.equals(same)).toBe(true);
    expect(key.equals(IdempotencyKey.generate())).toBe(false);
  });
});
