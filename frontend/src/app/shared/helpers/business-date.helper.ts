// NFR-DATA-005: dates of the business in the fixed zone America/Bogota, whatever the zone of the
// device. Every function receives the instant; none reads the current time.

export const BUSINESS_TIME_ZONE = 'America/Bogota';

const BUSINESS_DATE_FORMAT = /^(\d{4})-(\d{2})-(\d{2})$/;
const MILLISECONDS_PER_MINUTE = 60_000;

const partsFormat = new Intl.DateTimeFormat('en-US', {
  timeZone: BUSINESS_TIME_ZONE,
  year: 'numeric',
  month: '2-digit',
  day: '2-digit',
  hour: '2-digit',
  minute: '2-digit',
  second: '2-digit',
  hourCycle: 'h23',
  timeZoneName: 'longOffset',
});

interface BusinessParts {
  readonly year: string;
  readonly month: string;
  readonly day: string;
  readonly hour: string;
  readonly minute: string;
  readonly second: string;
  /** Offset from UTC, for example "-05:00". */
  readonly offset: string;
}

function requireValid(instant: Date): Date {
  if (Number.isNaN(instant.getTime())) {
    throw new RangeError('Invalid instant');
  }
  return instant;
}

/** Splits an instant into its date, time and offset in the business zone. */
function businessParts(instant: Date): BusinessParts {
  const parts = Object.fromEntries(
    partsFormat.formatToParts(requireValid(instant)).map((part) => [part.type, part.value]),
  );
  // Intl writes "GMT-05:00" in America/Bogota and only "GMT" in a zone at UTC; appending "+00:00"
  // and keeping the 6 characters after "GMT" gives "-05:00" or "+00:00".
  const offset = `${parts['timeZoneName']}+00:00`.slice(3, 9);
  return {
    year: parts['year'],
    month: parts['month'],
    day: parts['day'],
    hour: parts['hour'],
    minute: parts['minute'],
    second: parts['second'],
    offset,
  };
}

/** Offset of the business zone at an instant, in minutes east of UTC (-300 in Bogota). */
function offsetMinutes(instant: Date): number {
  const { year, month, day, hour, minute, second } = businessParts(instant);
  const wallClockAsUtc = Date.UTC(+year, +month - 1, +day, +hour, +minute, +second);
  const instantToTheSecond = Math.floor(instant.getTime() / 1000) * 1000;
  return (wallClockAsUtc - instantToTheSecond) / MILLISECONDS_PER_MINUTE;
}

/** Business date of an instant, written as the API expects it: "2026-12-07". */
export function businessDateOf(instant: Date): string {
  const { year, month, day } = businessParts(instant);
  return `${year}-${month}-${day}`;
}

/** Date and time of an instant in the business zone, for people: "07/12/2026 23:59". */
export function formatBusinessDateTime(instant: Date): string {
  const { year, month, day, hour, minute } = businessParts(instant);
  return `${day}/${month}/${year} ${hour}:${minute}`;
}

/** Instant for the API with the offset of the business zone: "2026-12-07T23:59:00-05:00". */
export function toApiInstant(instant: Date): string {
  const { year, month, day, hour, minute, second, offset } = businessParts(instant);
  const milliseconds = instant.getUTCMilliseconds();
  const fraction = milliseconds === 0 ? '' : `.${String(milliseconds).padStart(3, '0')}`;
  return `${year}-${month}-${day}T${hour}:${minute}:${second}${fraction}${offset}`;
}

/** First instant of a business day ("2026-12-07"): 00:00 in the business zone. */
export function startOfBusinessDay(date: string): Date {
  const match = BUSINESS_DATE_FORMAT.exec(date);
  if (match === null) {
    throw new RangeError(`Invalid business date "${date}": expected yyyy-MM-dd`);
  }
  const [year, month, day] = match.slice(1).map(Number);
  const midnightUtc = Date.UTC(year, month - 1, day);
  const check = new Date(midnightUtc);
  if (
    check.getUTCFullYear() !== year ||
    check.getUTCMonth() !== month - 1 ||
    check.getUTCDate() !== day
  ) {
    throw new RangeError(`Invalid business date "${date}": the day does not exist`);
  }
  const guess = new Date(midnightUtc - offsetMinutes(check) * MILLISECONDS_PER_MINUTE);
  return new Date(midnightUtc - offsetMinutes(guess) * MILLISECONDS_PER_MINUTE);
}
