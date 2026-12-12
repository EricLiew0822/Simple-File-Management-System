package com.ericliew.notes.note;

/** Thrown for ?sort= on a field that isn't allowed; GlobalExceptionHandler turns it into a 400. */
public class InvalidSortException extends RuntimeException {

    public InvalidSortException(String message) {
        super(message);
    }
}
