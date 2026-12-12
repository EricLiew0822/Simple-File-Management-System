package com.ericliew.notes.note;

import java.time.Instant;

/**
 * What the API sends back. Keeping this separate from the Note entity
 * means database changes don't silently change the public JSON.
 */
public record NoteResponse(
        Long id,
        String title,
        String content,
        Instant createdAt,
        Instant updatedAt) {

    public static NoteResponse from(Note note) {
        return new NoteResponse(
                note.getId(),
                note.getTitle(),
                note.getContent(),
                note.getCreatedAt(),
                note.getUpdatedAt());
    }
}
