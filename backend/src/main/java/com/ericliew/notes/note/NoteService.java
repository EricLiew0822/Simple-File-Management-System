package com.ericliew.notes.note;

import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Business rules for notes. The controller handles HTTP; this class handles
 * "what does creating / updating a note actually mean".
 */
@Service
@Transactional
public class NoteService {

    /** Only these fields may be used in ?sort=, so users can't sort by arbitrary columns. */
    static final Set<String> SORTABLE_FIELDS = Set.of("title", "createdAt", "updatedAt");

    private final NoteRepository repository;

    public NoteService(NoteRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<NoteResponse> list(String query, Sort sort) {
        for (Sort.Order order : sort) {
            if (!SORTABLE_FIELDS.contains(order.getProperty())) {
                throw new InvalidSortException(
                        "Cannot sort by '" + order.getProperty() + "'. Allowed: " + SORTABLE_FIELDS);
            }
        }

        List<Note> notes = (query == null || query.isBlank())
                ? repository.findAll(sort)
                : repository.search(query.trim(), sort);

        return notes.stream().map(NoteResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public NoteResponse get(Long id) {
        return NoteResponse.from(findOrThrow(id));
    }

    public NoteResponse create(NoteRequest request) {
        Note note = new Note(cleanTitle(request.title()), cleanContent(request.content()));
        return NoteResponse.from(repository.save(note));
    }

    public NoteResponse update(Long id, NoteRequest request) {
        Note note = findOrThrow(id);
        note.update(cleanTitle(request.title()), cleanContent(request.content()));
        // saveAndFlush so @PreUpdate runs now and the response has the new updatedAt
        return NoteResponse.from(repository.saveAndFlush(note));
    }

    public void delete(Long id) {
        repository.delete(findOrThrow(id));
    }

    private Note findOrThrow(Long id) {
        return repository.findById(id).orElseThrow(() -> new NoteNotFoundException(id));
    }

    private static String cleanTitle(String title) {
        return title.trim();
    }

    /** Content is optional: store "" instead of null so the UI never has to check. */
    private static String cleanContent(String content) {
        return content == null ? "" : content;
    }
}
