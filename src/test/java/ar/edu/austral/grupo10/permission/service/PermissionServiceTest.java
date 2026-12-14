package ar.edu.austral.grupo10.permission.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.austral.grupo10.permission.model.Permission;
import ar.edu.austral.grupo10.permission.model.Role;
import ar.edu.austral.grupo10.permission.repository.PermissionRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

// Lo que pasa cuando dos pedidos iguales llegan a la vez: no se puede armar con casos JSON.
class PermissionServiceTest {

    private static final UUID SNIPPET = UUID.randomUUID();
    private static final String ANA = "auth0|ana";

    private final PermissionRepository repository = mock(PermissionRepository.class);
    private final PermissionService service = new PermissionService(repository);

    @Test
    void siOtroPedidoLoCreoPrimeroDevuelveEse() {
        Permission existing = new Permission(SNIPPET, ANA, Role.OWNER);
        when(repository.findBySnippetIdAndUserId(SNIPPET, ANA))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(existing));
        when(repository.save(any(Permission.class)))
                .thenThrow(new DataIntegrityViolationException("duplicado"));

        assertThat(service.grant(SNIPPET, ANA, Role.OWNER)).isSameAs(existing);
    }

    @Test
    void siFalloPorOtraCosaNoEscondeElError() {
        DataIntegrityViolationException error = new DataIntegrityViolationException("otra cosa");
        when(repository.findBySnippetIdAndUserId(SNIPPET, ANA)).thenReturn(Optional.empty());
        when(repository.save(any(Permission.class))).thenThrow(error);

        assertThatThrownBy(() -> service.grant(SNIPPET, ANA, Role.OWNER)).isSameAs(error);
    }
}
