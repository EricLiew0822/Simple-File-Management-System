import { ref, readonly } from 'vue'
import { notesApi } from '../api/notes.js'

/**
 * All note state and actions in one place.
 *
 * Components read `notes`, `loading` and `error` (read-only, so only this
 * file can change them) and call load / create / update / remove.
 *
 * `api` is a parameter so tests can pass a fake instead of real HTTP calls.
 */
export function useNotes(api = notesApi) {
  const notes = ref([])
  const loading = ref(false)
  const error = ref(null)

  // If the user searches "a" then quickly "ab", the "a" response may arrive
  // last. Each load gets a number, and only the newest one may update state.
  let latestLoad = 0

  /** `sort` is e.g. 'title,asc'; left out, the API's default (newest edit first) applies. */
  async function load(query = '', sort = '') {
    const thisLoad = ++latestLoad
    loading.value = true
    error.value = null
    try {
      const result = await api.list(sort ? { q: query.trim(), sort } : { q: query.trim() })
      if (thisLoad === latestLoad) notes.value = result
    } catch (e) {
      if (thisLoad === latestLoad) error.value = e.message
    } finally {
      if (thisLoad === latestLoad) loading.value = false
    }
  }

  /** Throws ApiError on failure so the form can show field errors. */
  async function create({ title, content }) {
    const created = await api.create({ title: title.trim(), content })
    // Newest first, matching the API's default sort.
    notes.value = [created, ...notes.value]
    return created
  }

  /** Throws ApiError on failure. The edited note moves to the top. */
  async function update(id, { title, content }) {
    const updated = await api.update(id, { title: title.trim(), content })
    notes.value = [updated, ...notes.value.filter((n) => n.id !== id)]
    return updated
  }

  /** Throws ApiError on failure. */
  async function remove(id) {
    await api.remove(id)
    notes.value = notes.value.filter((n) => n.id !== id)
  }

  return {
    notes: readonly(notes),
    loading: readonly(loading),
    error: readonly(error),
    load,
    create,
    update,
    remove,
  }
}
