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
    private final UserDirectory directory;

    public UserController(Auth0UserClient users, UserDirectory directory) {
        this.users = users;
        this.directory = directory;
    }

    // Ej.: GET /users?ids=auth0|1,auth0|2
    @GetMapping(params = "ids")
    public List<UserResponse> find(@RequestParam List<String> ids) {
        return directory.find(ids);
    }

    @GetMapping(params = "search")
    public List<UserResponse> search(@RequestParam String search) {
        return users.search(search);
    }
}
