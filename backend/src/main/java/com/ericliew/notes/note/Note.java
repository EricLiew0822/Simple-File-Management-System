package com.ericliew.notes.note;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * A text note stored in the "notes" table.
 *
 * Timestamps are set automatically by the JPA lifecycle hooks below,
 * so callers only ever change the title and content.
 */
@Entity
@Table(name = "notes")
public class Note {

    public static final int TITLE_MAX = 120;
    public static final int CONTENT_MAX = 20_000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = TITLE_MAX)
    private String title;

    // The 20,000 limit (NoteRequest) counts UTF-16 units, like JavaScript's
    // string.length, so the worst case is 20,000 Chinese characters = 60,000
    // bytes in utf8mb4. That fits TEXT (65,535 bytes), but only just: MEDIUMTEXT
    // (16 MB) keeps working if the limit is ever raised.
    @Column(nullable = false, columnDefinition = "MEDIUMTEXT")
    private String content;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    /** Required by JPA. */
    protected Note() {
    }

    public Note(String title, String content) {
        this.title = title;
        this.content = content;
    }

    public void update(String title, String content) {
        this.title = title;
        this.content = content;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
