package ar.edu.austral.grupo10.permission;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.austral.grupo10.permission.repository.PermissionRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class PermissionControllerTest {

    private static final String ANA = "auth0|ana";
    private static final String BETO = "auth0|beto";

    @Autowired private MockMvc mvc;
    @Autowired private PermissionRepository repository;

    // Cada test arranca con la base vacía.
    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    private ResultActions grant(String userId, UUID snippetId, String role) throws Exception {
        String body =
                "{\"userId\":\"%s\",\"snippetId\":\"%s\",\"role\":\"%s\"}"
                        .formatted(userId, snippetId, role);
        return mvc.perform(
                post("/permissions").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void createsPermission() throws Exception {
        UUID snippet = UUID.randomUUID();
        grant(ANA, snippet, "OWNER")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(ANA))
                .andExpect(jsonPath("$.role").value("OWNER"));
    }

    @Test
    void grantingTwiceKeepsTheFirstPermission() throws Exception {
        UUID snippet = UUID.randomUUID();
        grant(ANA, snippet, "OWNER");
        grant(ANA, snippet, "READ").andExpect(jsonPath("$.role").value("OWNER"));
        mvc.perform(get("/permissions/snippets").param("userId", ANA))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void checkReturnsTheRole() throws Exception {
        UUID snippet = UUID.randomUUID();
        grant(BETO, snippet, "READ");
        mvc.perform(
                        get("/permissions/check")
                                .param("userId", BETO)
                                .param("snippetId", snippet.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("READ"));
    }

    @Test
    void checkWithoutPermissionIsNotFound() throws Exception {
        mvc.perform(
                        get("/permissions/check")
                                .param("userId", BETO)
                                .param("snippetId", UUID.randomUUID().toString()))
                .andExpect(status().isNotFound());
    }

    @Test
    void listsSnippetsByRelation() throws Exception {
        UUID mine = UUID.randomUUID();
        UUID shared = UUID.randomUUID();
        grant(ANA, mine, "OWNER");
        grant(ANA, shared, "READ");

        mvc.perform(get("/permissions/snippets").param("userId", ANA).param("relation", "OWNED"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0]").value(mine.toString()));
        mvc.perform(get("/permissions/snippets").param("userId", ANA).param("relation", "SHARED"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0]").value(shared.toString()));
        mvc.perform(get("/permissions/snippets").param("userId", ANA))
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void deleteRemovesAllPermissionsOfTheSnippet() throws Exception {
        UUID snippet = UUID.randomUUID();
        grant(ANA, snippet, "OWNER");
        grant(BETO, snippet, "READ");

        mvc.perform(delete("/permissions/snippets/{id}", snippet))
                .andExpect(status().isNoContent());
        mvc.perform(
                        get("/permissions/check")
                                .param("userId", BETO)
                                .param("snippetId", snippet.toString()))
                .andExpect(status().isNotFound());
    }
}
