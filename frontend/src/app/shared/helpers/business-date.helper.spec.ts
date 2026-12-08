import { execFileSync } from 'node:child_process';
import { join } from 'node:path';
import { pathToFileURL } from 'node:url';
import {
  BUSINESS_TIME_ZONE,
  businessDateOf,
  formatBusinessDateTime,
  startOfBusinessDay,
  toApiInstant,
} from './business-date.helper';

/** Runs the helper in a separate Node process whose device zone is the given TZ. */
function runHelperInZone(zone: string): Record<string, string | number> {
  const helperUrl = pathToFileURL(join(__dirname, 'business-date.helper.ts')).href;
  const script = [
    `import * as helper from '${helperUrl}';`,
    "const instant = new Date('2026-12-08T04:59:00Z');",
    'console.log(JSON.stringify({',
    '  deviceZone: Intl.DateTimeFormat().resolvedOptions().timeZone,',
    '  deviceOffset: instant.getTimezoneOffset(),',
    '  businessDate: helper.businessDateOf(instant),',
    '  apiInstant: helper.toApiInstant(instant),',
    '  shown: helper.formatBusinessDateTime(instant),',
    "  dayStart: helper.startOfBusinessDay('2026-12-07').toISOString(),",
    '}));',
  ].join('\n');
  const output = execFileSync(
    process.execPath,
    ['--input-type=module', '--no-warnings', '--eval', script],
    { env: { ...process.env, TZ: zone }, encoding: 'utf8' },
  );
  return JSON.parse(output) as Record<string, string | number>;
}

describe('NFR-DATA-005 business dates follow America/Bogota', () => {
  it('NFR-DATA-005 uses the business zone America/Bogota', () => {
    expect(BUSINESS_TIME_ZONE).toBe('America/Bogota');
  });

  it.each([
    ['2026-12-08T04:59:59.999Z', '2026-12-07'],
    ['2026-12-08T05:00:00Z', '2026-12-08'],
    ['2026-12-01T04:59:59Z', '2026-11-30'],
    ['2027-01-01T04:59:59Z', '2026-12-31'],
    ['2027-01-01T05:00:00Z', '2027-01-01'],
    ['2028-03-01T04:59:59Z', '2028-02-29'],
  ])('NFR-DATA-005 the business date of %s is %s', (instant, expected) => {
    expect(businessDateOf(new Date(instant))).toBe(expected);
  });

  it.each([
    ['2026-12-08T04:59:00Z', '2026-12-07T23:59:00-05:00'],
    ['2026-12-08T05:00:00Z', '2026-12-08T00:00:00-05:00'],
    ['2026-12-08T05:00:00.250Z', '2026-12-08T00:00:00.250-05:00'],
    ['2026-12-08T05:00:00.007Z', '2026-12-08T00:00:00.007-05:00'],
    ['2027-01-01T04:59:59Z', '2026-12-31T23:59:59-05:00'],
  ])('NFR-DATA-005 sends %s to the API as %s', (instant, expected) => {
    expect(toApiInstant(new Date(instant))).toBe(expected);
  });

  it('NFR-DATA-005 the instant sent to the API keeps the same moment', () => {
    const instant = new Date('2026-12-08T04:59:59.123Z');
    expect(new Date(toApiInstant(instant)).getTime()).toBe(instant.getTime());
  });

  it.each([
    ['2026-12-08T04:59:00Z', '07/12/2026 23:59'],
    ['2026-12-08T05:00:00Z', '08/12/2026 00:00'],
    ['2026-12-08T17:05:00Z', '08/12/2026 12:05'],
  ])('NFR-DATA-005 shows %s as %s', (instant, expected) => {
    expect(formatBusinessDateTime(new Date(instant))).toBe(expected);
  });

  it.each([
    ['2026-12-07', '2026-12-07T05:00:00.000Z'],
    ['2026-12-31', '2026-12-31T05:00:00.000Z'],
    ['2028-02-29', '2028-02-29T05:00:00.000Z'],
  ])('NFR-DATA-005 the business day %s starts at %s', (date, expected) => {
    expect(startOfBusinessDay(date).toISOString()).toBe(expected);
  });

  it('NFR-DATA-005 the last millisecond before midnight belongs to the day and midnight to the next', () => {
    const nextDay = startOfBusinessDay('2026-12-08');
    expect(businessDateOf(new Date(nextDay.getTime() - 1))).toBe('2026-12-07');
    expect(businessDateOf(nextDay)).toBe('2026-12-08');
  });

  it.each(['2026-02-29', '2026-12-7', '07/12/2026', '2026-12-07T00:00:00-05:00', '', '2026-13-01'])(
    'NFR-DATA-005 rejects the business date "%s"',
    (date) => {
      expect(() => startOfBusinessDay(date)).toThrow(RangeError);
    },
  );

  it('NFR-DATA-005 rejects an invalid instant', () => {
    const invalid = new Date('not a date');
    expect(() => businessDateOf(invalid)).toThrow(RangeError);
    expect(() => toApiInstant(invalid)).toThrow(RangeError);
    expect(() => formatBusinessDateTime(invalid)).toThrow(RangeError);
  });

  // Jest gives each test file a copy of process.env, so changing TZ inside a test would not change
  // the zone of this process. Each zone runs the helper in its own Node process started with that TZ.
  describe.each([
    ['Asia/Tokyo', -540],
    ['America/Los_Angeles', 480],
    ['UTC', 0],
  ])('NFR-DATA-005 with the device in %s', (zone, expectedOffset) => {
    let result: Record<string, string | number>;

    beforeAll(() => {
      result = runHelperInZone(zone);
    });

    it('NFR-DATA-005 the device zone really changed', () => {
      expect(result['deviceZone']).toBe(zone);
      expect(result['deviceOffset']).toBe(expectedOffset);
    });

    it('NFR-DATA-005 shows and sends dates in the business zone', () => {
      expect(result['businessDate']).toBe('2026-12-07');
      expect(result['apiInstant']).toBe('2026-12-07T23:59:00-05:00');
      expect(result['shown']).toBe('07/12/2026 23:59');
      expect(result['dayStart']).toBe('2026-12-07T05:00:00.000Z');
    });
  });
});
