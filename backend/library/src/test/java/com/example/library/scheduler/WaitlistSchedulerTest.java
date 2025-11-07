package com.example.library.scheduler;

import com.example.library.model.Book;
import com.example.library.model.User;
import com.example.library.model.WaitingList;
import com.example.library.repository.BookRepository;
import com.example.library.repository.UserRepository;
import com.example.library.repository.WaitingListRepository;
import com.example.library.service.NotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link WaitlistScheduler}.
 * Covers expiration, user penalty, and cascading notifications.
 */
class WaitlistSchedulerTest {

    private WaitingListRepository waitingRepo;
    private BookRepository bookRepo;
    private UserRepository userRepo;
    private NotificationService notificationService;
    private WaitlistScheduler scheduler;

    private Book book;
    private User user;
    private WaitingList expired;

    @BeforeEach
    void setUp() {
        waitingRepo = mock(WaitingListRepository.class);
        bookRepo = mock(BookRepository.class);
        userRepo = mock(UserRepository.class);
        notificationService = mock(NotificationService.class);

        scheduler = new WaitlistScheduler(waitingRepo, bookRepo, userRepo, notificationService);

        book = new Book();
        book.setBookId(10L);
        book.setTitle("Test Book");
        book.setCopiesAvailable(0);

        user = new User();
        user.setUserId(1L);
        user.setUsername("Tom");
        user.setActivityScore(100);

        expired = new WaitingList();
        expired.setWaitingId(100L);
        expired.setBook(book);
        expired.setUser(user);
        expired.setStatus(WaitingList.Status.notified);
        expired.setExpireTime(LocalDateTime.now().minusHours(1));
    }

    @Test
    void testNoExpiredRecords() {
        when(waitingRepo.findByStatusAndExpireTimeBefore(eq(WaitingList.Status.notified), any()))
                .thenReturn(Collections.emptyList());

        scheduler.expireHoldsAndCascade();

        verifyNoInteractions(bookRepo, userRepo, notificationService);
    }

    @Test
    void testExpireWithoutNextWaiting() {
        when(waitingRepo.findByStatusAndExpireTimeBefore(eq(WaitingList.Status.notified), any()))
                .thenReturn(Collections.singletonList(expired));
        when(waitingRepo.findFirstByBookAndStatusOrderByJoinedAtAsc(book, WaitingList.Status.waiting))
                .thenReturn(Optional.empty());

        scheduler.expireHoldsAndCascade();

        verify(waitingRepo).save(expired);
        verify(userRepo).save(user);
        verify(notificationService).sendHoldExpiredPenalty(eq(user), eq(book), eq(10));
        verify(bookRepo, atLeastOnce()).save(book);

        assertEquals(WaitingList.Status.expired, expired.getStatus());
        assertTrue(user.getActivityScore() < 100, "User points should be reduced.");
        assertTrue(book.getCopiesAvailable() > 0, "The number of available copies of the book should be increased.");
    }

    @Test
    void testExpireAndNotifyNext() {
        when(waitingRepo.findByStatusAndExpireTimeBefore(eq(WaitingList.Status.notified), any()))
                .thenReturn(Collections.singletonList(expired));

        User nextUser = new User();
        nextUser.setUserId(2L);
        nextUser.setUsername("Jerry");

        WaitingList next = new WaitingList();
        next.setWaitingId(200L);
        next.setBook(book);
        next.setUser(nextUser);
        next.setStatus(WaitingList.Status.waiting);

        book.setCopiesAvailable(1);

        when(waitingRepo.findFirstByBookAndStatusOrderByJoinedAtAsc(book, WaitingList.Status.waiting))
                .thenReturn(Optional.of(next))
                .thenReturn(Optional.empty());

        scheduler.expireHoldsAndCascade();

        verify(waitingRepo).save(expired);
        verify(userRepo).save(user);
        verify(notificationService).sendHoldExpiredPenalty(eq(user), eq(book), eq(10));

        verify(waitingRepo).save(next);
        verify(notificationService).sendWaitlistNotify(eq(nextUser), eq(book), any(LocalDateTime.class));
        verify(bookRepo, atLeastOnce()).save(book);

        assertEquals(WaitingList.Status.notified, next.getStatus());
        assertNotNull(next.getExpireTime());
        assertTrue(next.getExpireTime().isAfter(LocalDateTime.now().minusMinutes(10)));
    }

    @Test
    void testExpireButNoCopiesAvailable_NoNotifyNext() {
        book.setCopiesAvailable(0);
        when(waitingRepo.findByStatusAndExpireTimeBefore(eq(WaitingList.Status.notified), any()))
                .thenReturn(Collections.singletonList(expired));
        when(waitingRepo.findFirstByBookAndStatusOrderByJoinedAtAsc(book, WaitingList.Status.waiting))
                .thenReturn(Optional.empty());

        scheduler.expireHoldsAndCascade();

        verify(notificationService, never()).sendWaitlistNotify(any(), any(), any());
    }
}
