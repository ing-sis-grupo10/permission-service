package ar.edu.austral.grupo10.permission.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestToUriTemplate;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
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
            "[{\"user_id\":\"auth0|1\",\"email\":\"con-rol@snippet.test\"}]";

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
                                "https://tenant.test/api/v2/users?q={q}&search_engine=v3&fields=user_id,email&per_page=10",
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
                .containsExactly(new UserResponse("auth0|1", "con-rol@snippet.test"));
        assertThat(client.search("r(o)l*")).hasSize(1);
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
        server.expect(requestTo(TOKEN_URL)).andRespond(withServerError());

        assertThatThrownBy(() -> client.search("rol"))
                .isInstanceOf(ServiceUnavailableException.class);
    }

    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration d) {
            now = now.plus(d);
        }

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }
    }
}
