package ar.edu.austral.grupo10.permission.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestToUriTemplate;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class Auth0UserClientTest {

    private static final String TOKEN_URL = "https://tenant.test/oauth/token";
    private static final String TOKEN_JSON =
            "{\"access_token\":\"abc\",\"expires_in\":86400,\"token_type\":\"Bearer\"}";
    private static final String USERS_JSON =
            "[{\"user_id\":\"auth0|1\",\"name\":\"Rol\",\"email\":\"con-rol@snippet.test\"}]";

    private MockRestServiceServer server;
    private MutableClock clock;
    private Auth0UserClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        clock = new MutableClock(Instant.parse("2026-12-08T12:00:00Z"));
        client = new Auth0UserClient(builder, "tenant.test", "id", "secret", clock);
    }

    private void expectToken() {
        server.expect(once(), requestTo(TOKEN_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.grant_type").value("client_credentials"))
                .andExpect(jsonPath("$.audience").value("https://tenant.test/api/v2/"))
                .andRespond(withSuccess(TOKEN_JSON, MediaType.APPLICATION_JSON));
    }

    private void expectSearch() {
        server.expect(
                        once(),
                        requestToUriTemplate(
                                "https://tenant.test/api/v2/users?q={q}&search_engine=v3&fields=user_id,name,email&per_page=10",
                                "email:*rol*"))
                .andExpect(header("Authorization", "Bearer abc"))
                .andExpect(queryParam("q", "email:*rol*"))
                .andRespond(withSuccess(USERS_JSON, MediaType.APPLICATION_JSON));
    }

    @Test
    void buscaPorEmailYReusaElToken() {
        expectToken();
        expectSearch();
        expectSearch();

        assertThat(client.search("rol"))
                .containsExactly(new UserResponse("auth0|1", "Rol", "con-rol@snippet.test"));
        assertThat(client.search("r(o)l*")).hasSize(1);
        server.verify();
    }

    @Test
    void buscaVariosPorIdEnUnSoloPedido() {
        expectToken();
        server.expect(
                        once(),
                        requestToUriTemplate(
                                "https://tenant.test/api/v2/users?q={q}&search_engine=v3&fields=user_id,name,email&per_page=2",
                                "user_id:(\"auth0|1\" OR \"auth0|2\")"))
                .andRespond(withSuccess(USERS_JSON, MediaType.APPLICATION_JSON));

        // Las comillas se sacan: no puede cambiar la consulta.
        assertThat(client.findByIds(List.of("auth0|1", "auth0|\"2")))
                .containsExactly(new UserResponse("auth0|1", "Rol", "con-rol@snippet.test"));
        server.verify();
    }

    @Test
    void pideOtroTokenCuandoVence() {
        expectToken();
        expectSearch();
        expectToken();
        expectSearch();

        client.search("rol");
        clock.advance(Duration.ofHours(24));
        client.search("rol");
        server.verify();
    }

    @Test
    void textoSinCaracteresValidosNoLlamaAAuth0() {
        assertThat(client.search("*()")).isEmpty();
        server.verify();
    }

    @Test
    void siAuth0FallaElServicioNoEstaDisponible() {
        server.expect(times(2), requestTo(TOKEN_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> client.search("rol"))
                .isInstanceOf(ServiceUnavailableException.class);
        assertThatThrownBy(() -> client.findByIds(List.of("auth0|1")))
                .isInstanceOf(ServiceUnavailableException.class);
    }
}
