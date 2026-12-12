import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { useToasts } from './useToasts.js'

describe('useToasts', () => {
  beforeEach(() => vi.useFakeTimers())
  afterEach(() => vi.useRealTimers())

  it('success() shows a toast that disappears after 3 seconds', () => {
    const { toasts, success } = useToasts()

    success('Note saved')
    expect(toasts.value).toEqual([{ id: 1, message: 'Note saved', type: 'success' }])

    vi.advanceTimersByTime(2999)
    expect(toasts.value).toHaveLength(1)
    vi.advanceTimersByTime(1)
    expect(toasts.value).toHaveLength(0)
  })

  it('error() stays for 5 seconds', () => {
    const { toasts, error } = useToasts()

    error('Cannot reach the server.')
    vi.advanceTimersByTime(3000)
    expect(toasts.value[0]).toMatchObject({ type: 'error', message: 'Cannot reach the server.' })
    vi.advanceTimersByTime(2000)
    expect(toasts.value).toHaveLength(0)
  })

  it('dismiss() removes only that toast', () => {
    const { toasts, success, dismiss } = useToasts()

    const first = success('one')
    success('two')
    dismiss(first)

    expect(toasts.value.map((t) => t.message)).toEqual(['two'])
  })
})
