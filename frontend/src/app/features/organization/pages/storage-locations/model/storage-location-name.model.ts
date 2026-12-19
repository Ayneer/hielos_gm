// FR-ORG-002: the rules of the name of a storage location, the same ones the backend checks
// (STORAGE_LOCATION_NAME_INVALID): it is kept without spaces at the ends and has from 1 to 100
// characters. Whether it must be unique in the site is decided with FR-ORG-001.

/** The rules of the name of a storage location. Abstract: it only has static members. */
export abstract class StorageLocationName {
  static readonly MAX_LENGTH = 100;

  /** The name as the backend keeps it: without spaces at the ends. */
  static normalize(text: string): string {
    return text.trim();
  }

  /** True when the name, without spaces at the ends, has from 1 to 100 characters. */
  static isValid(text: string): boolean {
    const name = StorageLocationName.normalize(text);
    return name !== '' && name.length <= StorageLocationName.MAX_LENGTH;
  }

  /** True when the name, without spaces at the ends, has more than 100 characters. */
  static isTooLong(text: string): boolean {
    return StorageLocationName.normalize(text).length > StorageLocationName.MAX_LENGTH;
  }
}
