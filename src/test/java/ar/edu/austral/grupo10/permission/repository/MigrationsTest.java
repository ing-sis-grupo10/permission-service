package ar.edu.austral.grupo10.permission.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.austral.grupo10.permission.model.Permission;
import ar.edu.austral.grupo10.permission.model.Role;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

// Corre las migraciones en un PostgreSQL como el de producción. Necesita Docker: en el CI corre
// siempre y en local se saltea si está apagado.
@SpringBootTest(
        properties = {"spring.flyway.enabled=true", "spring.jpa.hibernate.ddl-auto=validate"})
@Testcontainers(disabledWithoutDocker = true)
class MigrationsTest {

    @Container @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16");

    @Autowired private PermissionRepository repository;

    @Test
    void savesAndRejectsASecondPermissionForTheSameUser() {
        UUID snippetId = UUID.randomUUID();
        repository.save(new Permission(snippetId, "auth0|ana", Role.OWNER));

        assertThat(repository.findBySnippetIdAndUserId(snippetId, "auth0|ana"))
                .map(Permission::getRole)
                .contains(Role.OWNER);
        assertThatThrownBy(() -> repository.save(new Permission(snippetId, "auth0|ana", Role.READ)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
