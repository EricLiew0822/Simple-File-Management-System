// Thin wrapper around fetch for the Spring Boot notes API.
// Every failure, whether network down, 400, 404 or 500, comes out as an ApiError,
// so components only need one try/catch shape.

const BASE_URL = (import.meta.env.VITE_API_URL ?? 'http://localhost:8080').replace(/\/$/, '')

export class ApiError extends Error {
  /**
   * @param {number} status       HTTP status, or 0 when the server couldn't be reached
   * @param {string} message      human-readable message from the server
   * @param {Record<string,string>} fieldErrors  e.g. { title: 'Title is required' }
   */
  constructor(status, message, fieldErrors = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

async function request(path, { method = 'GET', body } = {}) {
  let response
  try {
    response = await fetch(`${BASE_URL}${path}`, {
      method,
      headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'Cannot reach the server. Please check your connection and try again.')
  }

  if (response.status === 204) return null

  // The backend always sends JSON, but don't crash if a proxy sends HTML.
  const data = await response.json().catch(() => null)

  if (!response.ok) {
    throw new ApiError(
      response.status,
      data?.message ?? `Request failed (${response.status})`,
      data?.fieldErrors ?? {},
    )
  }
  return data
}

export const notesApi = {
  /** GET /api/notes?q=&sort= */
  list({ q, sort } = {}) {
    const params = new URLSearchParams()
    if (q) params.set('q', q)
    if (sort) params.set('sort', sort)
    const query = params.toString()
    return request(`/api/notes${query ? `?${query}` : ''}`)
  },

  get: (id) => request(`/api/notes/${id}`),

  create: (note) => request('/api/notes', { method: 'POST', body: note }),

  update: (id, note) => request(`/api/notes/${id}`, { method: 'PUT', body: note }),

  remove: (id) => request(`/api/notes/${id}`, { method: 'DELETE' }),
}
