package com.example.library.controller;

import com.example.library.model.User;
import com.example.library.repository.UserRankView;
import com.example.library.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping(path="/api")
public class UserController {

    @Autowired
    private UserService userService;

    @GetMapping("/{id}")
    public Map<String, Object> getUserInfoById(@PathVariable("id") Long userId) {
        return userService.getUserInfoById(userId);
    }

    @PutMapping(path="/{id}/status")
    public User updateUserStatus(@PathVariable("id") Long userId,
                                 @RequestParam("status") User.Status status) {
        return userService.updateUserStatus(userId, status);
    }

    @GetMapping("/ranking")
    public Page<Map<String, Object>> getActiveRanking(
            @RequestParam String filterBy,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return userService.getActiveRanking(page, size, filterBy);
    }

    @GetMapping("/user-rank")
    public ResponseEntity<UserRankView> userRank(@RequestParam String username) {
        return ResponseEntity.ok(userService.getUserRank(username));
    }

    @GetMapping("/getAllUsers")
    public ResponseEntity<Map<String, Object>> getAllUsers(
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Map<String, Object> result = userService.getAllUsers(username, status, page, size);
        return ResponseEntity.ok(result);
    }
}
