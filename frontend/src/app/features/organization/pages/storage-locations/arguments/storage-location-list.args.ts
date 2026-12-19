import { StorageLocation } from '../model/storage-location.model';

/** Inputs of StorageLocationListComponent (FR-ORG-002). */
export interface StorageLocationListArgs {
  /** The storage locations of the active site in the order of the backend; null until they arrive. */
  readonly locations: readonly StorageLocation[] | null;
  /**
   * What is stored in each storage location, by its id, as the backend writes it ("180.000"). It
   * comes with the inventory (FR-INV-004); a storage location that is not here has 0.
   */
  readonly stored: Readonly<Record<string, string>>;
  readonly loading: boolean;
  /** The page allows opening an edit: not while a change is on its way. */
  readonly canEdit: boolean;
}
