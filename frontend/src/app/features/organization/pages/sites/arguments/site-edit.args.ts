/** The site being renamed in SiteListComponent (FR-ORG-003). */
export interface SiteEditArgs {
  readonly siteId: string;
  /** The name as the user is typing it. */
  readonly name: string;
  /** Message in Spanish under the name: too long, or refused by the backend. */
  readonly nameError: string | null;
  /** Message in Spanish of a failure that is not about the name. */
  readonly errorMessage: string | null;
  /** The page allows saving and there is connection. */
  readonly canSave: boolean;
  readonly saving: boolean;
}
