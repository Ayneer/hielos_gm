/** Inputs of StorageLocationEditFormComponent (FR-ORG-002): the storage location being edited. */
export interface StorageLocationEditArgs {
  readonly storageLocationId: string;
  /** The name as the user is typing it. */
  readonly name: string;
  /** Message in Spanish under the name: too long, or refused by the backend. */
  readonly nameError: string | null;
  /** The capacity as the user is typing it, in Colombian format. */
  readonly capacity: string;
  /** Message in Spanish under the capacity: not valid, or refused by the backend. */
  readonly capacityError: string | null;
  /** Message in Spanish of a failure that is not about a field. */
  readonly errorMessage: string | null;
  /** The page allows saving and there is connection. */
  readonly canSave: boolean;
  readonly saving: boolean;
}
