import { describe, expect, it } from 'vitest'
import { timeAgo } from './timeAgo.js'

const NOW = Date.parse('2026-12-12T12:00:00Z')

describe('timeAgo', () => {
  it.each([
    ['2026-12-12T11:59:30Z', 'just now'],
    ['2026-12-12T11:55:00Z', '5 minutes ago'],
    ['2026-12-12T10:00:00Z', '2 hours ago'],
    ['2026-12-11T12:00:00Z', 'yesterday'],
    ['2026-12-05T12:00:00Z', 'last week'],
    ['2025-12-12T12:00:00Z', 'last year'],
  ])('%s → %s', (iso, expected) => {
    expect(timeAgo(iso, NOW)).toBe(expected)
  })
})
