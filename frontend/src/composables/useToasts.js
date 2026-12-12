import { ref, readonly } from 'vue'

const SUCCESS_MS = 3000
// Errors stay longer: they usually need reading.
const ERROR_MS = 5000

/**
 * Small pop-up messages ("Note saved", "Cannot reach the server…") that
 * disappear on their own. ToastStack.vue shows them.
 */
export function useToasts() {
  const toasts = ref([])
  let nextId = 0

  function show(message, type, duration) {
    const id = ++nextId
    toasts.value = [...toasts.value, { id, message, type }]
    setTimeout(() => dismiss(id), duration)
    return id
  }

  function dismiss(id) {
    toasts.value = toasts.value.filter((t) => t.id !== id)
  }

  return {
    toasts: readonly(toasts),
    success: (message) => show(message, 'success', SUCCESS_MS),
    error: (message) => show(message, 'error', ERROR_MS),
    dismiss,
  }
}
