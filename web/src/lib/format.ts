/** "2027-01-15" -> "Jan 15, 2027", read as a local date (no timezone shift). */
export function formatDate(isoDate: string | null | undefined): string {
  if (!isoDate) return '';
  const [y, m, d] = isoDate.slice(0, 10).split('-').map(Number);
  if (!y || !m || !d) return isoDate;
  return new Date(y, m - 1, d).toLocaleDateString(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

/** Full timestamp ("2026-12-15T05:01:34Z") -> "Dec 15, 2026". */
export function formatInstant(instant: string | null | undefined): string {
  if (!instant) return '';
  return new Date(instant).toLocaleDateString(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

/** True once the deadline day has fully passed (same rule as the API). */
export function isPastDeadline(isoDate: string | null | undefined): boolean {
  if (!isoDate) return false;
  const [y, m, d] = isoDate.split('-').map(Number);
  const endOfDeadline = new Date(y, m - 1, d + 1);
  return Date.now() >= endOfDeadline.getTime();
}

export function titleCase(value: string): string {
  return value.charAt(0) + value.slice(1).toLowerCase();
}
