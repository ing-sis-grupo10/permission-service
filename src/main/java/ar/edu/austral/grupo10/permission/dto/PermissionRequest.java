package ar.edu.austral.grupo10.permission.dto;

import ar.edu.austral.grupo10.permission.model.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record PermissionRequest(
        @NotBlank @Size(max = 255) String userId, @NotNull UUID snippetId, @NotNull Role role) {}
