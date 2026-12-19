/** Inputs of StorageLocationFormComponent (FR-ORG-002). */
export interface StorageLocationFormArgs {
  readonly name: string;
  /** Message in Spanish under the name: too long, or refused by the backend. */
  readonly nameError: string | null;
  /** The capacity as the user is typing it, in Colombian format. */
  readonly capacity: string;
  /** Message in Spanish under the capacity: not valid, or refused by the backend. */
  readonly capacityError: string | null;
  /** Message in Spanish of a failure that is not about a field. */
  readonly errorMessage: string | null;
  /** The page allows creating and there is connection. */
  readonly canCreate: boolean;
  readonly creating: boolean;
}
