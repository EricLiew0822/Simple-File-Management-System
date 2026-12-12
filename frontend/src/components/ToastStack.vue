<script setup>
/** Shows the messages from useToasts() at the bottom of the screen. */
defineProps({
  toasts: { type: Array, required: true },
})
const emit = defineEmits(['dismiss'])
</script>

<template>
  <!-- aria-live: screen readers announce new messages without moving focus -->
  <TransitionGroup
    tag="div"
    name="toast"
    aria-live="polite"
    class="pointer-events-none fixed inset-x-0 bottom-4 z-50 flex flex-col items-center gap-2 px-4"
  >
    <div
      v-for="toast in toasts"
      :key="toast.id"
      :role="toast.type === 'error' ? 'alert' : 'status'"
      class="pointer-events-auto flex max-w-md items-center gap-2.5 rounded-xl px-4 py-2.5 text-sm text-white shadow-lg dark:ring-1 dark:ring-white/10"
      :class="toast.type === 'error' ? 'bg-red-600' : 'bg-stone-900 dark:bg-stone-800'"
    >
      <svg class="size-4 shrink-0" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <!-- warning triangle for errors, tick otherwise -->
        <path v-if="toast.type === 'error'" d="M12 9v4M12 17h.01M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z" />
        <path v-else d="m5 12 5 5L20 7" />
      </svg>
      <span class="break-words">{{ toast.message }}</span>
      <button
        type="button"
        aria-label="Dismiss"
        class="-mr-1 ml-1 rounded p-1 text-white/70 transition hover:text-white"
        @click="emit('dismiss', toast.id)"
      >
        <svg class="size-3.5" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" aria-hidden="true">
          <path d="M6 6l12 12M18 6 6 18" />
        </svg>
      </button>
    </div>
  </TransitionGroup>
</template>
