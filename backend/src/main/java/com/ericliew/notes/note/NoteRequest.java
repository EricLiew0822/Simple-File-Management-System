package com.ericliew.notes.note;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/notes and PUT /api/notes/{id}.
 * Validation runs because the controller marks the parameter with @Valid.
 *
 * Lengths are in UTF-16 units, the same as JavaScript's string.length, so the
 * frontend's character counter agrees with the server. (An emoji counts as 2.)
 */
public record NoteRequest(
        @NotBlank(message = "Title is required")
        @Size(max = Note.TITLE_MAX, message = "Title must be at most " + Note.TITLE_MAX + " characters")
        String title,

        @Size(max = Note.CONTENT_MAX, message = "Content must be at most " + Note.CONTENT_MAX + " characters")
        String content) {
}
