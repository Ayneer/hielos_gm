// FR-ORG-003: the rules of the name of a site, the same ones the backend checks (SiteName of
// OpenAPI): it is kept without spaces at the ends and has from 1 to 100 characters. Whether
// another site of the organization already has it, without telling capitals apart, only the
// backend knows (SITE_NAME_TAKEN).

/** The rules of the name of a site. Abstract: it only has static members. */
export abstract class SiteName {
  static readonly MAX_LENGTH = 100;

  /** The name as the backend keeps it: without spaces at the ends. */
  static normalize(text: string): string {
    return text.trim();
  }

  /** True when the name, without spaces at the ends, has from 1 to 100 characters. */
  static isValid(text: string): boolean {
    const name = SiteName.normalize(text);
    return name !== '' && name.length <= SiteName.MAX_LENGTH;
  }

  /** True when the name, without spaces at the ends, has more than 100 characters. */
  static isTooLong(text: string): boolean {
    return SiteName.normalize(text).length > SiteName.MAX_LENGTH;
  }
}
