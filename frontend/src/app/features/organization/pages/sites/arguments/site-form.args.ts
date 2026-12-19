/** Inputs of SiteFormComponent (FR-ORG-003). */
export interface SiteFormArgs {
  readonly name: string;
  /** Message in Spanish under the name: too long, or refused by the backend. */
  readonly nameError: string | null;
  /** Message in Spanish of a failure that is not about the name. */
  readonly errorMessage: string | null;
  /** The page allows creating and there is connection. */
  readonly canCreate: boolean;
  readonly creating: boolean;
}
