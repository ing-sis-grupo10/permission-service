package ar.edu.austral.grupo10.permission.user;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

// Los datos de los usuarios, por id. Se piden cada vez que alguien abre el listado de snippets y
// casi nunca cambian, así que se guardan un rato en memoria en vez de preguntarle siempre a Auth0.
@Service
public class UserDirectory {

    static final Duration REMEMBER = Duration.ofHours(1);
    // Un usuario recién creado tarda unos segundos en aparecer en las búsquedas de Auth0.
    static final Duration REMEMBER_MISSING = Duration.ofMinutes(1);
    static final int BATCH = 50;

    private final Auth0UserClient auth0;
    private final Clock clock;
    private final Map<String, Entry> known = new ConcurrentHashMap<>();

    @Autowired
    public UserDirectory(Auth0UserClient auth0) {
        this(auth0, Clock.systemUTC());
    }

    UserDirectory(Auth0UserClient auth0, Clock clock) {
        this.auth0 = auth0;
        this.clock = clock;
    }

    // Los que Auth0 no conoce no vienen en la respuesta.
    public List<UserResponse> find(List<String> ids) {
        List<String> wanted = ids.stream().distinct().toList();
        List<String> unknown = wanted.stream().filter(id -> !isKnown(id)).toList();
        for (int from = 0; from < unknown.size(); from += BATCH) {
            load(unknown.subList(from, Math.min(from + BATCH, unknown.size())));
        }
        return wanted.stream().map(id -> known.get(id).user()).filter(Objects::nonNull).toList();
    }

    private boolean isKnown(String id) {
        Entry entry = known.get(id);
        return entry != null && clock.instant().isBefore(entry.expiresAt());
    }

    private void load(List<String> ids) {
        Map<String, UserResponse> found =
                auth0.findByIds(ids).stream()
                        .collect(Collectors.toMap(UserResponse::id, Function.identity()));
        Instant now = clock.instant();
        for (String id : ids) {
            UserResponse user = found.get(id);
            known.put(id, new Entry(user, now.plus(user == null ? REMEMBER_MISSING : REMEMBER)));
        }
    }

    // user es null si Auth0 no lo conoce.
    private record Entry(UserResponse user, Instant expiresAt) {}
}
