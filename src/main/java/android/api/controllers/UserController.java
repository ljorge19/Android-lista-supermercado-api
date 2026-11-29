package android.api.controllers;

import android.api.model.User;
import android.api.persistence.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
public class UserController {
    private final UserRepository users;
    private final PasswordEncoder passwords;

    public UserController(UserRepository users, PasswordEncoder passwords) {
        this.users = users;
        this.passwords = passwords;
    }

    public record Registration(String login, String name, String password) {}
    public record UserResponse(String id, String login, String name) {}

    @PostMapping
    public ResponseEntity<UserResponse> register(@RequestBody Registration request) {
        if (request.login() == null || request.login().isBlank()
                || !request.login().equals(request.login().trim())
                || request.login().contains(":")
                || request.name() == null || request.name().isBlank()
                || request.password() == null || request.password().isBlank()
                || request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            return ResponseEntity.badRequest().build();
        }
        if (users.findByLogin(request.login()) != null) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        try {
            User saved = users.save(new User(request.login(), request.name(), passwords.encode(request.password())));
            return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(saved));
        } catch (DuplicateKeyException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(Principal principal) {
        return users.findById(principal.getName())
                .map(user -> ResponseEntity.ok(toResponse(user)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getLogin(), user.getName());
    }
}
