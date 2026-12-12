import { afterEach, describe, expect, it, vi } from 'vitest'
import { ApiError, notesApi } from './notes.js'

/** Replace the global fetch with one that returns the given response. */
function mockFetch(status, body) {
  const fetchMock = vi.fn().mockResolvedValue({
    ok: status >= 200 && status < 300,
    status,
    json: () => (body === undefined ? Promise.reject(new Error('no body')) : Promise.resolve(body)),
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

afterEach(() => vi.unstubAllGlobals())

describe('notesApi', () => {
  it('list() calls GET /api/notes and returns the JSON', async () => {
    const fetchMock = mockFetch(200, [{ id: 1, title: 'A' }])

    await expect(notesApi.list()).resolves.toEqual([{ id: 1, title: 'A' }])
    expect(fetchMock).toHaveBeenCalledWith('http://localhost:8080/api/notes', expect.objectContaining({ method: 'GET' }))
  })

  it('list() adds search and sort as query parameters', async () => {
    const fetchMock = mockFetch(200, [])

    await notesApi.list({ q: 'milk & eggs', sort: 'title,asc' })

    expect(fetchMock.mock.calls[0][0]).toBe('http://localhost:8080/api/notes?q=milk+%26+eggs&sort=title%2Casc')
  })

  it('create() sends JSON with a POST', async () => {
    const fetchMock = mockFetch(201, { id: 5, title: 'New' })

    await notesApi.create({ title: 'New', content: 'x' })

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('http://localhost:8080/api/notes')
    expect(options.method).toBe('POST')
    expect(options.headers).toEqual({ 'Content-Type': 'application/json' })
    expect(JSON.parse(options.body)).toEqual({ title: 'New', content: 'x' })
  })

  it('remove() returns null on 204 No Content', async () => {
    const fetchMock = mockFetch(204)

    await expect(notesApi.remove(3)).resolves.toBeNull()
    expect(fetchMock.mock.calls[0]).toEqual(['http://localhost:8080/api/notes/3', expect.objectContaining({ method: 'DELETE' })])
  })

  it('turns a 400 into an ApiError with the field errors', async () => {
    mockFetch(400, { status: 400, message: 'Validation failed', fieldErrors: { title: 'Title is required' } })

    const error = await notesApi.create({ title: '' }).catch((e) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(400)
    expect(error.message).toBe('Validation failed')
    expect(error.fieldErrors).toEqual({ title: 'Title is required' })
  })

  it('still gives a useful error when the body is not JSON', async () => {
    mockFetch(502)

    const error = await notesApi.list().catch((e) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error.message).toBe('Request failed (502)')
    expect(error.fieldErrors).toEqual({})
  })

  it('reports status 0 when the server cannot be reached', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

    const error = await notesApi.list().catch((e) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(0)
    expect(error.message).toMatch(/Cannot reach the server/)
  })
})
