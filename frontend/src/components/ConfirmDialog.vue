<script setup>
import { nextTick, ref, watch } from 'vue'

/**
 * Styled replacement for window.confirm, driven by useConfirm().
 * Shows while `request` is set; emits answer(true | false).
 * Cancel gets focus first, so pressing Enter can't delete by accident.
 */
const props = defineProps({
  /** { title, message, confirmLabel } or null when closed */
  request: { type: Object, default: null },
})
const emit = defineEmits(['answer'])

const dialog = ref(null)
const cancelButton = ref(null)

// The last question shown. Kept after `request` clears so the text doesn't
// vanish while the dialog is still fading out.
const shown = ref(null)

watch(
  () => props.request,
  async (request) => {
    if (request && !dialog.value.open) {
      shown.value = request
      dialog.value.showModal()
      await nextTick()
      cancelButton.value.focus()
    } else if (!request && dialog.value.open) {
      dialog.value.close()
    }
  },
)

/** A click on the backdrop lands on the <dialog> itself, not on the panel inside it. */
function onDialogClick(event) {
  if (event.target === dialog.value) emit('answer', false)
}
</script>

<template>
  <dialog
    ref="dialog"
    role="alertdialog"
    aria-labelledby="confirm-title"
    aria-describedby="confirm-message"
    class="m-auto w-[min(100%-2rem,26rem)] rounded-2xl bg-white p-0 shadow-2xl backdrop:bg-stone-900/40 backdrop:backdrop-blur-sm dark:bg-stone-900 dark:ring-1 dark:ring-white/10 dark:backdrop:bg-black/60"
    @cancel.prevent="emit('answer', false)"
    @click="onDialogClick"
  >
    <div v-if="shown" class="p-6">
      <h2 id="confirm-title" class="text-lg font-semibold text-stone-900 dark:text-stone-100">{{ shown.title }}</h2>
      <p id="confirm-message" class="mt-2 text-sm break-words text-stone-600 dark:text-stone-400">{{ shown.message }}</p>

      <div class="mt-6 flex justify-end gap-3">
        <button
          ref="cancelButton"
          type="button"
          class="rounded-lg px-4 py-2 text-sm font-medium text-stone-600 transition hover:bg-stone-100 dark:text-stone-300 dark:hover:bg-stone-800"
          @click="emit('answer', false)"
        >
          Cancel
        </button>
        <button
          type="button"
          class="rounded-lg bg-red-600 px-4 py-2 text-sm font-medium text-white shadow-sm transition hover:bg-red-700"
          @click="emit('answer', true)"
        >
          {{ shown.confirmLabel }}
        </button>
      </div>
    </div>
  </dialog>
</template>
