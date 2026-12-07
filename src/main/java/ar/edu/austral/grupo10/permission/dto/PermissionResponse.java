package ar.edu.austral.grupo10.permission.dto;

import ar.edu.austral.grupo10.permission.model.Permission;
import ar.edu.austral.grupo10.permission.model.Role;
import java.util.UUID;

public record PermissionResponse(String userId, UUID snippetId, Role role) {

    public static PermissionResponse from(Permission permission) {
        return new PermissionResponse(
                permission.getUserId(), permission.getSnippetId(), permission.getRole());
    }
}
