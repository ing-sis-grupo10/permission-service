package ar.edu.austral.grupo10.permission.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

// Un usuario tiene como mucho un permiso por snippet.
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"snippet_id", "user_id"}))
public class Permission {

    @Id @GeneratedValue private UUID id;

    @Column(name = "snippet_id", nullable = false)
    private UUID snippetId;

    // El "sub" del JWT de Auth0, por ejemplo "auth0|65f...".
    @Column(name = "user_id", nullable = false)
    private String userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    // JPA necesita un constructor vacío.
    protected Permission() {}

    public Permission(UUID snippetId, String userId, Role role) {
        this.snippetId = snippetId;
        this.userId = userId;
        this.role = role;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getSnippetId() {
        return snippetId;
    }

    public String getUserId() {
        return userId;
    }

    public Role getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
