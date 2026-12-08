// NFR-DATA-001: error of the money model, thrown when a text is not a valid amount. It lives in its
// own file so that callers, such as amount forms, can catch it without importing Money.

/** Thrown when a text is not a valid amount. */
export class InvalidMoneyError extends Error {
  constructor(message: string) {
    super(message);
    this.name = 'InvalidMoneyError';
  }
}
