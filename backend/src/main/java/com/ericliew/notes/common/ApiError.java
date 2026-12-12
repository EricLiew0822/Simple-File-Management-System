package com.ericliew.notes.common;

import java.util.Map;

/**
 * The single error shape every failing request returns, e.g.
 * { "status": 400, "message": "Validation failed", "fieldErrors": { "title": "Title is required" } }
 */
public record ApiError(int status, String message, Map<String, String> fieldErrors) {

    public static ApiError of(int status, String message) {
        return new ApiError(status, message, Map.of());
    }
}
