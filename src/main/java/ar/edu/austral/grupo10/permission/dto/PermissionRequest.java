package ar.edu.austral.grupo10.permission.dto;

import ar.edu.austral.grupo10.permission.model.Role;
import java.util.UUID;

public record PermissionRequest(String userId, UUID snippetId, Role role) {}
