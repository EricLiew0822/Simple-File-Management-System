<script setup>
/** Shows the messages from useToasts() at the bottom of the screen. */
defineProps({
  toasts: { type: Array, required: true },
})
const emit = defineEmits(['dismiss'])
</script>

<template>
  <!-- aria-live: screen readers announce new messages without moving focus -->
  <div
    aria-live="polite"
    class="pointer-events-none fixed inset-x-0 bottom-4 z-50 flex flex-col items-center gap-2 px-4"
  >
    <div
      v-for="toast in toasts"
      :key="toast.id"
      :role="toast.type === 'error' ? 'alert' : 'status'"
      class="pointer-events-auto flex max-w-md items-center gap-3 rounded-xl px-4 py-2.5 text-sm shadow-lg"
      :class="toast.type === 'error' ? 'bg-red-600 text-white' : 'bg-stone-900 text-white'"
    >
      <span aria-hidden="true">{{ toast.type === 'error' ? '⚠️' : '✓' }}</span>
      <span class="break-words">{{ toast.message }}</span>
      <button
        type="button"
        aria-label="Dismiss"
        class="-mr-1 ml-1 rounded px-1 text-white/70 transition hover:text-white"
        @click="emit('dismiss', toast.id)"
      >
        ✕
      </button>
    </div>
  </div>
</template>
