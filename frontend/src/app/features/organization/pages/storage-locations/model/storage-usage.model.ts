// FR-ORG-002: how full a storage location is, for the bar of its card. The capacity is a
// reference, not a limit (SPEC): what is stored may exceed it, and then the card warns. The amounts
// come as the backend writes them ("1500.250") and are counted in thousandths, the precision of a
// capacity, so they never go through floating point.

export class StorageUsage {
  /** From this percent the bar warns that the storage location is almost full. */
  private static readonly NEAR_FULL_PERCENT = 80;

  private constructor(
    private readonly storedThousandths: number,
    private readonly capacityThousandths: number,
  ) {}

  /** The usage of what is stored against the capacity, both as the backend writes them. */
  static of(stored: string, capacity: string): StorageUsage {
    return new StorageUsage(
      StorageUsage.thousandthsOf(stored),
      StorageUsage.thousandthsOf(capacity),
    );
  }

  /** What is stored as a whole percent of the capacity; above 100 when it exceeds it. */
  get percent(): number {
    return Math.round((this.storedThousandths * 100) / this.capacityThousandths);
  }

  /** The width of the bar, which never goes past full. */
  get barPercent(): number {
    return Math.min(this.percent, 100);
  }

  get level(): 'normal' | 'near-full' | 'over' {
    if (this.storedThousandths > this.capacityThousandths) {
      return 'over';
    }
    const nearFull =
      this.storedThousandths * 100 >= this.capacityThousandths * StorageUsage.NEAR_FULL_PERCENT;
    return nearFull ? 'near-full' : 'normal';
  }

  /** The room left ("60.000") or, when what is stored exceeds the capacity, the excess. */
  get gap(): string {
    return StorageUsage.apiValueOf(Math.abs(this.capacityThousandths - this.storedThousandths));
  }

  private static thousandthsOf(apiValue: string): number {
    const [integer, decimals = ''] = apiValue.split('.');
    return Number(integer) * 1000 + Number(decimals.padEnd(3, '0'));
  }

  private static apiValueOf(thousandths: number): string {
    const integer = Math.floor(thousandths / 1000);
    const decimals = String(thousandths % 1000).padStart(3, '0');
    return `${integer}.${decimals}`;
  }
}
