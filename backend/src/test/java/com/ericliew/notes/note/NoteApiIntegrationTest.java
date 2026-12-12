package com.ericliew.notes.note;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Runs the whole app (controller → service → repository → H2 database)
 * and walks a note through its full life: create, read, search, update, delete.
 */
@SpringBootTest
@AutoConfigureMockMvc
class NoteApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private NoteRepository repository;

    @BeforeEach
    void emptyDatabase() {
        repository.deleteAll();
    }

    private long createNote(String title, String content) throws Exception {
        String body = mvc.perform(post("/api/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"%s\", \"content\": \"%s\"}".formatted(title, content)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    @Test
    void fullCrudFlow() throws Exception {
        // CREATE: title is trimmed; timestamps are filled in
        long id = createNote("  Shopping list  ", "milk, eggs");

        // READ one
        String created = mvc.perform(get("/api/notes/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Shopping list"))
                .andExpect(jsonPath("$.content").value("milk, eggs"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andReturn().getResponse().getContentAsString();
        Instant createdAt = Instant.parse(JsonPath.read(created, "$.createdAt"));
        Instant firstUpdatedAt = Instant.parse(JsonPath.read(created, "$.updatedAt"));

        // READ all
        mvc.perform(get("/api/notes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // UPDATE: new values saved, createdAt kept, updatedAt moves forward
        Thread.sleep(5);
        String updated = mvc.perform(put("/api/notes/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Groceries\", \"content\": \"milk, eggs, bread\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Groceries"))
                .andExpect(jsonPath("$.content").value("milk, eggs, bread"))
                .andReturn().getResponse().getContentAsString();
        assertThat(Instant.parse(JsonPath.<String>read(updated, "$.createdAt"))).isEqualTo(createdAt);
        assertThat(Instant.parse(JsonPath.<String>read(updated, "$.updatedAt"))).isAfter(firstUpdatedAt);

        // DELETE, then it's gone
        mvc.perform(delete("/api/notes/" + id))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/notes/" + id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Note " + id + " not found"));
        mvc.perform(delete("/api/notes/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void contentIsOptional_storedAsEmptyString() throws Exception {
        String body = mvc.perform(post("/api/notes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Just a title\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.content").value(""))
                .andReturn().getResponse().getContentAsString();
        assertThat((Integer) JsonPath.read(body, "$.id")).isPositive();
    }

    @Test
    void search_matchesTitleOrContent_ignoringCase() throws Exception {
        createNote("Shopping", "milk and BANANAS");
        createNote("Banana bread recipe", "flour, sugar");
        createNote("Meeting notes", "nothing fruity here");

        mvc.perform(get("/api/notes").param("q", "banana"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        mvc.perform(get("/api/notes").param("q", "  MEETING "))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Meeting notes"));

        mvc.perform(get("/api/notes").param("q", "zzz"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void list_defaultsToNewestFirst_andSupportsTitleSort() throws Exception {
        createNote("Banana", "");
        Thread.sleep(5);
        createNote("Apple", "");
        Thread.sleep(5);
        createNote("Cherry", "");

        mvc.perform(get("/api/notes"))
                .andExpect(jsonPath("$[0].title").value("Cherry"))
                .andExpect(jsonPath("$[2].title").value("Banana"));

        mvc.perform(get("/api/notes").param("sort", "title,asc"))
                .andExpect(jsonPath("$[0].title").value("Apple"))
                .andExpect(jsonPath("$[2].title").value("Cherry"));
    }

    @Test
    void list_rejectsSortOnUnknownField() throws Exception {
        mvc.perform(get("/api/notes").param("sort", "content,asc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.startsWith("Cannot sort by 'content'")));
    }

    /**
     * Production bug (Vercel): the browser sends Origin on POST, but the app sits
     * behind a proxy and sees an internal http host, so Spring treated the
     * same-site request as cross-site and answered 403 "Invalid CORS request".
     * Honouring X-Forwarded-Host/Proto lets Spring see its public address.
     */
    @Test
    void sameOriginPostBehindProxy_isAllowed() throws Exception {
        mvc.perform(post("/api/notes")
                        .header("Origin", "https://notes.example.com")
                        .header("X-Forwarded-Host", "notes.example.com")
                        .header("X-Forwarded-Proto", "https")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"From the deployed site\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void crossOriginPostFromUnknownSite_isStillRejected() throws Exception {
        mvc.perform(post("/api/notes")
                        .header("Origin", "https://evil.example")
                        .header("X-Forwarded-Host", "notes.example.com")
                        .header("X-Forwarded-Proto", "https")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"Should not be created\"}"))
                .andExpect(status().isForbidden());
        assertThat(repository.count()).isZero();
    }

    @Test
    void unknownUrl_returns404InErrorFormat() throws Exception {
        mvc.perform(get("/api/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
