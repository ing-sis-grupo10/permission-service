package ar.edu.austral.grupo10.permission.controller;

import ar.edu.austral.grupo10.permission.dto.PermissionRequest;
import ar.edu.austral.grupo10.permission.dto.PermissionResponse;
import ar.edu.austral.grupo10.permission.model.Role;
import ar.edu.austral.grupo10.permission.service.PermissionService;
import ar.edu.austral.grupo10.permission.service.Relation;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/permissions")
public class PermissionController {

    private final PermissionService service;

    public PermissionController(PermissionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PermissionResponse create(@Valid @RequestBody PermissionRequest request) {
        return PermissionResponse.from(
                service.grant(request.snippetId(), request.userId(), request.role()));
    }

    @GetMapping("/check")
    public ResponseEntity<Map<String, Role>> check(
            @RequestParam String userId, @RequestParam UUID snippetId) {
        return service.roleOf(snippetId, userId)
                .map(role -> ResponseEntity.ok(Map.of("role", role)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/snippets")
    public List<UUID> snippets(
            @RequestParam String userId, @RequestParam(defaultValue = "ALL") Relation relation) {
        return service.snippetsOf(userId, relation);
    }

    @DeleteMapping("/snippets/{snippetId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID snippetId) {
        service.deleteBySnippet(snippetId);
    }
}
