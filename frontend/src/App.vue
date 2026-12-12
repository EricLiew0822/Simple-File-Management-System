<script setup>
import { onMounted, ref } from 'vue'
import { useNotes } from './composables/useNotes.js'
import NoteCard from './components/NoteCard.vue'
import NoteEditorModal from './components/NoteEditorModal.vue'

const { notes, loading, error, load, create } = useNotes()

const editorOpen = ref(false)

onMounted(() => load())
</script>

<template>
  <div class="min-h-screen">
    <header class="border-b border-stone-200/70 bg-linear-to-br from-accent-50 via-paper to-paper">
      <div class="mx-auto flex max-w-6xl items-center justify-between gap-4 px-4 py-6 sm:px-6">
        <div>
          <h1 class="text-2xl font-bold tracking-tight text-stone-900">🗂️ Notes</h1>
          <!-- Hidden on error: "0 notes" would be wrong, the count is unknown -->
          <p v-if="!error" class="mt-0.5 text-sm text-stone-500">
            {{ notes.length }} {{ notes.length === 1 ? 'note' : 'notes' }}
          </p>
        </div>
        <button
          type="button"
          class="rounded-xl bg-accent-600 px-4 py-2.5 text-sm font-medium text-white shadow-sm transition hover:bg-accent-700 hover:shadow-md"
          @click="editorOpen = true"
        >
          + New note
        </button>
      </div>
    </header>

    <main class="mx-auto max-w-6xl px-4 py-8 sm:px-6">
      <!-- Couldn't load -->
      <div
        v-if="error"
        role="alert"
        class="mb-6 flex items-center justify-between gap-4 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700"
      >
        <span>{{ error }}</span>
        <button type="button" class="font-medium underline underline-offset-2" @click="load()">Try again</button>
      </div>

      <!-- First load: placeholder cards -->
      <div
        v-if="loading && notes.length === 0"
        class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4"
        aria-busy="true"
        aria-label="Loading notes"
      >
        <div v-for="n in 4" :key="n" class="h-40 animate-pulse rounded-2xl bg-stone-200/60"></div>
      </div>

      <!-- Loaded, but nothing there -->
      <div v-else-if="!error && notes.length === 0" class="py-20 text-center">
        <p class="text-5xl">📝</p>
        <h2 class="mt-4 text-lg font-semibold text-stone-800">No notes yet</h2>
        <p class="mt-1 text-sm text-stone-500">Your notes will show up here.</p>
        <button
          type="button"
          class="mt-6 rounded-xl bg-accent-600 px-4 py-2.5 text-sm font-medium text-white shadow-sm transition hover:bg-accent-700"
          @click="editorOpen = true"
        >
          Create your first note
        </button>
      </div>

      <!-- The notes -->
      <ul v-else class="grid gap-4 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
        <li v-for="note in notes" :key="note.id">
          <NoteCard :note="note" />
        </li>
      </ul>
    </main>

    <NoteEditorModal :open="editorOpen" :save="create" @close="editorOpen = false" />
  </div>
</template>
