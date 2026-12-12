package com.ericliew.notes.note;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Tests the HTTP layer only: URLs, status codes, validation and the error format.
 * NoteService is replaced by a Mockito mock, so no database is involved.
 */
@WebMvcTest(NoteController.class)
class NoteControllerTest {

    private static final Instant T = Instant.parse("2026-12-12T08:00:00Z");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private NoteService service;

    private static NoteResponse note(long id, String title, String content) {
        return new NoteResponse(id, title, content, T, T);
    }

    private static String json(String title, String content) {
        return """
                {"title": %s, "content": %s}
                """.formatted(quote(title), quote(content));
    }

    private static String quote(String s) {
        return s == null ? "null" : "\"" + s + "\"";
    }

    // ---------- GET /api/notes ----------

    @Test
    void list_returnsNotes_sortedByUpdatedAtDescByDefault() throws Exception {
        when(service.list(any(), any())).thenReturn(List.of(note(1, "A", "a"), note(2, "B", "b")));

        mvc.perform(get("/api/notes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].title").value("A"))
                .andExpect(jsonPath("$[0].createdAt").value("2026-12-12T08:00:00Z"));

        verify(service).list(null, Sort.by(Sort.Direction.DESC, "updatedAt"));
    }

    @Test
    void list_passesSearchQueryAndSortToService() throws Exception {
        when(service.list(any(), any())).thenReturn(List.of());

        mvc.perform(get("/api/notes").param("q", "milk").param("sort", "title,asc"))
                .andExpect(status().isOk());

        verify(service).list("milk", Sort.by(Sort.Direction.ASC, "title"));
    }

    @Test
    void list_invalidSort_returns400() throws Exception {
        when(service.list(any(), any())).thenThrow(new InvalidSortException("Cannot sort by 'password'"));

        mvc.perform(get("/api/notes").param("sort", "password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Cannot sort by 'password'"));
    }

    // ---------- GET /api/notes/{id} ----------

    @Test
    void get_existing_returns200() throws Exception {
        when(service.get(1L)).thenReturn(note(1, "Shopping", "milk"));

        mvc.perform(get("/api/notes/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("Shopping"));
    }

    @Test
    void get_missing_returns404InErrorFormat() throws Exception {
        when(service.get(99L)).thenThrow(new NoteNotFoundException(99L));

        mvc.perform(get("/api/notes/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Note 99 not found"));
    }

    @Test
    void get_nonNumericId_returns400() throws Exception {
        mvc.perform(get("/api/notes/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value for 'id'"));
    }

    // ---------- POST /api/notes ----------

    @Test
    void create_valid_returns201WithLocation() throws Exception {
        when(service.create(any())).thenReturn(note(7, "Shopping", "milk"));

        mvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON).content(json("Shopping", "milk")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/notes/7"))
                .andExpect(jsonPath("$.id").value(7));
    }

    @Test
    void create_blankTitle_returns400WithFieldError() throws Exception {
        mvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON).content(json("   ", "x")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.title").value("Title is required"));

        verify(service, never()).create(any());
    }

    @Test
    void create_missingTitle_returns400() throws Exception {
        mvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON).content(json(null, "x")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").value("Title is required"));
    }

    @Test
    void create_titleTooLong_returns400() throws Exception {
        mvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON).content(json("a".repeat(121), "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").value("Title must be at most 120 characters"));
    }

    @Test
    void create_contentTooLong_returns400() throws Exception {
        mvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON)
                        .content(json("ok", "a".repeat(20_001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.content").value("Content must be at most 20000 characters"));
    }

    @Test
    void create_malformedJson_returns400() throws Exception {
        mvc.perform(post("/api/notes").contentType(MediaType.APPLICATION_JSON).content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request body is missing or is not valid JSON"));
    }

    // ---------- PUT /api/notes/{id} ----------

    @Test
    void update_valid_returns200() throws Exception {
        when(service.update(eq(1L), any())).thenReturn(note(1, "New", "text"));

        mvc.perform(put("/api/notes/1").contentType(MediaType.APPLICATION_JSON).content(json("New", "text")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New"));
    }

    @Test
    void update_missing_returns404() throws Exception {
        when(service.update(eq(99L), any())).thenThrow(new NoteNotFoundException(99L));

        mvc.perform(put("/api/notes/99").contentType(MediaType.APPLICATION_JSON).content(json("New", "text")))
                .andExpect(status().isNotFound());
    }

    @Test
    void update_blankTitle_returns400() throws Exception {
        mvc.perform(put("/api/notes/1").contentType(MediaType.APPLICATION_JSON).content(json("", "text")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.title").exists());
    }

    // ---------- DELETE /api/notes/{id} ----------

    @Test
    void delete_existing_returns204() throws Exception {
        mvc.perform(delete("/api/notes/1"))
                .andExpect(status().isNoContent());

        verify(service).delete(1L);
    }

    @Test
    void delete_missing_returns404() throws Exception {
        doThrow(new NoteNotFoundException(99L)).when(service).delete(99L);

        mvc.perform(delete("/api/notes/99"))
                .andExpect(status().isNotFound());
    }

    // ---------- Other ----------

    @Test
    void wrongHttpMethod_returns405InErrorFormat() throws Exception {
        mvc.perform(post("/api/notes/1"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void cors_allowsConfiguredFrontendOrigin() throws Exception {
        mvc.perform(options("/api/notes")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    void cors_rejectsUnknownOrigin() throws Exception {
        mvc.perform(options("/api/notes")
                        .header("Origin", "https://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }
}
