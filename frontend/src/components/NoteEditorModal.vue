<script setup>
import { computed, nextTick, ref, watch } from 'vue'
import { ApiError } from '../api/notes.js'
import { CONTENT_MAX, TITLE_MAX } from '../constants.js'

/**
 * Create / edit form in a native <dialog>. The browser gives us focus
 * trapping, Esc-to-close and a backdrop for free.
 *
 * The parent passes `save`, an async function that calls the API. If it
 * throws an ApiError with field errors, they are shown under the fields.
 */
const props = defineProps({
  open: { type: Boolean, required: true },
  /** null when creating; the note being edited otherwise */
  note: { type: Object, default: null },
  save: { type: Function, required: true },
})
// 'delete' only in edit mode; the parent asks for confirmation.
const emit = defineEmits(['close', 'delete'])

const dialog = ref(null)
const titleInput = ref(null)

const title = ref('')
const content = ref('')
const errors = ref({})
const formError = ref('')
const saving = ref(false)

const isEdit = computed(() => props.note !== null)
const titleTooLong = computed(() => title.value.trim().length > TITLE_MAX)
const contentTooLong = computed(() => content.value.length > CONTENT_MAX)

watch(
  () => props.open,
  async (open) => {
    if (open) {
      title.value = props.note?.title ?? ''
      content.value = props.note?.content ?? ''
      errors.value = {}
      formError.value = ''
      dialog.value.showModal()
      await nextTick()
      titleInput.value.focus()
    } else if (dialog.value?.open) {
      dialog.value.close()
    }
  },
)

/** Same rules and messages as the backend, checked before sending. */
function validate() {
  const found = {}
  if (!title.value.trim()) found.title = 'Title is required'
  else if (titleTooLong.value) found.title = `Title must be at most ${TITLE_MAX} characters`
  if (contentTooLong.value) found.content = `Content must be at most ${CONTENT_MAX} characters`
  errors.value = found
  return Object.keys(found).length === 0
}

async function submit() {
  if (saving.value || !validate()) return
  saving.value = true
  formError.value = ''
  try {
    await props.save({ title: title.value.trim(), content: content.value })
    emit('close')
  } catch (e) {
    if (e instanceof ApiError && Object.keys(e.fieldErrors).length > 0) {
      errors.value = e.fieldErrors
    } else {
      formError.value = e.message
    }
  } finally {
    saving.value = false
  }
}

function requestClose() {
  if (!saving.value) emit('close')
}

/** Ctrl+S / Cmd+S saves instead of opening the browser's "Save page" dialog. */
function onKeydown(event) {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 's') {
    event.preventDefault()
    submit()
  }
}

/** A click on the backdrop lands on the <dialog> itself, not on the panel inside it. */
function onDialogClick(event) {
  if (event.target === dialog.value) requestClose()
}
</script>

<template>
  <dialog
    ref="dialog"
    aria-labelledby="note-editor-title"
    class="m-auto w-[min(100%-2rem,40rem)] rounded-2xl bg-white p-0 shadow-2xl backdrop:bg-stone-900/40 backdrop:backdrop-blur-sm dark:bg-stone-900 dark:ring-1 dark:ring-white/10 dark:backdrop:bg-black/60"
    @cancel.prevent="requestClose"
    @click="onDialogClick"
    @keydown="onKeydown"
  >
    <form class="flex flex-col gap-5 p-6" novalidate @submit.prevent="submit">
      <h2 id="note-editor-title" class="text-lg font-semibold text-stone-900 dark:text-stone-100">
        {{ isEdit ? 'Edit note' : 'New note' }}
      </h2>

      <div>
        <div class="flex items-baseline justify-between">
          <label for="note-title" class="text-sm font-medium text-stone-700 dark:text-stone-300">Title</label>
          <span class="text-xs tabular-nums" :class="titleTooLong ? 'text-red-600 dark:text-red-400' : 'text-stone-400 dark:text-stone-500'">
            {{ title.trim().length }}/{{ TITLE_MAX }}
          </span>
        </div>
        <input
          id="note-title"
          ref="titleInput"
          v-model="title"
          type="text"
          autocomplete="off"
          placeholder="e.g. Shopping list"
          :aria-invalid="Boolean(errors.title)"
          aria-describedby="note-title-error"
          class="mt-1.5 w-full rounded-lg border border-stone-300 px-3 py-2 text-stone-900 outline-none transition focus:border-accent-500 focus:ring-3 focus:ring-accent-100 aria-invalid:border-red-400 dark:border-stone-700 dark:bg-stone-950 dark:text-stone-100 dark:focus:ring-accent-500/30"
        />
        <p v-if="errors.title" id="note-title-error" class="mt-1.5 text-sm text-red-600 dark:text-red-400">{{ errors.title }}</p>
      </div>

      <div>
        <div class="flex items-baseline justify-between">
          <label for="note-content" class="text-sm font-medium text-stone-700 dark:text-stone-300">Content</label>
          <span class="text-xs tabular-nums" :class="contentTooLong ? 'text-red-600 dark:text-red-400' : 'text-stone-400 dark:text-stone-500'">
            {{ content.length.toLocaleString() }}/{{ CONTENT_MAX.toLocaleString() }}
          </span>
        </div>
        <textarea
          id="note-content"
          v-model="content"
          rows="8"
          placeholder="Write anything…"
          :aria-invalid="Boolean(errors.content)"
          aria-describedby="note-content-error"
          class="mt-1.5 w-full resize-y rounded-lg border border-stone-300 px-3 py-2 text-stone-900 outline-none transition focus:border-accent-500 focus:ring-3 focus:ring-accent-100 aria-invalid:border-red-400 dark:border-stone-700 dark:bg-stone-950 dark:text-stone-100 dark:focus:ring-accent-500/30"
        ></textarea>
        <p v-if="errors.content" id="note-content-error" class="mt-1.5 text-sm text-red-600 dark:text-red-400">{{ errors.content }}</p>
      </div>

      <p v-if="formError" role="alert" class="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700 dark:bg-red-950/50 dark:text-red-300">{{ formError }}</p>

      <div class="flex items-center justify-end gap-3">
        <button
          v-if="isEdit"
          type="button"
          :disabled="saving"
          class="mr-auto rounded-lg px-3 py-2 text-sm font-medium text-red-600 transition hover:bg-red-50 disabled:opacity-60 dark:text-red-400 dark:hover:bg-red-950/50"
          @click="emit('delete')"
        >
          Delete
        </button>
        <span v-else class="mr-auto hidden text-xs text-stone-400 sm:inline dark:text-stone-500">Ctrl/⌘ + S to save</span>
        <button
          type="button"
          class="rounded-lg px-4 py-2 text-sm font-medium text-stone-600 transition hover:bg-stone-100 dark:text-stone-300 dark:hover:bg-stone-800"
          @click="requestClose"
        >
          Cancel
        </button>
        <button
          type="submit"
          :disabled="saving"
          class="rounded-lg bg-accent-600 px-4 py-2 text-sm font-medium text-white shadow-sm transition hover:bg-accent-700 disabled:cursor-wait disabled:opacity-60"
        >
          {{ saving ? 'Saving…' : isEdit ? 'Save changes' : 'Create note' }}
        </button>
      </div>
    </form>
  </dialog>
</template>
