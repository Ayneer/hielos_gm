// NFR-DATA-003: deep comparison of the data of two saves, used by SaveAttempt to tell a retry of
// the same data from a new request. It is a generic pure comparison, but it lives in shared/model
// because the model may only import shared/model (ADR-001, section 2).

/** Deep comparison of the data of two saves. Abstract: it only has static members. */
export abstract class SameData {
  /**
   * Compares the data of two saves in depth: primitives by value (NaN equals NaN), dates by their
   * instant, lists element by element and other objects by their own fields, whatever their
   * order. Objects of different classes are different, so Money only equals Money.
   */
  static compare(first: unknown, second: unknown): boolean {
    if (Object.is(first, second)) {
      return true;
    }
    if (!SameData.isObject(first) || !SameData.isObject(second)) {
      return false;
    }
    if (Object.getPrototypeOf(first) !== Object.getPrototypeOf(second)) {
      return false;
    }
    if (first instanceof Date) {
      return first.getTime() === (second as Date).getTime();
    }
    const firstKeys = Object.keys(first);
    const secondKeys = Object.keys(second);
    return (
      firstKeys.length === secondKeys.length &&
      firstKeys.every(
        (key) =>
          Object.hasOwn(second, key) &&
          SameData.compare(SameData.fieldOf(first, key), SameData.fieldOf(second, key)),
      )
    );
  }

  private static isObject(value: unknown): value is object {
    return typeof value === 'object' && value !== null;
  }

  private static fieldOf(value: object, key: string): unknown {
    return (value as Record<string, unknown>)[key];
  }
}
