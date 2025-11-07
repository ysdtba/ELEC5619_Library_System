package com.example.library.controller;

import com.example.library.model.User;
import com.example.library.security.JwtService;
import com.example.library.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class AuthControllerTests {

    private UserService userService;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthController authController;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtService = mock(JwtService.class);
        authController = new AuthController(userService, passwordEncoder, jwtService);
    }

    // ---------- Register ----------
    @Test
    void testRegister_Success() {
        AuthController.RegisterRequest req = new AuthController.RegisterRequest();
        req.username = "Alice";
        req.email = "alice@example.com";
        req.password = "password123";

        User mockUser = new User();
        mockUser.setUserId(1L);
        mockUser.setUsername("Alice");
        mockUser.setEmail("alice@example.com");

        when(userService.register(eq("Alice"), eq("password123"), eq("alice@example.com")))
                .thenReturn(mockUser);

        ResponseEntity<AuthController.UserSummary> response = authController.register(req);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Alice", response.getBody().username);
        assertEquals("alice@example.com", response.getBody().email);
        assertEquals(1L, response.getBody().id);
    }

    // ---------- Login Success ----------
    @Test
    void testLogin_Success() {
        AuthController.LoginRequest req = new AuthController.LoginRequest();
        req.email = "bob@example.com";
        req.password = "secret";

        User mockUser = new User();
        mockUser.setUserId(2L);
        mockUser.setUsername("Bob");
        mockUser.setEmail("bob@example.com");
        mockUser.setPasswordHash("hashed-secret");
        mockUser.setRole(User.Role.Reader);
        mockUser.setStatus(User.Status.active);

        when(userService.findByEmail("bob@example.com")).thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("secret", "hashed-secret")).thenReturn(true);
        when(jwtService.generateToken("bob@example.com")).thenReturn("jwt-token");

        ResponseEntity<AuthController.AuthResponse> response = authController.login(req);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        AuthController.AuthResponse body = response.getBody();
        assertNotNull(body);
        assertEquals("Login successful", body.message);
        assertEquals("jwt-token", body.token);
        assertEquals("Reader", body.role);
        assertEquals(2L, body.userId);
        assertEquals("Bob", body.username);
    }

    // ---------- Login Invalid Password ----------
    @Test
    void testLogin_WhenPasswordInvalid_Returns401() {
        AuthController.LoginRequest req = new AuthController.LoginRequest();
        req.email = "bob@example.com";
        req.password = "wrong";

        User mockUser = new User();
        mockUser.setUserId(2L);
        mockUser.setUsername("Bob");
        mockUser.setEmail("bob@example.com");
        mockUser.setPasswordHash("hashed-secret");
        mockUser.setStatus(User.Status.active);

        when(userService.findByEmail("bob@example.com")).thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("wrong", "hashed-secret")).thenReturn(false);

        ResponseEntity<AuthController.AuthResponse> response = authController.login(req);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Invalid email or password", response.getBody().message);
    }

    // ---------- Login User Not Found ----------
    @Test
    void testLogin_WhenUserNotFound_Returns401() {
        AuthController.LoginRequest req = new AuthController.LoginRequest();
        req.email = "unknown@example.com";
        req.password = "secret";

        when(userService.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        ResponseEntity<AuthController.AuthResponse> response = authController.login(req);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Invalid email or password", response.getBody().message);
    }

    // ---------- Login Banned User ----------
    @Test
    void testLogin_WhenUserBanned_Returns403() {
        AuthController.LoginRequest req = new AuthController.LoginRequest();
        req.email = "banned@example.com";
        req.password = "secret";

        User mockUser = new User();
        mockUser.setUserId(99L);
        mockUser.setUsername("BannedUser");
        mockUser.setEmail("banned@example.com");
        mockUser.setPasswordHash("hashed-secret");
        mockUser.setRole(User.Role.Reader);
        mockUser.setStatus(User.Status.banned);

        when(userService.findByEmail("banned@example.com")).thenReturn(Optional.of(mockUser));
        when(passwordEncoder.matches("secret", "hashed-secret")).thenReturn(true);

        ResponseEntity<AuthController.AuthResponse> response = authController.login(req);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Your account has been banned and cannot log in.", response.getBody().message);
    }

    // ---------- Logout ----------
    @Test
    void testLogout_ReturnsSuccess() {
        ResponseEntity<AuthController.AuthResponse> response = authController.logout();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Logged out", response.getBody().message);
    }
}
