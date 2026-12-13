package ar.edu.austral.grupo10.permission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import ar.edu.austral.grupo10.permission.repository.PermissionRepository;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

// src/test/resources/cases/<caso>/ con input.json (los pedidos, en orden) y expected.json (la
// respuesta de cada uno). Del body se comparan los campos presentes, sin importar el orden de las
// listas: la base no garantiza uno.
@SpringBootTest
@AutoConfigureMockMvc
class PermissionCasesTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Autowired private MockMvc mvc;
    @Autowired private PermissionRepository repository;

    // Cada caso arranca con la base vacía.
    @BeforeEach
    void clean() {
        repository.deleteAll();
    }

    static Stream<Arguments> cases() throws IOException, URISyntaxException {
        Path root = Path.of(PermissionCasesTest.class.getResource("/cases").toURI());
        try (Stream<Path> folders = Files.list(root)) {
            List<Arguments> cases =
                    folders.sorted()
                            .map(folder -> Arguments.of(folder.toFile().getName(), folder))
                            .toList();
            return cases.stream();
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void respondsAsExpected(String name, Path folder) throws Exception {
        JsonNode steps = JSON.readTree(folder.resolve("input.json").toFile());
        JsonNode expected = JSON.readTree(folder.resolve("expected.json").toFile());
        assertEquals(steps.size(), expected.size(), "un expected por cada pedido");

        for (int i = 0; i < steps.size(); i++) {
            check(steps.get(i), expected.get(i), "pedido " + (i + 1));
        }
    }

    private void check(JsonNode step, JsonNode expected, String label) throws Exception {
        var call =
                request(
                        HttpMethod.valueOf(step.get("method").asString()),
                        step.get("path").asString());
        if (step.has("body")) {
            call.contentType(MediaType.APPLICATION_JSON).content(step.get("body").toString());
        }
        var response = mvc.perform(call).andReturn().getResponse();

        assertEquals(expected.get("status").asInt(), response.getStatus(), label);
        if (expected.has("body")) {
            JSONAssert.assertEquals(
                    label,
                    expected.get("body").toString(),
                    response.getContentAsString(StandardCharsets.UTF_8),
                    JSONCompareMode.LENIENT);
        }
    }
}
