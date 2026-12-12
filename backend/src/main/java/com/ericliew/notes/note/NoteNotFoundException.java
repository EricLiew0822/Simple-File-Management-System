package com.ericliew.notes.note;

/** Thrown when a note id doesn't exist; GlobalExceptionHandler turns it into a 404. */
public class NoteNotFoundException extends RuntimeException {

    public NoteNotFoundException(Long id) {
        super("Note " + id + " not found");
    }
}
