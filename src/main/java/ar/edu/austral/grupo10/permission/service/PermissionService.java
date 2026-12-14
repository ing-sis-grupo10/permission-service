package ar.edu.austral.grupo10.permission.service;

import ar.edu.austral.grupo10.permission.model.Permission;
import ar.edu.austral.grupo10.permission.model.Role;
import ar.edu.austral.grupo10.permission.repository.PermissionRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PermissionService {

    private final PermissionRepository repository;

    public PermissionService(PermissionRepository repository) {
        this.repository = repository;
    }

    // Si el usuario ya tiene un permiso sobre el snippet, se devuelve ese y no se crea otro.
    // Sin @Transactional a propósito: cada consulta usa la suya, así después de un guardado que
    // falla se puede volver a leer.
    public Permission grant(UUID snippetId, String userId, Role role) {
        return repository
                .findBySnippetIdAndUserId(snippetId, userId)
                .orElseGet(() -> create(snippetId, userId, role));
    }

    private Permission create(UUID snippetId, String userId, Role role) {
        try {
            return repository.save(new Permission(snippetId, userId, role));
        } catch (DataIntegrityViolationException e) {
            // Otro pedido igual lo creó entre la búsqueda y el guardado.
            return repository.findBySnippetIdAndUserId(snippetId, userId).orElseThrow(() -> e);
        }
    }

    public Optional<Role> roleOf(UUID snippetId, String userId) {
        return repository.findBySnippetIdAndUserId(snippetId, userId).map(Permission::getRole);
    }

    public List<UUID> snippetsOf(String userId, Relation relation) {
        List<Permission> permissions =
                switch (relation) {
                    case OWNED -> repository.findByUserIdAndRole(userId, Role.OWNER);
                    case SHARED -> repository.findByUserIdAndRole(userId, Role.READ);
                    case ALL -> repository.findByUserId(userId);
                };
        return permissions.stream().map(Permission::getSnippetId).toList();
    }

    @Transactional
    public void deleteBySnippet(UUID snippetId) {
        repository.deleteBySnippetId(snippetId);
    }
}
