package com.example.library.service;

import com.example.library.model.Book;
import com.example.library.model.Notification;
import com.example.library.model.User;
import com.example.library.repository.NotificationRepository;
import com.example.library.repository.UserRepository;
import com.example.library.service.impl.NotificationServiceImpl;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link NotificationServiceImpl}.
 * Covers listMine(), markRead(), markAllRead(), and email notification helpers.
 */
class NotificationServiceTests {

    private NotificationRepository notificationRepo;
    private UserRepository userRepo;
    private EmailService emailService;
    private NotificationServiceImpl service;

    private User user;
    private Book book;

    @BeforeEach
    void setUp() {
        notificationRepo = mock(NotificationRepository.class);
        userRepo = mock(UserRepository.class);
        emailService = mock(EmailService.class);

        service = new NotificationServiceImpl(notificationRepo, userRepo, emailService);

        user = new User();
        user.setUserId(1L);
        user.setEmail("test@example.com");
        user.setUsername("tester");

        book = new Book();
        book.setBookId(10L);
        book.setTitle("Test Book");
    }

    // ---------- listMine ----------
    @Test
    void testListMineUnreadOnly() {
        Notification n1 = Notification.builder().notificationId(1L).user(user).isRead(false).build();
        Notification n2 = Notification.builder().notificationId(2L).user(user).isRead(true).build();

        when(userRepo.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(notificationRepo.findByUserOrderByCreatedAtDesc(user)).thenReturn(List.of(n1, n2));

        List<Notification> list = service.listMine("test@example.com", true);

        assertEquals(1, list.size());
        assertFalse(list.get(0).getIsRead());
        verify(notificationRepo).findByUserOrderByCreatedAtDesc(user);
    }

    @Test
    void testListMineAll() {
        Notification n = Notification.builder().notificationId(1L).user(user).isRead(false).build();

        when(userRepo.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(notificationRepo.findByUserOrderByCreatedAtDesc(user)).thenReturn(List.of(n));

        List<Notification> list = service.listMine("test@example.com", false);

        assertEquals(1, list.size());
        verify(notificationRepo).findByUserOrderByCreatedAtDesc(user);
    }

    @Test
    void testListMineUserNotFound() {
        when(userRepo.findByEmail("x@example.com")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.listMine("x@example.com", false));
    }

    // ---------- markRead ----------
    @Test
    void testMarkReadSuccess() {
        Notification n = Notification.builder()
                .notificationId(5L)
                .user(user)
                .isRead(false)
                .build();

        when(userRepo.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(notificationRepo.findById(5L)).thenReturn(Optional.of(n));

        service.markRead(5L, "test@example.com");

        assertTrue(n.getIsRead());
        verify(notificationRepo).save(n);
    }

    @Test
    void testMarkReadAlreadyRead_NoSave() {
        Notification n = Notification.builder()
                .notificationId(9L)
                .user(user)
                .isRead(true)
                .build();

        when(userRepo.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(notificationRepo.findById(9L)).thenReturn(Optional.of(n));

        service.markRead(9L, "test@example.com");

        verify(notificationRepo, never()).save(any());
    }

    @Test
    void testMarkReadNotOwned() {
        User other = new User();
        other.setUserId(2L);

        Notification n = Notification.builder()
                .notificationId(6L)
                .user(other)
                .isRead(false)
                .build();

        when(userRepo.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(notificationRepo.findById(6L)).thenReturn(Optional.of(n));

        assertThrows(EntityNotFoundException.class, () -> service.markRead(6L, "test@example.com"));
    }

    @Test
    void testMarkReadNotificationNotFound() {
        when(userRepo.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(notificationRepo.findById(7L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.markRead(7L, "test@example.com"));
    }

    @Test
    void testMarkReadUserNotFound() {
        when(userRepo.findByEmail("bad@example.com")).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.markRead(1L, "bad@example.com"));
    }

    // ---------- markAllRead ----------
    @Test
    void testMarkAllReadSomeUnread() {
        Notification n1 = Notification.builder().notificationId(1L).user(user).isRead(false).build();
        Notification n2 = Notification.builder().notificationId(2L).user(user).isRead(true).build();

        when(userRepo.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(notificationRepo.findByUserOrderByCreatedAtDesc(user)).thenReturn(List.of(n1, n2));

        int changed = service.markAllRead("test@example.com");

        assertEquals(1, changed);
        assertTrue(n1.getIsRead());
        verify(notificationRepo).saveAll(anyList());
    }

    @Test
    void testMarkAllReadAllAlreadyRead() {
        Notification n = Notification.builder().notificationId(1L).user(user).isRead(true).build();

        when(userRepo.findByEmail("test@example.com")).thenReturn(Optional.of(user));
        when(notificationRepo.findByUserOrderByCreatedAtDesc(user)).thenReturn(List.of(n));

        int changed = service.markAllRead("test@example.com");

        assertEquals(0, changed);
        verify(notificationRepo, never()).saveAll(anyList());
    }

    // ---------- sendWaitlistNotify ----------
    @Test
    void testSendWaitlistNotifySuccess() {
        when(notificationRepo.save(any(Notification.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        service.sendWaitlistNotify(user, book, LocalDateTime.now().plusDays(1));

        verify(emailService).send(eq("test@example.com"), contains("ready"), contains("Test Book"));
        verify(notificationRepo, atLeast(2)).save(any(Notification.class)); // saved before & after email
    }

    @Test
    void testSendWaitlistNotifyEmailFails() {
        when(notificationRepo.save(any(Notification.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        doThrow(new RuntimeException("SMTP error"))
                .when(emailService).send(anyString(), anyString(), anyString());

        assertDoesNotThrow(() -> service.sendWaitlistNotify(user, book, LocalDateTime.now().plusDays(1)));
        verify(notificationRepo, atLeastOnce()).save(any(Notification.class));
    }

    // ---------- sendHoldExpiredPenalty ----------
    @Test
    void testSendHoldExpiredPenaltySuccess() {
        when(notificationRepo.save(any(Notification.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        service.sendHoldExpiredPenalty(user, book, 5);

        verify(emailService).send(eq("test@example.com"), contains("expired"), contains("5 points"));
        verify(notificationRepo, atLeast(2)).save(any(Notification.class));
    }

    @Test
    void testSendHoldExpiredPenaltyEmailFails() {
        when(notificationRepo.save(any(Notification.class)))
                .thenAnswer(inv -> inv.getArgument(0));
        doThrow(new RuntimeException("Mail error"))
                .when(emailService).send(anyString(), anyString(), anyString());

        assertDoesNotThrow(() -> service.sendHoldExpiredPenalty(user, book, 10));
        verify(notificationRepo, atLeastOnce()).save(any(Notification.class));
    }
}
