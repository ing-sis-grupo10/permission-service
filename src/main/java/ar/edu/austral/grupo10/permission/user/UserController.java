package ar.edu.austral.grupo10.permission.user;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
public class UserController {

    private final Auth0UserClient users;

    public UserController(Auth0UserClient users) {
        this.users = users;
    }

    @GetMapping
    public List<UserResponse> search(@RequestParam String search) {
        return users.search(search);
    }
}
