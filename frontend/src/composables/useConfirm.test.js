import { describe, expect, it } from 'vitest'
import { useConfirm } from './useConfirm.js'

describe('useConfirm', () => {
  it('shows the question and resolves true when the user confirms', async () => {
    const { request, confirm, answer } = useConfirm()

    const result = confirm({ title: 'Delete?', message: 'Gone for good', confirmLabel: 'Delete' })
    expect(request.value).toEqual({ title: 'Delete?', message: 'Gone for good', confirmLabel: 'Delete' })

    answer(true)
    expect(await result).toBe(true)
    expect(request.value).toBeNull()
  })

  it('resolves false when the user cancels', async () => {
    const { confirm, answer } = useConfirm()

    const result = confirm({ title: 'Delete?' })
    answer(false)

    expect(await result).toBe(false)
  })

  it('a new question cancels the one still open', async () => {
    const { request, confirm, answer } = useConfirm()

    const first = confirm({ title: 'First?' })
    const second = confirm({ title: 'Second?' })

    expect(await first).toBe(false)
    expect(request.value.title).toBe('Second?')
    answer(true)
    expect(await second).toBe(true)
  })

  it('answer() with nothing open does nothing', () => {
    const { request, answer } = useConfirm()
    expect(() => answer(true)).not.toThrow()
    expect(request.value).toBeNull()
  })
})
