import { describe, expect, it, vi } from 'vitest'
import { useNotes } from './useNotes.js'
import { ApiError } from '../api/notes.js'

const note = (id, title = `Note ${id}`) => ({ id, title, content: '', createdAt: 'x', updatedAt: 'x' })

/** A fake API: every method is a Vitest mock we can control per test. */
function fakeApi(overrides = {}) {
  return {
    list: vi.fn().mockResolvedValue([]),
    create: vi.fn(),
    update: vi.fn(),
    remove: vi.fn().mockResolvedValue(null),
    ...overrides,
  }
}

/** A promise we resolve by hand, to control the order responses arrive in. */
function deferred() {
  let resolve
  const promise = new Promise((r) => (resolve = r))
  return { promise, resolve }
}

describe('useNotes', () => {
  it('load() fills notes and toggles loading', async () => {
    const api = fakeApi({ list: vi.fn().mockResolvedValue([note(1), note(2)]) })
    const { notes, loading, load } = useNotes(api)

    const pending = load()
    expect(loading.value).toBe(true)
    await pending

    expect(loading.value).toBe(false)
    expect(notes.value.map((n) => n.id)).toEqual([1, 2])
  })

  it('load() trims the search text before sending it', async () => {
    const api = fakeApi()
    const { load } = useNotes(api)

    await load('  milk  ')

    expect(api.list).toHaveBeenCalledWith({ q: 'milk' })
  })

  it('load() passes the sort order when one is given', async () => {
    const api = fakeApi()
    const { load } = useNotes(api)

    await load('', 'title,asc')

    expect(api.list).toHaveBeenCalledWith({ q: '', sort: 'title,asc' })
  })

  it('load() stores the error message instead of throwing', async () => {
    const api = fakeApi({ list: vi.fn().mockRejectedValue(new ApiError(0, 'Cannot reach the server.')) })
    const { error, loading, load } = useNotes(api)

    await load()

    expect(error.value).toBe('Cannot reach the server.')
    expect(loading.value).toBe(false)
  })

  it('load() ignores a slow older response that arrives after a newer one', async () => {
    const slow = deferred()
    const fast = deferred()
    const api = fakeApi({ list: vi.fn().mockReturnValueOnce(slow.promise).mockReturnValueOnce(fast.promise) })
    const { notes, loading, load } = useNotes(api)

    const first = load('a') // user typed "a"...
    const second = load('ab') // ...then "ab" before the first answer came back

    fast.resolve([note(2, 'ab result')])
    await second
    slow.resolve([note(1, 'a result')])
    await first

    expect(notes.value.map((n) => n.title)).toEqual(['ab result'])
    expect(loading.value).toBe(false)
  })

  it('create() trims the title and puts the new note first', async () => {
    const api = fakeApi({
      list: vi.fn().mockResolvedValue([note(1)]),
      create: vi.fn().mockResolvedValue(note(9, 'Fresh')),
    })
    const { notes, load, create } = useNotes(api)
    await load()

    await create({ title: '  Fresh  ', content: 'hi' })

    expect(api.create).toHaveBeenCalledWith({ title: 'Fresh', content: 'hi' })
    expect(notes.value.map((n) => n.id)).toEqual([9, 1])
  })

  it('create() rethrows API errors so the form can show them, and changes nothing', async () => {
    const apiError = new ApiError(400, 'Validation failed', { title: 'Title is required' })
    const api = fakeApi({ list: vi.fn().mockResolvedValue([note(1)]), create: vi.fn().mockRejectedValue(apiError) })
    const { notes, load, create } = useNotes(api)
    await load()

    await expect(create({ title: 'x', content: '' })).rejects.toBe(apiError)
    expect(notes.value.map((n) => n.id)).toEqual([1])
  })

  it('update() replaces the note and moves it to the top', async () => {
    const api = fakeApi({
      list: vi.fn().mockResolvedValue([note(1), note(2), note(3)]),
      update: vi.fn().mockResolvedValue(note(3, 'Edited')),
    })
    const { notes, load, update } = useNotes(api)
    await load()

    await update(3, { title: ' Edited ', content: '' })

    expect(api.update).toHaveBeenCalledWith(3, { title: 'Edited', content: '' })
    expect(notes.value.map((n) => `${n.id}:${n.title}`)).toEqual(['3:Edited', '1:Note 1', '2:Note 2'])
  })

  it('remove() deletes the note from the list', async () => {
    const api = fakeApi({ list: vi.fn().mockResolvedValue([note(1), note(2)]) })
    const { notes, load, remove } = useNotes(api)
    await load()

    await remove(1)

    expect(api.remove).toHaveBeenCalledWith(1)
    expect(notes.value.map((n) => n.id)).toEqual([2])
  })

  it('remove() keeps the note if the API call fails', async () => {
    const api = fakeApi({
      list: vi.fn().mockResolvedValue([note(1)]),
      remove: vi.fn().mockRejectedValue(new ApiError(404, 'Note 1 not found')),
    })
    const { notes, load, remove } = useNotes(api)
    await load()

    await expect(remove(1)).rejects.toThrow('Note 1 not found')
    expect(notes.value.map((n) => n.id)).toEqual([1])
  })
})
