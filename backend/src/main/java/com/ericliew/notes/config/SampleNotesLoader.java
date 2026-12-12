package com.ericliew.notes.config;

import com.ericliew.notes.note.Note;
import com.ericliew.notes.note.NoteRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Inserts a few demo notes at startup, but only when the table is empty,
 * so the live demo never opens blank and real data is never touched.
 * Turned off with app.sample-notes.enabled=false (the tests do this).
 */
@Component
@ConditionalOnProperty(name = "app.sample-notes.enabled", havingValue = "true")
public class SampleNotesLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleNotesLoader.class);

    private final NoteRepository repository;

    public SampleNotesLoader(NoteRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }
        // Saved in reverse, so "Welcome" is the newest and shows first.
        List<Note> notes = sampleNotes().reversed();
        for (Note note : notes) {
            repository.saveAndFlush(note);
        }
        log.info("Database was empty: inserted {} sample notes", notes.size());
    }

    private static List<Note> sampleNotes() {
        return List.of(
                new Note("👋 Welcome", """
                        This is a simple notes app built for an internship pre-task.
                        Create, read, update and delete notes. Everything is saved to a MySQL database through a Spring Boot REST API."""),
                new Note("How this app was built", """
                        Vue 3 frontend → REST API (Spring Boot) → MySQL.
                        AI tools were used along the way; the README's "Development Process" section shows the prompts, what came back, and what I changed."""),
                new Note("Tech stack & why", """
                        Frontend: Vue 3 + Vite + Tailwind CSS (plain JavaScript).
                        Backend: Java 25, Spring Boot, Spring Data JPA.
                        Database: MySQL. Tests use an in-memory H2 database."""),
                new Note("Try searching me 🔍", """
                        Type "banana" in the search box: this note should be the only match.
                        Search checks both titles and content and ignores upper/lower case."""),
                new Note("Delete me to test the confirm dialog", """
                        Deleting asks for confirmation first. Go ahead, this note is here to be deleted.
                        (If every note is deleted, the sample notes come back on the next restart.)"""));
    }
}
