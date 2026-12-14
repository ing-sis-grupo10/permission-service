package ar.edu.austral.grupo10.permission.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserDirectoryTest {

    private static final UserResponse ANA = new UserResponse("ana", "Ana", "ana@snippet.test");

    private final Auth0UserClient auth0 = mock(Auth0UserClient.class);
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-14T12:00:00Z"));
    private final UserDirectory directory = new UserDirectory(auth0, clock);

    @BeforeEach
    void setUp() {
        when(auth0.findByIds(any()))
                .thenAnswer(
                        i ->
                                i.<List<String>>getArgument(0).contains("ana")
                                        ? List.of(ANA)
                                        : List.of());
    }

    @Test
    void recuerdaLosQueYaPidio() {
        assertThat(directory.find(List.of("ana", "ana", "nadie"))).containsExactly(ANA);
        assertThat(directory.find(List.of("nadie", "ana"))).containsExactly(ANA);

        verify(auth0).findByIds(any());
        verify(auth0).findByIds(List.of("ana", "nadie"));
    }

    @Test
    void alRatoVuelveAPreguntar() {
        directory.find(List.of("ana", "nadie"));

        clock.advance(UserDirectory.REMEMBER_MISSING);
        directory.find(List.of("ana", "nadie"));
        verify(auth0).findByIds(List.of("nadie"));

        clock.advance(UserDirectory.REMEMBER);
        directory.find(List.of("ana"));
        verify(auth0).findByIds(List.of("ana"));
    }

    @Test
    void siSonMuchosLosPidePorTandas() {
        List<String> ids =
                IntStream.range(0, UserDirectory.BATCH + 1).mapToObj(i -> "u" + i).toList();

        assertThat(directory.find(ids)).isEmpty();
        verify(auth0, times(2)).findByIds(any());
        verify(auth0).findByIds(List.of("u" + UserDirectory.BATCH));
    }
}
