// FR-ORG-002: the capacity of a storage location in kg. The user types it in Colombian format, as
// the money (NFR-DATA-001): dots between groups of three digits and a comma before the decimals
// ("1.500,25", "204,5", "1500"). The backend receives and answers a decimal string with a point
// (StorageCapacity of OpenAPI) and checks the same rules: greater than 0, with up to 3 decimals
// and up to 999999999.999 (STORAGE_CAPACITY_INVALID). Everything works on text, never on floating
// point.

/** The rules and formats of a capacity. Abstract: it only has static members. */
export abstract class StorageCapacity {
  /** Digits, optionally grouped by dots in threes, and a comma before 1 to 3 decimals. */
  private static readonly TYPED_FORMAT = /^(\d{1,3}(?:\.\d{3})+|\d+)(?:,(\d{1,3}))?$/;

  /** Digits of the integer part of the largest capacity, 999999999.999. */
  private static readonly MAX_INTEGER_DIGITS = 9;

  /** The typed capacity as the backend receives it ("1500.25"), or null when it is not valid. */
  static toApi(text: string): string | null {
    const match = StorageCapacity.TYPED_FORMAT.exec(text.trim());
    if (match === null) {
      return null;
    }
    const integer = match[1].replaceAll('.', '').replace(/^0+(?=\d)/, '');
    const decimals = match[2] ?? '';
    const isZero = /^0*$/.test(integer + decimals);
    if (isZero || integer.length > StorageCapacity.MAX_INTEGER_DIGITS) {
      return null;
    }
    return decimals === '' ? integer : `${integer}.${decimals}`;
  }

  /** True when the typed capacity follows the format and the limits of the backend. */
  static isValid(text: string): boolean {
    return StorageCapacity.toApi(text) !== null;
  }

  /** A capacity of the backend ("1500.250") as the user reads and types it ("1.500,25"). */
  static format(apiValue: string): string {
    const [integer, decimals = ''] = apiValue.split('.');
    const grouped = integer.replace(/\B(?=(\d{3})+$)/g, '.');
    const significant = decimals.replace(/0+$/, '');
    return significant === '' ? grouped : `${grouped},${significant}`;
  }

  /** True when the typed capacity is the same amount as the one of the backend. */
  static sameAs(text: string, apiValue: string): boolean {
    const typed = StorageCapacity.toApi(text);
    return typed !== null && StorageCapacity.format(typed) === StorageCapacity.format(apiValue);
  }
}
