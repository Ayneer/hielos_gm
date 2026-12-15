// NFR-DATA-003: one save attempt and its idempotency key. The use case that saves calls start()
// with the data to send, and succeeded() or failed() when the request ends (failed() also when
// it is cancelled).
// - While a save is in progress, start() returns null: a double tap sends nothing.
// - After a failure, the same data keeps the same key, so a retry that reaches the server twice
//   is applied once. Changed data is another request and gets a new key; the backend would
//   reject the old key with other data.
// - After a success, the next save gets a new key, even with the same data.
// The data must not be modified after start(): each change creates a new object (ADR-001).

import { IdempotencyKey } from './idempotency-key.model';
import { SameData } from './same-data.model';

export class SaveAttempt<T> {
  private inFlight = false;
  private pending: { data: T; key: IdempotencyKey } | null = null;

  /** True while a save is in progress, for example to disable the Save button. */
  get saving(): boolean {
    return this.inFlight;
  }

  /** The key for saving these data, or null when a save is already in progress. */
  start(data: T): IdempotencyKey | null {
    if (this.inFlight) {
      return null;
    }
    if (this.pending === null || !SameData.compare(this.pending.data, data)) {
      this.pending = { data, key: IdempotencyKey.generate() };
    }
    this.inFlight = true;
    return this.pending.key;
  }

  /** The server confirmed the save: the next save is a new attempt. */
  succeeded(): void {
    this.pending = null;
    this.inFlight = false;
  }

  /** The save failed or was cancelled: a retry of the same data keeps the key. */
  failed(): void {
    this.inFlight = false;
  }
}
