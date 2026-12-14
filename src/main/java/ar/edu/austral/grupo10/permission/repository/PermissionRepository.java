package ar.edu.austral.grupo10.permission.repository;

import ar.edu.austral.grupo10.permission.model.Permission;
import ar.edu.austral.grupo10.permission.model.Role;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

// Spring Data arma las consultas a partir del nombre de cada método.
public interface PermissionRepository extends JpaRepository<Permission, UUID> {

    Optional<Permission> findBySnippetIdAndUserId(UUID snippetId, String userId);

    List<Permission> findByUserId(String userId);

    List<Permission> findByUserIdAndRole(String userId, Role role);

    void deleteBySnippetId(UUID snippetId);
}
