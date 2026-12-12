<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useNotes } from './composables/useNotes.js'
import { useConfirm } from './composables/useConfirm.js'
import { useToasts } from './composables/useToasts.js'
import { useDeleteNote } from './composables/useDeleteNote.js'
import NoteCard from './components/NoteCard.vue'
import NoteEditorModal from './components/NoteEditorModal.vue'
import ConfirmDialog from './components/ConfirmDialog.vue'
import ToastStack from './components/ToastStack.vue'

const { notes, loading, error, load, create, update, remove } = useNotes()
const { request: confirmRequest, confirm, answer } = useConfirm()
const toast = useToasts()
const deleteNote = useDeleteNote({ confirm, remove, toast })

// ---- Search and sort --------------------------------------------------------

const SORT_OPTIONS = [
  { value: 'updatedAt,desc', label: 'Last updated' },
  { value: 'createdAt,desc', label: 'Date created' },
  { value: 'title,asc', label: 'Title A–Z' },
]
const DEFAULT_SORT = SORT_OPTIONS[0].value

const query = ref('')
const sort = ref(DEFAULT_SORT)
const searching = computed(() => query.value.trim() !== '')

function reload() {
  return load(query.value, sort.value)
}

// Wait until typing pauses for 300 ms, so one search runs instead of one per key.
let searchTimer
watch(query, () => {
  clearTimeout(searchTimer)
  searchTimer = setTimeout(reload, 300)
})
watch(sort, reload)

onMounted(reload)

// ---- Create / edit ----------------------------------------------------------

const editorOpen = ref(false)
const editingNote = ref(null) // null = creating a new note

function openNew() {
  editingNote.value = null
  editorOpen.value = true
}

function openEdit(note) {
  editingNote.value = note
  editorOpen.value = true
}

/** Passed to the editor; throws on failure so the editor can show the errors. */
async function saveNote(fields) {
  const editing = editingNote.value
  if (editing) await update(editing.id, fields)
  else await create(fields)

  // useNotes puts a saved note at the top, which is right for the default view.
  // While searching or sorting differently it may not belong there (or match
  // at all), so ask the server for the correct list instead.
  if (searching.value || sort.value !== DEFAULT_SORT) await reload()

  toast.success(editing ? 'Note saved' : 'Note created')
}

// ---- Delete -----------------------------------------------------------------

async function onDelete(note) {
  const deleted = await deleteNote(note)
  // Deleted from inside the editor: close it, the note is gone.
  if (deleted && editingNote.value?.id === note.id) editorOpen.value = false
}

// ---- Animation ----------------------------------------------------------------

/**
 * A leaving card is taken out of the grid (position: absolute) so the others
 * can glide into the gap straight away. Pin its size and place first,
 * otherwise it would shrink to its text while fading out.
 */
function freezeLeavingCard(el) {
  const { offsetTop, offsetLeft, offsetWidth, offsetHeight } = el
  Object.assign(el.style, {
    position: 'absolute',
    top: `${offsetTop}px`,
    left: `${offsetLeft}px`,
    width: `${offsetWidth}px`,
    height: `${offsetHeight}px`,
  })
}
</script>

<template>
  <div class="min-h-screen">
    <header class="border-b border-stone-200/70 bg-linear-to-br from-accent-100/80 via-accent-50/40 to-paper dark:border-stone-800 dark:from-accent-950/70 dark:via-stone-950 dark:to-stone-950">
      <div class="mx-auto max-w-6xl px-4 py-6 sm:px-6">
        <div class="flex items-center justify-between gap-4">
          <div>
            <h1 class="text-2xl font-bold tracking-tight text-stone-900 dark:text-stone-100">🗂️ Notes</h1>
            <!-- Hidden on error: "0 notes" would be wrong, the count is unknown -->
            <p v-if="!error" class="mt-0.5 text-sm text-stone-500 dark:text-stone-400">
              {{ notes.length }} {{ notes.length === 1 ? 'note' : 'notes' }}{{ searching ? ' found' : '' }}
            </p>
          </div>
          <button
            type="button"
            class="rounded-xl bg-accent-600 px-4 py-2.5 text-sm font-medium text-white shadow-sm transition hover:bg-accent-700 hover:shadow-md"
            @click="openNew"
          >
            + New note
          </button>
        </div>

        <div class="mt-5 flex flex-col gap-3 sm:flex-row">
          <div class="relative flex-1">
            <svg class="pointer-events-none absolute top-1/2 left-3.5 size-4 -translate-y-1/2 text-stone-400 dark:text-stone-500" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true">
              <circle cx="11" cy="11" r="7" />
              <path d="m20 20-3.5-3.5" />
            </svg>
            <input
              v-model="query"
              type="search"
              aria-label="Search notes"
              placeholder="Search titles and content…"
              class="w-full rounded-xl border border-stone-300 bg-white py-2.5 pr-10 pl-10 text-sm text-stone-900 outline-none transition focus:border-accent-500 focus:ring-3 focus:ring-accent-100 dark:border-stone-700 dark:bg-stone-900 dark:text-stone-100 dark:focus:ring-accent-500/30 [&::-webkit-search-cancel-button]:appearance-none"
            />
            <button
              v-if="query"
              type="button"
              aria-label="Clear search"
              class="absolute top-1/2 right-2 -translate-y-1/2 rounded-lg p-1.5 text-stone-400 transition hover:bg-stone-100 hover:text-stone-700 dark:text-stone-500 dark:hover:bg-stone-800 dark:hover:text-stone-200"
              @click="query = ''"
            >
              <svg class="size-4" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true">
                <path d="M6 6l12 12M18 6 6 18" />
              </svg>
            </button>
          </div>

          <label class="flex items-center gap-2 text-sm text-stone-500 dark:text-stone-400">
            <span class="shrink-0">Sort by</span>
            <!-- The browser's own arrow ignores padding and sits on the border,
                 so it's hidden (appearance-none) and a drawn chevron is used instead. -->
            <span class="relative w-full sm:w-auto">
              <select
                v-model="sort"
                class="w-full appearance-none rounded-xl border border-stone-300 bg-white py-2.5 pr-10 pl-3 text-sm text-stone-900 outline-none transition focus:border-accent-500 focus:ring-3 focus:ring-accent-100 dark:border-stone-700 dark:bg-stone-900 dark:text-stone-100 dark:focus:ring-accent-500/30"
              >
                <option v-for="option in SORT_OPTIONS" :key="option.value" :value="option.value">
                  {{ option.label }}
                </option>
              </select>
              <svg class="pointer-events-none absolute top-1/2 right-3.5 size-4 -translate-y-1/2 text-stone-400 dark:text-stone-500" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
                <path d="m6 9 6 6 6-6" />
              </svg>
            </span>
          </label>
        </div>
      </div>
    </header>

    <main class="mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <!-- Couldn't load -->
      <div
        v-if="error"
        role="alert"
        class="mb-6 flex items-center justify-between gap-4 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700 dark:border-red-900 dark:bg-red-950/40 dark:text-red-300"
      >
        <span>{{ error }}</span>
        <button type="button" class="font-medium underline underline-offset-2" @click="reload()">Try again</button>
      </div>

      <!-- First load: placeholder cards -->
      <div
        v-if="loading && notes.length === 0"
        class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4"
        aria-busy="true"
        aria-label="Loading notes"
      >
        <div v-for="n in 4" :key="n" class="h-40 animate-pulse rounded-2xl bg-stone-200/60 dark:bg-stone-800/60"></div>
      </div>

      <!-- Searched, nothing matched -->
      <div v-else-if="!error && notes.length === 0 && searching" class="py-20 text-center">
        <p class="text-5xl">🔍</p>
        <h2 class="mt-4 text-lg font-semibold break-words text-stone-800 dark:text-stone-200">No notes match “{{ query.trim() }}”</h2>
        <p class="mt-1 text-sm text-stone-500 dark:text-stone-400">Try a different word, or clear the search.</p>
        <button
          type="button"
          class="mt-6 rounded-xl border border-stone-300 bg-white px-4 py-2.5 text-sm font-medium text-stone-700 transition hover:bg-stone-50 dark:border-stone-700 dark:bg-stone-900 dark:text-stone-200 dark:hover:bg-stone-800"
          @click="query = ''"
        >
          Clear search
        </button>
      </div>

      <!-- Loaded, but nothing there -->
      <div v-else-if="!error && notes.length === 0" class="py-20 text-center">
        <p class="text-5xl">📝</p>
        <h2 class="mt-4 text-lg font-semibold text-stone-800 dark:text-stone-200">No notes yet</h2>
        <p class="mt-1 text-sm text-stone-500 dark:text-stone-400">Your notes will show up here.</p>
        <button
          type="button"
          class="mt-6 rounded-xl bg-accent-600 px-4 py-2.5 text-sm font-medium text-white shadow-sm transition hover:bg-accent-700"
          @click="openNew"
        >
          Create your first note
        </button>
      </div>

      <!-- The notes (faded while a new search or sort is loading) -->
      <TransitionGroup
        v-else
        tag="ul"
        name="card"
        appear
        class="relative grid gap-4 transition-opacity sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4"
        :class="{ 'opacity-60': loading }"
        :aria-busy="loading"
        @before-leave="freezeLeavingCard"
      >
        <li v-for="note in notes" :key="note.id">
          <NoteCard :note="note" @open="openEdit(note)" @delete="onDelete(note)" />
        </li>
      </TransitionGroup>
    </main>

    <NoteEditorModal
      :open="editorOpen"
      :note="editingNote"
      :save="saveNote"
      @close="editorOpen = false"
      @delete="onDelete(editingNote)"
    />
    <ConfirmDialog :request="confirmRequest" @answer="answer" />
    <ToastStack :toasts="toast.toasts.value" @dismiss="toast.dismiss" />
  </div>
</template>
