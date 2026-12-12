package com.ericliew.notes.note;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Spring Data generates the implementation: save, findById, findAll, delete, ...
 */
public interface NoteRepository extends JpaRepository<Note, Long> {

    /** Case-insensitive "contains" search over title and content. */
    @Query("""
            select n from Note n
            where lower(n.title) like lower(concat('%', :q, '%'))
               or lower(n.content) like lower(concat('%', :q, '%'))
            """)
    List<Note> search(@Param("q") String q, Sort sort);
}
