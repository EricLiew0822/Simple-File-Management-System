<script setup>
import { timeAgo } from '../utils/timeAgo.js'

defineProps({
  note: { type: Object, required: true },
})
const emit = defineEmits(['open', 'delete'])
</script>

<template>
  <!--
    The whole card opens the editor: the title button's ::after stretches over
    the card. A button can't contain another button, so the delete button sits
    beside it, raised above that overlay (z-10).
  -->
  <article
    class="group relative flex h-full flex-col rounded-2xl border border-stone-200/80 bg-white p-5 shadow-sm transition duration-200 focus-within:ring-3 focus-within:ring-accent-100 hover:-translate-y-0.5 hover:shadow-md dark:border-stone-800 dark:bg-stone-900 dark:shadow-none dark:focus-within:ring-accent-500/30 dark:hover:border-stone-700"
  >
    <h2 class="pr-8 font-semibold break-words text-stone-900 dark:text-stone-100">
      <button
        type="button"
        class="line-clamp-2 text-left outline-none after:absolute after:inset-0 after:rounded-2xl"
        @click="emit('open')"
      >
        {{ note.title }}
      </button>
    </h2>

    <button
      type="button"
      :aria-label="`Delete “${note.title}”`"
      title="Delete"
      class="absolute top-3 right-3 z-10 rounded-lg p-1.5 text-stone-400 opacity-0 transition group-focus-within:opacity-100 group-hover:opacity-100 hover:bg-red-50 hover:text-red-600 focus-visible:opacity-100 pointer-coarse:opacity-100 dark:text-stone-500 dark:hover:bg-red-950/50 dark:hover:text-red-400"
      @click="emit('delete')"
    >
      <!-- trash can -->
      <svg class="size-4.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M4 7h16M10 11v6M14 11v6M6 7l1 12a2 2 0 0 0 2 2h6a2 2 0 0 0 2-2l1-12M9 7V4h6v3" />
      </svg>
    </button>

    <p v-if="note.content" class="mt-2 line-clamp-3 text-sm break-words whitespace-pre-line text-stone-600 dark:text-stone-400">
      {{ note.content }}
    </p>
    <p v-else class="mt-2 text-sm text-stone-400 italic dark:text-stone-500">No content</p>

    <footer class="mt-auto pt-4 text-xs text-stone-400 dark:text-stone-500">
      <time :datetime="note.updatedAt" :title="new Date(note.updatedAt).toLocaleString()">
        Edited {{ timeAgo(note.updatedAt) }}
      </time>
    </footer>
  </article>
</template>
