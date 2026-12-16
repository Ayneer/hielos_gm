// FR-ACC-002: the email with which a user asks for a password link. It follows the same check as
// EmailAddressValue in the backend: without spaces around, at most 254 characters and with the
// form name@domain.tld. The backend also ignores capital letters; the screen sends it as typed.

export class EmailAddress {
  private static readonly MAX_LENGTH = 254;
  private static readonly FORMAT = /^[^\s@]+@[^\s@.]+(\.[^\s@.]+)+$/;

  /** The typed address without spaces around, as the request sends it. */
  static normalize(text: string): string {
    return text.trim();
  }

  /** True if the backend would accept the address. */
  static isValid(text: string): boolean {
    const address = EmailAddress.normalize(text);
    return address.length <= EmailAddress.MAX_LENGTH && EmailAddress.FORMAT.test(address);
  }
}
