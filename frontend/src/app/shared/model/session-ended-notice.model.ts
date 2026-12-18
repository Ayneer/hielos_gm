// FR-ACC-003: the notice that the sign-in page shows when the session ended by itself (it expired
// or was closed elsewhere). It travels in the state of the navigation, so the sign-in page reads
// it without knowing the session of core; the text is the detail of the backend (ADR-005).

export class SessionEndedNotice {
  private static readonly KEY = 'sessionEndedMessage';

  /** The state of the navigation that carries the message. */
  static state(message: string): Record<string, string> {
    return { [SessionEndedNotice.KEY]: message };
  }

  /** The message carried by the state of a navigation, or null when it carries none. */
  static read(state: unknown): string | null {
    if (typeof state !== 'object' || state === null) {
      return null;
    }
    const message: unknown = (state as Record<string, unknown>)[SessionEndedNotice.KEY];
    return typeof message === 'string' && message.trim() !== '' ? message : null;
  }
}
