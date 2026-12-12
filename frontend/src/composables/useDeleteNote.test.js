import { describe, expect, it, vi } from 'vitest'
import { useDeleteNote } from './useDeleteNote.js'
import { useConfirm } from './useConfirm.js'
import { useNotes } from './useNotes.js'
import { ApiError } from '../api/notes.js'

const note = { id: 7, title: 'Groceries' }

function fakeToast() {
  return { success: vi.fn(), error: vi.fn() }
}

describe('useDeleteNote', () => {
  it('asks first, then deletes and says so when the user confirms', async () => {
    const confirm = vi.fn().mockResolvedValue(true)
    const remove = vi.fn().mockResolvedValue()
    const toast = fakeToast()

    const deleted = await useDeleteNote({ confirm, remove, toast })(note)

    expect(confirm).toHaveBeenCalledWith(expect.objectContaining({ confirmLabel: 'Delete' }))
    expect(confirm.mock.calls[0][0].message).toContain('Groceries')
    expect(remove).toHaveBeenCalledWith(7)
    expect(toast.success).toHaveBeenCalledWith('Note deleted')
    expect(deleted).toBe(true)
  })

  it('does not delete when the user cancels', async () => {
    const remove = vi.fn()
    const toast = fakeToast()

    const deleted = await useDeleteNote({ confirm: vi.fn().mockResolvedValue(false), remove, toast })(note)

    expect(remove).not.toHaveBeenCalled()
    expect(toast.success).not.toHaveBeenCalled()
    expect(deleted).toBe(false)
  })

  it('shows the error when the delete fails', async () => {
    const remove = vi.fn().mockRejectedValue(new ApiError(404, 'Note 7 not found'))
    const toast = fakeToast()

    const deleted = await useDeleteNote({ confirm: vi.fn().mockResolvedValue(true), remove, toast })(note)

    expect(toast.error).toHaveBeenCalledWith('Note 7 not found')
    expect(deleted).toBe(false)
  })

  it('full flow: the note stays in the list until the user confirms', async () => {
    const api = {
      list: vi.fn().mockResolvedValue([note, { id: 8, title: 'Keep me' }]),
      remove: vi.fn().mockResolvedValue(null),
    }
    const { notes, load, remove } = useNotes(api)
    const { request, confirm, answer } = useConfirm()
    await load()

    const pending = useDeleteNote({ confirm, remove, toast: fakeToast() })(note)

    // The dialog is showing and nothing has been deleted yet.
    expect(request.value.title).toBe('Delete this note?')
    expect(api.remove).not.toHaveBeenCalled()
    expect(notes.value).toHaveLength(2)

    answer(true)
    await pending

    expect(api.remove).toHaveBeenCalledWith(7)
    expect(notes.value.map((n) => n.id)).toEqual([8])
  })
})
