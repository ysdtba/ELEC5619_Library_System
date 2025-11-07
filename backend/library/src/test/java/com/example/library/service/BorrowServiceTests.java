package com.example.library.service;

import com.example.library.model.*;
import com.example.library.repository.*;
import com.example.library.service.impl.BorrowServiceImpl;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link BorrowServiceImpl}.
 * Covers borrowing, returning, cancellation, approval, and record listing.
 */
class BorrowServiceTests {

    private BookRepository bookRepo;
    private UserRepository userRepo;
    private BorrowRecordRepository borrowRepo;
    private WaitingListRepository waitingRepo;
    private NotificationRepository notificationRepo;
    private ReservationRepository reservationRepo;
    private EmailService emailService;

    private BorrowServiceImpl service;
    private User activeUser;
    private Book book;

    @BeforeEach
    void setUp() {
        bookRepo = mock(BookRepository.class);
        userRepo = mock(UserRepository.class);
        borrowRepo = mock(BorrowRecordRepository.class);
        waitingRepo = mock(WaitingListRepository.class);
        notificationRepo = mock(NotificationRepository.class);
        reservationRepo = mock(ReservationRepository.class);
        emailService = mock(EmailService.class);

        service = new BorrowServiceImpl(bookRepo, userRepo, borrowRepo, waitingRepo,
                notificationRepo, reservationRepo, emailService);

        activeUser = new User();
        activeUser.setUserId(1L);
        activeUser.setUsername("Tom");
        activeUser.setEmail("tom@example.com");
        activeUser.setStatus(User.Status.active);

        book = new Book();
        book.setBookId(10L);
        book.setTitle("Test Book");
        book.setCopiesAvailable(1);
    }

    // ---------- borrow() ----------
    @Test
    void testBorrowSuccess() {
        when(userRepo.findById(1L)).thenReturn(Optional.of(activeUser));
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(borrowRepo.findByBookAndUserAndStatus(book, activeUser, BorrowRecord.Status.borrowed))
                .thenReturn(Optional.empty());
        when(waitingRepo.findByBookAndUserAndStatus(book, activeUser, WaitingList.Status.notified))
                .thenReturn(Optional.empty());
        when(reservationRepo.findTopByBookAndUserOrderByReservedAtDesc(book, activeUser))
                .thenReturn(Optional.empty());

        BorrowRecord record = service.borrow(10L, 1L);

        assertEquals(BorrowRecord.Status.borrowed, record.getStatus());
        verify(bookRepo).save(book);
        verify(borrowRepo).save(any(BorrowRecord.class));
    }

    @Test
    void testBorrowUserNotFound() {
        when(userRepo.findById(99L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.borrow(10L, 99L));
    }

    @Test
    void testBorrowUserInactive() {
        activeUser.setStatus(User.Status.banned);
        when(userRepo.findById(1L)).thenReturn(Optional.of(activeUser));
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        assertThrows(IllegalArgumentException.class, () -> service.borrow(10L, 1L));
    }

    @Test
    void testBorrowBookNotFound() {
        when(userRepo.findById(1L)).thenReturn(Optional.of(activeUser));
        when(bookRepo.findById(10L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.borrow(10L, 1L));
    }

    @Test
    void testBorrowAlreadyBorrowed() {
        when(userRepo.findById(1L)).thenReturn(Optional.of(activeUser));
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(borrowRepo.findByBookAndUserAndStatus(book, activeUser, BorrowRecord.Status.borrowed))
                .thenReturn(Optional.of(new BorrowRecord()));
        assertThrows(IllegalArgumentException.class, () -> service.borrow(10L, 1L));
    }

    @Test
    void testBorrowNoCopiesAvailable() {
        book.setCopiesAvailable(0);
        when(userRepo.findById(1L)).thenReturn(Optional.of(activeUser));
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(borrowRepo.findByBookAndUserAndStatus(book, activeUser, BorrowRecord.Status.borrowed))
                .thenReturn(Optional.empty());
        when(waitingRepo.findByBookAndUserAndStatus(book, activeUser, WaitingList.Status.notified))
                .thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.borrow(10L, 1L));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    }

    // ---------- returnBook() ----------
    @Test
    void testReturnBookSuccess() {
        BorrowRecord record = new BorrowRecord();
        record.setBook(book);
        record.setUser(activeUser);
        record.setStatus(BorrowRecord.Status.borrowed);

        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(borrowRepo.findFirstByUser_UserIdAndBook_BookIdAndStatus(1L, 10L, BorrowRecord.Status.borrowed))
                .thenReturn(Optional.of(record));

        BorrowRecord returned = service.returnBook(10L, 1L);
        assertEquals(BorrowRecord.Status.returned, returned.getStatus());
        verify(userRepo).save(activeUser);
        verify(bookRepo).save(book);
    }

    @Test
    void testReturnBookNotFound() {
        when(bookRepo.findById(10L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.returnBook(10L, 1L));
    }

    @Test
    void testReturnBookNoActiveBorrow() {
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(borrowRepo.findFirstByUser_UserIdAndBook_BookIdAndStatus(1L, 10L, BorrowRecord.Status.borrowed))
                .thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.returnBook(10L, 1L));
    }

    // ---------- cancelReservation() ----------
    @Test
    void testCancelReservationWaiting() {
        WaitingList wl = new WaitingList();
        wl.setBook(book);
        wl.setUser(activeUser);
        wl.setStatus(WaitingList.Status.waiting);

        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(userRepo.findById(1L)).thenReturn(Optional.of(activeUser));
        when(waitingRepo.findByBookAndUserAndStatus(book, activeUser, WaitingList.Status.waiting))
                .thenReturn(Optional.of(wl));
        when(waitingRepo.findByBookAndUserAndStatus(book, activeUser, WaitingList.Status.notified))
                .thenReturn(Optional.empty());

        service.cancelReservation(10L, 1L);
        verify(waitingRepo).save(any(WaitingList.class));
    }

    @Test
    void testCancelReservationNotFound() {
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(userRepo.findById(1L)).thenReturn(Optional.of(activeUser));
        when(waitingRepo.findByBookAndUserAndStatus(book, activeUser, WaitingList.Status.waiting))
                .thenReturn(Optional.empty());
        when(waitingRepo.findByBookAndUserAndStatus(book, activeUser, WaitingList.Status.notified))
                .thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.cancelReservation(10L, 1L));
    }

    @Test
    void testCancelReservationNotifiedTriggersNext() {
        WaitingList wl = new WaitingList();
        wl.setBook(book);
        wl.setUser(activeUser);
        wl.setStatus(WaitingList.Status.notified);

        WaitingList next = new WaitingList();
        next.setBook(book);
        next.setUser(new User());
        next.setStatus(WaitingList.Status.waiting);

        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(userRepo.findById(1L)).thenReturn(Optional.of(activeUser));
        when(waitingRepo.findByBookAndUserAndStatus(book, activeUser, WaitingList.Status.waiting))
                .thenReturn(Optional.empty());
        when(waitingRepo.findByBookAndUserAndStatus(book, activeUser, WaitingList.Status.notified))
                .thenReturn(Optional.of(wl));
        when(waitingRepo.findFirstByBookAndStatusOrderByJoinedAtAsc(book, WaitingList.Status.waiting))
                .thenReturn(Optional.of(next));

        service.cancelReservation(10L, 1L);
        verify(waitingRepo, atLeast(2)).save(any(WaitingList.class));
        verify(notificationRepo).save(any(Notification.class));
    }

    // ---------- approveReservation() ----------
    @Test
    void testApproveReservationApproveSuccess() {
        WaitingList wl = new WaitingList();
        wl.setWaitingId(100L);
        wl.setBook(book);
        wl.setUser(activeUser);
        wl.setStatus(WaitingList.Status.waiting);

        when(waitingRepo.findById(100L)).thenReturn(Optional.of(wl));
        when(reservationRepo.findTopByBookAndUserOrderByReservedAtDesc(book, activeUser))
                .thenReturn(Optional.empty());

        WaitingList result = service.approveReservation(100L, true);
        assertEquals(WaitingList.Status.notified, result.getStatus());
        verify(notificationRepo, atLeastOnce()).save(any(Notification.class));
    }

    @Test
    void testApproveReservationReject() {
        WaitingList wl = new WaitingList();
        wl.setWaitingId(200L);
        wl.setBook(book);
        wl.setUser(activeUser);
        wl.setStatus(WaitingList.Status.waiting);

        when(waitingRepo.findById(200L)).thenReturn(Optional.of(wl));
        when(reservationRepo.findTopByBookAndUserOrderByReservedAtDesc(book, activeUser))
                .thenReturn(Optional.empty());

        WaitingList result = service.approveReservation(200L, false);
        assertEquals(WaitingList.Status.canceled, result.getStatus());
        verify(notificationRepo).save(any(Notification.class));
    }

    @Test
    void testApproveReservationRecordNotFound() {
        when(waitingRepo.findById(999L)).thenReturn(Optional.empty());
        assertThrows(EntityNotFoundException.class, () -> service.approveReservation(999L, true));
    }

    @Test
    void testApproveReservationStatusNotWaiting() {
        WaitingList wl = new WaitingList();
        wl.setWaitingId(300L);
        wl.setBook(book);
        wl.setUser(activeUser);
        wl.setStatus(WaitingList.Status.canceled);

        when(waitingRepo.findById(300L)).thenReturn(Optional.of(wl));
        assertThrows(IllegalArgumentException.class, () -> service.approveReservation(300L, true));
    }

    // ---------- getBorrowRecords() ----------
    @Test
    void testGetBorrowRecordsSuccess() {
        BorrowRecord br = new BorrowRecord();
        br.setBook(book);
        br.setStatus(BorrowRecord.Status.borrowed);
        br.setBorrowDate(LocalDateTime.now());

        Page<BorrowRecord> page = new PageImpl<>(List.of(br));
        when(borrowRepo.findByUser_UserId(eq(1L), any(Pageable.class))).thenReturn(page);

        Map<String, Object> result = service.getBorrowRecords(1L, "", 0, 5);
        assertTrue(result.containsKey("content"));
        assertEquals(1, ((List<?>) result.get("content")).size());
    }

    @Test
    void testGetBorrowRecordsInvalidStatus() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getBorrowRecords(1L, "invalidStatus", 0, 5));
    }

    @Test
    void testGetBorrowRecordsWithStatus() {
        BorrowRecord br = new BorrowRecord();
        br.setBook(book);
        br.setStatus(BorrowRecord.Status.borrowed);
        br.setBorrowDate(LocalDateTime.now());

        Page<BorrowRecord> page = new PageImpl<>(List.of(br));
        when(borrowRepo.findByUser_UserIdAndStatus(eq(1L), eq(BorrowRecord.Status.borrowed), any(Pageable.class)))
                .thenReturn(page);

        Map<String, Object> result = service.getBorrowRecords(1L, "borrowed", 0, 5);
        assertEquals(1, ((List<?>) result.get("content")).size());
    }
}
