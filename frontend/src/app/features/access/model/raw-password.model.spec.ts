import { RawPassword } from './raw-password.model';

// NFR-SEC-001: the password the user types is never shown by printing, logging or serializing
// the object that carries it; only reveal() gives it, to build the body of the request.

const secret = 'Hielo-2026 secreto';

describe('NFR-SEC-001 RawPassword', () => {
  it('NFR-SEC-001 gives the typed password only through reveal(), spaces included', () => {
    expect(RawPassword.of(` ${secret} `).reveal()).toBe(` ${secret} `);
  });

  it('NFR-SEC-001 rejects a missing or empty password', () => {
    expect(() => RawPassword.of('')).toThrow(new Error('The password is required.'));
    expect(() => RawPassword.of(undefined as unknown as string)).toThrow(
      new Error('The password is required.'),
    );
    expect(() => RawPassword.of(null as unknown as string)).toThrow(
      new Error('The password is required.'),
    );
  });

  it('NFR-SEC-001 accepts a password made only of spaces, whose rules belong to FR-ACC-002', () => {
    expect(RawPassword.of('   ').reveal()).toBe('   ');
  });

  it('NFR-SEC-001 prints as *** in text and template strings', () => {
    const password = RawPassword.of(secret);

    expect(String(password)).toBe('***');
    expect(`${password}`).toBe('***');
    expect(password.toString()).toBe('***');
  });

  it('NFR-SEC-001 serializes as *** inside JSON, also when nested in a form', () => {
    const form = { email: 'ana@hielosgm.co', password: RawPassword.of(secret) };

    expect(JSON.stringify(form)).toBe('{"email":"ana@hielosgm.co","password":"***"}');
    expect(JSON.stringify(form)).not.toContain(secret);
  });

  it('NFR-SEC-001 shows *** when the console of Node prints the object', () => {
    const password = RawPassword.of(secret) as unknown as Record<symbol, () => string>;

    expect(password[Symbol.for('nodejs.util.inspect.custom')]()).toBe('***');
  });

  it('NFR-SEC-001 keeps the password out of the fields of the object', () => {
    const password = RawPassword.of(secret);

    expect(Object.keys(password)).toEqual([]);
    expect(Object.getOwnPropertyNames(password)).toEqual([]);
    expect(Object.getOwnPropertySymbols(password)).toEqual([]);
    expect({ ...password }).toEqual({});
  });

  it('NFR-SEC-001 keeps each password apart', () => {
    const first = RawPassword.of('primera');
    const second = RawPassword.of('segunda');

    expect(first.reveal()).toBe('primera');
    expect(second.reveal()).toBe('segunda');
  });
});
