const formatter = new Intl.RelativeTimeFormat('en', { numeric: 'auto' })

// Largest unit first; each entry is [unit, seconds in that unit].
const UNITS = [
  ['year', 365 * 24 * 3600],
  ['month', 30 * 24 * 3600],
  ['week', 7 * 24 * 3600],
  ['day', 24 * 3600],
  ['hour', 3600],
  ['minute', 60],
]

/**
 * "2026-12-12T08:00:00Z" → "2 hours ago", "yesterday", "just now", ...
 * `now` is a parameter so tests don't depend on the real clock.
 */
export function timeAgo(isoString, now = Date.now()) {
  const seconds = Math.round((new Date(isoString).getTime() - now) / 1000)
  for (const [unit, unitSeconds] of UNITS) {
    if (Math.abs(seconds) >= unitSeconds) {
      return formatter.format(Math.round(seconds / unitSeconds), unit)
    }
  }
  return 'just now'
}
