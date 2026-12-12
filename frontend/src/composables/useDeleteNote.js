/**
 * The delete flow: ask first, delete only on "yes", then report the result.
 *
 * Takes its helpers as arguments (confirm from useConfirm, remove from
 * useNotes, toast from useToasts) so tests can pass fakes.
 * Resolves to true only if the note was actually deleted.
 */
export function useDeleteNote({ confirm, remove, toast }) {
  return async function deleteNote(note) {
    const ok = await confirm({
      title: 'Delete this note?',
      message: `“${note.title}” will be deleted permanently. This can’t be undone.`,
      confirmLabel: 'Delete',
    })
    if (!ok) return false

    try {
      await remove(note.id)
      toast.success('Note deleted')
      return true
    } catch (e) {
      toast.error(e.message)
      return false
    }
  }
}
