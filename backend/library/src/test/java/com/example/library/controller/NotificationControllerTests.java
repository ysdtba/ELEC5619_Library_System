package com.example.library.controller;

import com.example.library.model.Notification;
import com.example.library.repository.NotificationRepository;
import com.example.library.service.EmailService;
import com.example.library.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link NotificationController}.
 * Pure Mockito test (no Spring context needed).
 */
class NotificationControllerTests {

    private NotificationService notificationService;
    private NotificationRepository notificationRepo;
    private EmailService emailService;
    private NotificationController controller;
    private Authentication auth;

    @BeforeEach
    void setUp() {
        notificationService = mock(NotificationService.class);
        notificationRepo = mock(NotificationRepository.class);
        emailService = mock(EmailService.class);
        controller = new NotificationController(notificationService, notificationRepo, emailService);

        auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("testuser");
    }

    @Test
    void testMyNotificationsUnauthorized() {
        ResponseEntity<?> response = controller.myNotifications(true, null);
        assertEquals(401, response.getStatusCodeValue());
        assertTrue(((Map<?, ?>) response.getBody()).containsKey("error"));
    }

    @Test
    void testMyNotificationsSuccess() {
        Notification n = new Notification();
        n.setNotificationId(1L);
        n.setMessage("Hello!");
        n.setCreatedAt(LocalDateTime.now());

        when(notificationService.listMine("testuser", true)).thenReturn(List.of(n));

        ResponseEntity<?> response = controller.myNotifications(true, auth);
        assertEquals(200, response.getStatusCodeValue());

        List<?> list = (List<?>) response.getBody();
        assertEquals(1, list.size());
        verify(notificationService).listMine("testuser", true);
    }

    @Test
    void testMarkReadUnauthorized() {
        ResponseEntity<?> response = controller.markRead(5L, null);
        assertEquals(401, response.getStatusCodeValue());
        assertEquals("Unauthorized", ((Map<?, ?>) response.getBody()).get("error"));
    }

    @Test
    void testMarkReadSuccess() {
        doNothing().when(notificationService).markRead(5L, "testuser");

        ResponseEntity<?> response = controller.markRead(5L, auth);
        assertEquals(200, response.getStatusCodeValue());

        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertEquals(5L, body.get("notificationId"));
        assertEquals("read", body.get("status"));
        assertEquals("Notification marked as read", body.get("message"));

        verify(notificationService).markRead(5L, "testuser");
    }

    @Test
    void testMarkAllUnauthorized() {
        ResponseEntity<?> response = controller.markAll(null);
        assertEquals(401, response.getStatusCodeValue());
        assertEquals("Unauthorized", ((Map<?, ?>) response.getBody()).get("error"));
    }

    @Test
    void testMarkAllSuccess() {
        when(notificationService.markAllRead("testuser")).thenReturn(3);

        ResponseEntity<?> response = controller.markAll(auth);
        assertEquals(200, response.getStatusCodeValue());

        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertEquals(3, body.get("updated"));
        assertEquals("All notifications marked as read", body.get("message"));
        verify(notificationService).markAllRead("testuser");
    }

    @Test
    void testGetUserNotifications() {
        Notification n = new Notification();
        n.setNotificationId(10L);
        n.setMessage("Your book is ready");
        n.setCreatedAt(LocalDateTime.now());

        when(notificationRepo.findByUser_UserIdOrderByCreatedAtDesc(99L))
                .thenReturn(List.of(n));

        ResponseEntity<List<Notification>> response = controller.getUserNotifications(99L);

        assertEquals(200, response.getStatusCodeValue());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        assertEquals("Your book is ready", response.getBody().get(0).getMessage());
    }

    @Test
    void testSendEmail() {
        doNothing().when(emailService).send(eq("someone@example.com"),
                anyString(), anyString());

        String result = controller.testSend("someone@example.com");

        assertTrue(result.contains("Mail sending triggered"));
        verify(emailService).send(eq("someone@example.com"),
                eq("Test Email from Library System"),
                eq("This is a test email via Gmail SMTP!"));
    }
}
