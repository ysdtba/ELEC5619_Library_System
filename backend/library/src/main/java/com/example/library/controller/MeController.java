package com.example.library.controller;

import com.example.library.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class MeController {
    private final UserService users;
    public MeController(UserService users) { this.users = users; }

    @GetMapping("/me")
    public ResponseEntity<?> me(Principal principal) {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }
        return users.findByEmail(principal.getName())
                .<ResponseEntity<?>>map(u -> ResponseEntity.ok(Map.of(
                        "id", u.getUserId(),
                        "username", u.getUsername(),
                        "email", u.getEmail(),
                        "activityScore", u.getActivityScore(),
                        "role",u.getRole(),
                        "status", u.getStatus(),
                        "createdAt", u.getCreatedAt(),
                        "pointsUpdatedAt",u.getPointsUpdatedAt()
                )))
                .orElseGet(() -> ResponseEntity.status(404).body(Map.of("error", "User not found")));
    }
}