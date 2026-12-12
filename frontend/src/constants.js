// Must match the backend's NoteRequest limits.
// Both sides count UTF-16 units (JavaScript's string.length), so they agree.
export const TITLE_MAX = 120
export const CONTENT_MAX = 20_000
