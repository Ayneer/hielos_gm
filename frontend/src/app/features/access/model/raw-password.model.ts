// NFR-SEC-001: the password the user types, on its way to the request that sends it. Printing,
// logging or serializing it shows "***"; only reveal() gives the value, and only the HTTP service
// that builds the body of the request calls it. Like RawPassword in the backend (ADR-003).
//
// The value lives in a static WeakMap of the class, not in a field of the object: the developer
// tools of the browser show even the private fields (#value) of an object printed in the console.

export class RawPassword {
  private static readonly MASK = '***';
  private static readonly values = new WeakMap<RawPassword, string>();

  private constructor(value: string) {
    RawPassword.values.set(this, value);
  }

  /** Wraps the typed password. Only an empty one is rejected; the password rules are FR-ACC-002. */
  static of(value: string): RawPassword {
    if (typeof value !== 'string' || value.length === 0) {
      throw new Error('The password is required.');
    }
    return new RawPassword(value);
  }

  /** The typed password, only to build the body of the request that sends it. */
  reveal(): string {
    return RawPassword.values.get(this) as string;
  }

  toString(): string {
    return RawPassword.MASK;
  }

  toJSON(): string {
    return RawPassword.MASK;
  }

  /** What the console of Node shows, for example in the logs of the tests. */
  [Symbol.for('nodejs.util.inspect.custom')](): string {
    return RawPassword.MASK;
  }
}
