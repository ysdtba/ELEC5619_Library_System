package com.example.library.service;

import com.example.library.model.*;
import com.example.library.repository.*;
import com.example.library.service.impl.ReservationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.*;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ReservationServiceImpl}.
 */
class ReservationServiceTests {

    private ReservationRepository reservationRepo;
    private UserRepository userRepo;
    private BookRepository bookRepo;
    private WaitingListRepository waitingListRepo;
    private NotificationRepository notificationRepo;
    private ReservationServiceImpl service;

    private User user;
    private Book book;

    @BeforeEach
    void setUp() {
        reservationRepo = mock(ReservationRepository.class);
        userRepo = mock(UserRepository.class);
        bookRepo = mock(BookRepository.class);
        waitingListRepo = mock(WaitingListRepository.class);
        notificationRepo = mock(NotificationRepository.class);

        service = new ReservationServiceImpl(reservationRepo, userRepo, bookRepo, waitingListRepo, notificationRepo);

        user = new User();
        user.setUserId(1L);
        user.setUsername("Tom");
        user.setEmail("tom@example.com");

        book = new Book();
        book.setBookId(10L);
        book.setTitle("Test Book");
    }

    // ---------- createReservation ----------
    @Test
    void testCreateReservationSuccess() {
        when(userRepo.findById(1L)).thenReturn(Optional.of(user));
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(reservationRepo.existsByUserAndBookAndStatusIn(any(), any(), anyList())).thenReturn(false);

        Map<String, Object> result = service.createReservation(1L, 10L);

        assertTrue((Boolean) result.get("success"));
        assertEquals("Reservation created successfully.", result.get("message"));
        verify(reservationRepo).save(any(Reservation.class));
    }

    @Test
    void testCreateReservationAlreadyExists() {
        when(userRepo.findById(1L)).thenReturn(Optional.of(user));
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(reservationRepo.existsByUserAndBookAndStatusIn(any(), any(), anyList())).thenReturn(true);

        Map<String, Object> result = service.createReservation(1L, 10L);

        assertFalse((Boolean) result.get("success"));
        assertEquals("You already have a reservation for this book.", result.get("message"));
        verify(reservationRepo, never()).save(any());
    }

    @Test
    void testCreateReservationUserNotFound() {
        when(userRepo.findById(1L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.createReservation(1L, 10L));
    }

    @Test
    void testCreateReservationBookNotFound() {
        when(userRepo.findById(1L)).thenReturn(Optional.of(user));
        when(bookRepo.findById(10L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.createReservation(1L, 10L));
    }

    // ---------- getReservations ----------
    @Test
    void testGetReservations() {
        Reservation r = new Reservation();
        r.setReservationId(5L);
        r.setUser(user);
        r.setBook(book);
        r.setStatus(Reservation.Status.pending);
        r.setReservedAt(LocalDateTime.now());

        Page<Reservation> page = new PageImpl<>(List.of(r));

        when(reservationRepo.findAllWithFilter(eq("Tom"), eq("Test Book"), any(Pageable.class)))
                .thenReturn(page);

        Page<Map<String, Object>> result = service.getReservations(0, 10, "Tom", "Test Book");

        assertEquals(1, result.getTotalElements());
        assertEquals("Tom", result.getContent().get(0).get("username"));
        assertEquals("Test Book", result.getContent().get(0).get("bookTitle"));
    }

    // ---------- updateReservationStatus ----------
    @Test
    void testUpdateReservationStatusActivateCreatesWaiting() {
        Reservation res = new Reservation();
        res.setReservationId(100L);
        res.setUser(user);
        res.setBook(book);
        res.setStatus(Reservation.Status.pending);

        when(reservationRepo.findById(100L)).thenReturn(Optional.of(res));
        when(waitingListRepo.existsByUser_UserIdAndBook_BookIdAndStatusIn(anyLong(), anyLong(), anyList()))
                .thenReturn(false);

        Map<String, Object> result = service.updateReservationStatus(100L, "active");

        assertTrue((Boolean) result.get("success"));
        assertEquals("active", result.get("newStatus"));
        assertTrue((Boolean) result.get("waitingListCreated"));
        verify(waitingListRepo).save(any(WaitingList.class));
        verify(notificationRepo).save(any(Notification.class));
    }

    @Test
    void testUpdateReservationStatusActivateAlreadyInWaiting() {
        Reservation res = new Reservation();
        res.setReservationId(101L);
        res.setUser(user);
        res.setBook(book);
        res.setStatus(Reservation.Status.pending);

        when(reservationRepo.findById(101L)).thenReturn(Optional.of(res));
        when(waitingListRepo.existsByUser_UserIdAndBook_BookIdAndStatusIn(anyLong(), anyLong(), anyList()))
                .thenReturn(true);

        Map<String, Object> result = service.updateReservationStatus(101L, "active");

        assertFalse((Boolean) result.get("waitingListCreated"));
        assertTrue((Boolean) result.get("success"));
        verify(waitingListRepo, never()).save(any());
    }

    @Test
    void testUpdateReservationStatusCancelledWithWaiting() {
        Reservation res = new Reservation();
        res.setReservationId(200L);
        res.setUser(user);
        res.setBook(book);
        res.setStatus(Reservation.Status.active);

        WaitingList wl = new WaitingList();
        wl.setReservation(res);
        wl.setStatus(WaitingList.Status.waiting);

        when(reservationRepo.findById(200L)).thenReturn(Optional.of(res));
        when(waitingListRepo.findByReservation_ReservationId(200L)).thenReturn(Optional.of(wl));

        Map<String, Object> result = service.updateReservationStatus(200L, "cancelled");

        assertTrue((Boolean) result.get("waitingListUpdated"));
        assertEquals("cancelled", result.get("newStatus"));
        verify(waitingListRepo).save(any(WaitingList.class));
        verify(notificationRepo).save(any(Notification.class));
    }

    @Test
    void testUpdateReservationStatusCancelledWithoutWaiting() {
        Reservation res = new Reservation();
        res.setReservationId(201L);
        res.setUser(user);
        res.setBook(book);
        res.setStatus(Reservation.Status.active);

        when(reservationRepo.findById(201L)).thenReturn(Optional.of(res));
        when(waitingListRepo.findByReservation_ReservationId(201L)).thenReturn(Optional.empty());

        Map<String, Object> result = service.updateReservationStatus(201L, "cancelled");

        assertFalse((Boolean) result.get("waitingListUpdated"));
        assertTrue((Boolean) result.get("success"));
        verify(notificationRepo).save(any(Notification.class));
    }

    @Test
    void testUpdateReservationStatusInvalid() {
        Reservation res = new Reservation();
        res.setReservationId(999L);
        res.setUser(user);
        res.setBook(book);
        res.setStatus(Reservation.Status.pending);

        when(reservationRepo.findById(999L)).thenReturn(Optional.of(res));

        Map<String, Object> result = service.updateReservationStatus(999L, "unknown");
        assertFalse((Boolean) result.get("success"));
        assertEquals("Invalid status. Only 'active' or 'cancelled' are allowed.", result.get("message"));
    }

    @Test
    void testUpdateReservationStatusNotFound() {
        when(reservationRepo.findById(500L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.updateReservationStatus(500L, "active"));
    }

    // ---------- getUserReservations ----------
    @Test
    void testGetUserReservationsSuccess() {
        Reservation r = new Reservation();
        r.setUser(user);
        r.setBook(book);
        r.setStatus(Reservation.Status.active);
        r.setReservedAt(LocalDateTime.now());
        Page<Reservation> page = new PageImpl<>(List.of(r));

        when(reservationRepo.findUserReservations(eq(1L), eq(Reservation.Status.active), anyString(), any(Pageable.class)))
                .thenReturn(page);

        Map<String, Object> result = service.getUserReservations(1L, "Test Book", "active", 0, 10);

        List<?> content = (List<?>) result.get("content");
        assertEquals(1, content.size());
        Map<?, ?> item = (Map<?, ?>) content.get(0);
        assertEquals("Tom", item.get("username"));
        assertEquals("Test Book", item.get("bookTitle"));
    }

    @Test
    void testGetUserReservationsInvalidStatus() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getUserReservations(1L, "Book", "unknown", 0, 5));
    }

    @Test
    void testGetUserReservationsDefaultActive() {
        Reservation r = new Reservation();
        r.setUser(user);
        r.setBook(book);
        r.setStatus(Reservation.Status.active);
        Page<Reservation> page = new PageImpl<>(List.of(r));

        when(reservationRepo.findUserReservations(eq(1L), eq(Reservation.Status.active), anyString(), any(Pageable.class)))
                .thenReturn(page);

        Map<String, Object> result = service.getUserReservations(1L, "Book", null, 0, 5);
        assertTrue(result.containsKey("content"));
    }
}
