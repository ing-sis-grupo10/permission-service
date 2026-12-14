package ar.edu.austral.grupo10.permission.user;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class Auth0UserClient {

    private static final int MAX_RESULTS = 10;

    private final RestClient rest;
    private final String domain;
    private final String clientId;
    private final String clientSecret;
    private final Clock clock;

    private String token;
    private Instant tokenExpiresAt = Instant.EPOCH;

    @Autowired
    public Auth0UserClient(
            RestClient.Builder builder,
            @Value("${auth0.management.domain}") String domain,
            @Value("${auth0.management.client-id}") String clientId,
            @Value("${auth0.management.client-secret}") String clientSecret) {
        this(builder, domain, clientId, clientSecret, Clock.systemUTC());
    }

    Auth0UserClient(
            RestClient.Builder builder,
            String domain,
            String clientId,
            String clientSecret,
            Clock clock) {
        this.rest = builder.baseUrl("https://" + domain).build();
        this.domain = domain;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.clock = clock;
    }

    public List<UserResponse> search(String text) {
        String clean = text.replaceAll("[^A-Za-z0-9@._+-]", "");
        if (clean.isEmpty()) {
            return List.of();
        }
        try {
            return findByEmail(clean);
        } catch (RestClientException e) {
            throw new ServiceUnavailableException("La búsqueda de usuarios no está disponible", e);
        }
    }

    private List<UserResponse> findByEmail(String clean) {
        List<Auth0User> users =
                rest.get()
                        .uri(
                                uri ->
                                        uri.path("/api/v2/users")
                                                .queryParam("q", "email:*" + clean + "*")
                                                .queryParam("search_engine", "v3")
                                                .queryParam("fields", "user_id,email")
                                                .queryParam("per_page", MAX_RESULTS)
                                                .build())
                        .header("Authorization", "Bearer " + token())
                        .retrieve()
                        .body(new ParameterizedTypeReference<>() {});
        return users == null
                ? List.of()
                : users.stream().map(u -> new UserResponse(u.userId(), u.email())).toList();
    }

    // el token de la Management API dura 24 h: lo pedimos una vez y lo reusamos
    private synchronized String token() {
        Instant now = clock.instant();
        if (token == null || now.isAfter(tokenExpiresAt)) {
            TokenResponse response =
                    rest.post()
                            .uri("/oauth/token")
                            .body(
                                    Map.of(
                                            "grant_type",
                                            "client_credentials",
                                            "client_id",
                                            clientId,
                                            "client_secret",
                                            clientSecret,
                                            "audience",
                                            "https://" + domain + "/api/v2/"))
                            .retrieve()
                            .body(TokenResponse.class);
            if (response == null) {
                throw new RestClientException("Auth0 no devolvió token");
            }
            token = response.accessToken();
            // un minuto de margen para no usar un token a punto de vencer
            tokenExpiresAt = now.plusSeconds(response.expiresIn() - 60);
        }
        return token;
    }

    private record TokenResponse(
            @JsonProperty("access_token") String accessToken,
            @JsonProperty("expires_in") long expiresIn) {}

    private record Auth0User(@JsonProperty("user_id") String userId, String email) {}
}
