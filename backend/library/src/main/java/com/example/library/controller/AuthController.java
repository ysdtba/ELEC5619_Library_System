package com.example.library.controller;

import com.example.library.security.JwtService;
import com.example.library.model.User;
import com.example.library.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(UserService users, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    public static class RegisterRequest {
        @NotBlank @Size(min = 2, max = 50)
        public String username;
        @NotBlank @Email @Size(max = 100)
        public String email;
        @NotBlank @Size(min = 6, max = 100)
        public String password;
        public String role;
    }

    public static class UserSummary {
        public Long id;
        public String username;
        public String email;

        public UserSummary(Long id, String username, String email) {
            this.id = id; this.username = username; this.email = email;
        }
    }

    public static class LoginRequest {
        @NotBlank @Email
        public String email;
        @NotBlank
        public String password;
    }

    public static class AuthResponse {
        public String message;
        public String token;
        public String role;
        public Long userId;
        public String username; // NEW: expose username on login

        public AuthResponse(String message) { this.message = message; }

        // NEW convenience ctor including username
        public AuthResponse(String message, String token, String role, Long userId, String username) {
            this.message = message; this.token = token; this.role = role; this.userId = userId; this.username = username;
        }
    }

    @PostMapping(value="/register", consumes="application/json", produces="application/json")
    public ResponseEntity<UserSummary> register(@Valid @RequestBody RegisterRequest req) {
        User created = users.register(req.username, req.password, req.email);
        var body = new UserSummary(created.getUserId(), created.getUsername(), created.getEmail());
        return ResponseEntity
                .created(java.net.URI.create("/api/users/" + created.getUserId()))
                .body(body);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        Optional<User> maybe = users.findByEmail(req.email);

        if (maybe.isPresent() && passwordEncoder.matches(req.password, maybe.get().getPasswordHash())) {
            User user = maybe.get();

            if ("banned".equalsIgnoreCase(user.getStatus().name())) {
                return ResponseEntity
                        .status(403)
                        .body(new AuthResponse("Your account has been banned and cannot log in."));
            }

            String role = user.getRole().name();
            String token = jwtService.generateToken(user.getEmail());

            return ResponseEntity.ok(new AuthResponse(
                    "Login successful",
                    token,
                    role,
                    user.getUserId(),
                    user.getUsername()
            ));
        }

        return ResponseEntity.status(401)
                .body(new AuthResponse("Invalid email or password"));
    }


    @PostMapping("/logout")
    public ResponseEntity<AuthResponse> logout() {
        return ResponseEntity.ok(new AuthResponse("Logged out"));
    }
}
