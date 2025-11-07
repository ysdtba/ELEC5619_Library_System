package com.example.library.controller;

import com.example.library.model.User;
import com.example.library.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link MeController}.
 * Uses MockitoExtension instead of @WebMvcTest for faster pure unit tests.
 */
@ExtendWith(MockitoExtension.class)
class MeControllerTests {

    @InjectMocks
    private MeController controller;

    @Mock
    private UserService userService;

    private User mockUser;

    @BeforeEach
    void setup() {
        mockUser = new User();
        mockUser.setUserId(1L);
        mockUser.setUsername("Tom");
        mockUser.setEmail("tom@example.com");
        mockUser.setActivityScore(120);
        mockUser.setRole(User.Role.Reader);
        mockUser.setStatus(User.Status.active);
        mockUser.setCreatedAt(LocalDateTime.of(2024, 5, 1, 12, 0));
        mockUser.setPointsUpdatedAt(LocalDateTime.of(2024, 6, 1, 12, 0));
    }

    @Test
    void testMeWithoutPrincipal_Returns401() {
        var response = controller.me(null);
        assertEquals(401, response.getStatusCodeValue());
        assertNull(response.getBody());
    }

    @Test
    void testMeWithUserFound_Returns200AndUserInfo() {
        Principal principal = () -> "tom@example.com";
        when(userService.findByEmail("tom@example.com")).thenReturn(Optional.of(mockUser));

        var response = controller.me(principal);

        assertEquals(200, response.getStatusCodeValue());
        assertNotNull(response.getBody());

        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertEquals(1L, body.get("id"));
        assertEquals("Tom", body.get("username"));
        assertEquals("tom@example.com", body.get("email"));
        assertEquals(120, body.get("activityScore"));
        assertEquals(User.Role.Reader, body.get("role"));
        assertEquals(User.Status.active, body.get("status"));
        assertTrue(body.containsKey("createdAt"));
        assertTrue(body.containsKey("pointsUpdatedAt"));
    }

    @Test
    void testMeUserNotFound_Returns404() {
        Principal principal = () -> "ghost@example.com";
        when(userService.findByEmail("ghost@example.com")).thenReturn(Optional.empty());

        var response = controller.me(principal);

        assertEquals(404, response.getStatusCodeValue());
        assertNotNull(response.getBody());

        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertTrue(body.containsKey("error"));
        assertEquals("User not found", body.get("error"));
    }
}
