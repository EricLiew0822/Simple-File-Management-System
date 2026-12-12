import { ref, readonly } from 'vue'

/**
 * A confirm dialog you can `await`, like window.confirm but styled.
 *
 *   const ok = await confirm({ title: 'Delete?', message: '…', confirmLabel: 'Delete' })
 *
 * `request` holds what the dialog should show (null when closed); the dialog
 * component calls `answer(true | false)` when the user picks a button.
 * Keeping the waiting logic here, away from the dialog's markup, means it can
 * be tested without a browser.
 */
export function useConfirm() {
  const request = ref(null)
  let resolveCurrent = null

  function confirm({ title, message = '', confirmLabel = 'Confirm' }) {
    // Only one question at a time: a new one cancels the old.
    resolveCurrent?.(false)
    request.value = { title, message, confirmLabel }
    return new Promise((resolve) => {
      resolveCurrent = resolve
    })
  }

  function answer(ok) {
    const resolve = resolveCurrent
    resolveCurrent = null
    request.value = null
    resolve?.(ok)
  }

  return { request: readonly(request), confirm, answer }
}
