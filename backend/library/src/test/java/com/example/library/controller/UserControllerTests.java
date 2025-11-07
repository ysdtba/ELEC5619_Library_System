package com.example.library.controller;

import com.example.library.model.User;
import com.example.library.repository.UserRankView;
import com.example.library.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link UserController}.
 * Pure Mockito test (no Spring context).
 */
class UserControllerTests {

    private UserService userService;
    private UserController controller;

    @BeforeEach
    void setUp() throws Exception {
        userService = mock(UserService.class);
        controller = new UserController();

        // Reflective injection for @Autowired field
        var field = UserController.class.getDeclaredField("userService");
        field.setAccessible(true);
        field.set(controller, userService);
    }

    // ---------- 1) getUserInfoById ----------
    @Test
    void testGetUserInfoById() {
        Map<String, Object> mockInfo = Map.of("id", 1L, "username", "Alice");
        when(userService.getUserInfoById(1L)).thenReturn(mockInfo);

        Map<String, Object> result = controller.getUserInfoById(1L);

        assertEquals("Alice", result.get("username"));
        verify(userService).getUserInfoById(1L);
    }

    // ---------- 2) updateUserStatus ----------
    @Test
    void testUpdateUserStatus() {
        User u = new User();
        u.setUserId(2L);
        u.setUsername("Bob");
        u.setStatus(User.Status.active);

        when(userService.updateUserStatus(2L, User.Status.active)).thenReturn(u);

        User result = controller.updateUserStatus(2L, User.Status.active);

        assertEquals("Bob", result.getUsername());
        assertEquals(User.Status.active, result.getStatus());
        verify(userService).updateUserStatus(2L, User.Status.active);
    }

    // ---------- 3) getActiveRanking ----------
    @Test
    void testGetActiveRanking() {
        Map<String, Object> row = Map.of("id", 3L, "username", "Charlie");
        Page<Map<String, Object>> page = new PageImpl<>(List.of(row));

        when(userService.getActiveRanking(0, 10, "score")).thenReturn(page);

        Page<Map<String, Object>> result = controller.getActiveRanking("score", 0, 10);

        assertEquals(1, result.getTotalElements());
        assertEquals("Charlie", result.getContent().get(0).get("username"));
        verify(userService).getActiveRanking(0, 10, "score");
    }

    // ---------- 4) userRank ----------
    @Test
    void testUserRank() {
        UserRankView view = new UserRankView() {
            @Override
            public String getUsername() { return "Dave"; }

            @Override
            public Integer getMyPoints() { return 100; }

            @Override
            public Integer getMyRank() { return 1; }

            @Override
            public LocalDateTime getPointsUpdatedAt() {
                return LocalDateTime.of(2024, 5, 1, 12, 0);
            }
        };

        when(userService.getUserRank("Dave")).thenReturn(view);

        ResponseEntity<UserRankView> resp = controller.userRank("Dave");

        assertEquals(200, resp.getStatusCodeValue());
        assertNotNull(resp.getBody());
        assertEquals("Dave", resp.getBody().getUsername());
        assertEquals(1, resp.getBody().getMyRank());
        assertEquals(100, resp.getBody().getMyPoints());
        verify(userService).getUserRank("Dave");
    }

    // ---------- 5) getAllUsers ----------
    @Test
    void testGetAllUsers() {
        Map<String, Object> mockResult = Map.of(
                "total", 2,
                "users", List.of(Map.of("username", "Tom"))
        );

        when(userService.getAllUsers("Tom", "active", 0, 10))
                .thenReturn(mockResult);

        ResponseEntity<Map<String, Object>> resp =
                controller.getAllUsers("Tom", "active", 0, 10);

        assertEquals(200, resp.getStatusCodeValue());
        assertNotNull(resp.getBody());
        assertEquals(2, resp.getBody().get("total"));
        assertTrue(((List<?>) resp.getBody().get("users")).size() > 0);

        verify(userService).getAllUsers("Tom", "active", 0, 10);
    }
}
