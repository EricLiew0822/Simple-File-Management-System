<script setup>
import { timeAgo } from '../utils/timeAgo.js'

defineProps({
  note: { type: Object, required: true },
})
</script>

<template>
  <article
    class="flex h-full flex-col rounded-2xl border border-stone-200/80 bg-white p-5 shadow-sm transition duration-200 hover:-translate-y-0.5 hover:shadow-md"
  >
    <h2 class="line-clamp-2 font-semibold break-words text-stone-900">{{ note.title }}</h2>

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
