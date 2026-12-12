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
    class="group relative flex h-full flex-col rounded-2xl border border-stone-200/80 bg-white p-5 shadow-sm transition duration-200 focus-within:ring-3 focus-within:ring-accent-100 hover:-translate-y-0.5 hover:shadow-md"
  >
    <h2 class="pr-8 font-semibold break-words text-stone-900">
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
      class="absolute top-3 right-3 z-10 rounded-lg p-1.5 text-stone-400 opacity-0 transition group-focus-within:opacity-100 group-hover:opacity-100 hover:bg-red-50 hover:text-red-600 focus-visible:opacity-100 pointer-coarse:opacity-100"
      @click="emit('delete')"
    >
      🗑
    </button>

    <p v-if="note.content" class="mt-2 line-clamp-3 text-sm break-words whitespace-pre-line text-stone-600">
      {{ note.content }}
    </p>
    <p v-else class="mt-2 text-sm text-stone-400 italic">No content</p>

    <footer class="mt-auto pt-4 text-xs text-stone-400">
      <time :datetime="note.updatedAt" :title="new Date(note.updatedAt).toLocaleString()">
        Edited {{ timeAgo(note.updatedAt) }}
      </time>
    </footer>
  </article>
</template>
