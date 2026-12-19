import { StorageUsage } from './storage-usage.model';

// FR-ORG-002: how full a storage location is, for the bar of its card. The capacity is a
// reference, not a limit (SPEC): what is stored may exceed it, and then the card warns. The
// amounts come as the backend writes them ("1500.250") and are counted in thousandths, without
// floating point, as StorageCapacity.

describe('FR-ORG-002 StorageUsage', () => {
  it('FR-ORG-002 is empty when nothing is stored', () => {
    const usage = StorageUsage.of('0', '240.000');

    expect(usage.percent).toBe(0);
    expect(usage.barPercent).toBe(0);
    expect(usage.level).toBe('normal');
    expect(usage.gap).toBe('240.000');
  });

  it('FR-ORG-002 counts decimals exactly', () => {
    const usage = StorageUsage.of('0.1', '0.3');

    expect(usage.gap).toBe('0.200');
    expect(usage.percent).toBe(33);
  });

  it('FR-ORG-002 is normal below 80 % and near full from 80 % up to full', () => {
    expect(StorageUsage.of('191.999', '240').level).toBe('normal');
    expect(StorageUsage.of('192', '240').level).toBe('near-full');
    const full = StorageUsage.of('240', '240.000');
    expect(full.level).toBe('near-full');
    expect(full.percent).toBe(100);
    expect(full.gap).toBe('0.000');
  });

  it('FR-ORG-002 warns when what is stored exceeds the capacity, with a full bar', () => {
    const usage = StorageUsage.of('225', '204.000');

    expect(usage.level).toBe('over');
    expect(usage.percent).toBe(110);
    expect(usage.barPercent).toBe(100);
    expect(usage.gap).toBe('21.000');
  });

  it('FR-ORG-002 rounds the percent to a whole number', () => {
    expect(StorageUsage.of('1290', '1500').percent).toBe(86);
    expect(StorageUsage.of('2', '3').percent).toBe(67);
  });
});
