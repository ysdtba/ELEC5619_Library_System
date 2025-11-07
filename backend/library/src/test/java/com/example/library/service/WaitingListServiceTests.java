package com.example.library.service;

import com.example.library.model.Book;
import com.example.library.model.Reservation;
import com.example.library.model.User;
import com.example.library.model.WaitingList;
import com.example.library.repository.BookRepository;
import com.example.library.repository.ReservationRepository;
import com.example.library.repository.UserRepository;
import com.example.library.repository.WaitingListRepository;
import com.example.library.service.impl.WaitingListServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WaitingListServiceTests {

    private WaitingListRepository waitingRepo;
    private BookRepository bookRepo;
    private UserRepository userRepo;
    private ReservationRepository reservationRepo;

    private WaitingListServiceImpl service;

    private Book book;
    private User user;

    @BeforeEach
    void setUp() {
        waitingRepo = mock(WaitingListRepository.class);
        bookRepo = mock(BookRepository.class);
        userRepo = mock(UserRepository.class);
        reservationRepo = mock(ReservationRepository.class);

        service = new WaitingListServiceImpl(waitingRepo, bookRepo, userRepo, reservationRepo);

        book = new Book();
        book.setBookId(10L);
        book.setTitle("Test Book");

        user = new User();
        user.setUserId(1L);
        user.setUsername("Tom");
    }

    // ---------- createWaiting ----------
    @Test
    void testCreateWaitingSuccess() {
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(userRepo.findById(1L)).thenReturn(Optional.of(user));
        when(waitingRepo.existsByBookAndUserAndStatus(book, user, WaitingList.Status.waiting))
                .thenReturn(false);

        WaitingList wl = WaitingList.builder().waitingId(100L).book(book).user(user).build();
        when(waitingRepo.save(any(WaitingList.class))).thenReturn(wl);
        when(reservationRepo.save(any(Reservation.class))).thenAnswer(inv -> inv.getArgument(0));

        WaitingList result = service.createWaiting(10L, 1L);

        assertEquals(100L, result.getWaitingId());
        verify(waitingRepo).save(any(WaitingList.class));
        verify(reservationRepo).save(any(Reservation.class));
    }

    @Test
    void testCreateWaitingBookNotFound() {
        when(bookRepo.findById(10L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.createWaiting(10L, 1L));
    }

    @Test
    void testCreateWaitingUserNotFound() {
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(userRepo.findById(1L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.createWaiting(10L, 1L));
    }

    @Test
    void testCreateWaitingAlreadyExists() {
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(userRepo.findById(1L)).thenReturn(Optional.of(user));
        when(waitingRepo.existsByBookAndUserAndStatus(book, user, WaitingList.Status.waiting))
                .thenReturn(true);

        assertThrows(ResponseStatusException.class, () -> service.createWaiting(10L, 1L));
    }

    // ---------- listMine ----------
    @Test
    void testListMineSuccess() {
        when(userRepo.findById(1L)).thenReturn(Optional.of(user));
        WaitingList wl = WaitingList.builder().waitingId(200L).user(user).book(book).build();
        when(waitingRepo.findByUserWithBookAndUserOrderByJoinedAtDesc(user)).thenReturn(List.of(wl));

        List<WaitingList> list = service.listMine(1L);
        assertEquals(1, list.size());
        assertEquals(200L, list.get(0).getWaitingId());
    }

    @Test
    void testListMineUserNotFound() {
        when(userRepo.findById(1L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.listMine(1L));
    }

    // ---------- listByBookWaiting ----------
    @Test
    void testListByBookWaitingSuccess() {
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        WaitingList wl = WaitingList.builder().waitingId(300L).book(book).user(user).build();
        when(waitingRepo.findByBookAndStatusOrderByJoinedAtAsc(book, WaitingList.Status.waiting))
                .thenReturn(List.of(wl));

        List<WaitingList> list = service.listByBookWaiting(10L);
        assertEquals(1, list.size());
        assertEquals(300L, list.get(0).getWaitingId());
    }

    @Test
    void testListByBookWaitingBookNotFound() {
        when(bookRepo.findById(10L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.listByBookWaiting(10L));
    }

    // ---------- listAllWaiting ----------
    @Test
    void testListAllWaiting() {
        WaitingList wl = WaitingList.builder().waitingId(400L).book(book).user(user).build();
        when(waitingRepo.findByStatusOrderByJoinedAtAsc(WaitingList.Status.waiting)).thenReturn(List.of(wl));

        List<WaitingList> list = service.listAllWaiting();
        assertEquals(1, list.size());
        assertEquals(400L, list.get(0).getWaitingId());
    }

    // ---------- getGroupedWaitlist ----------
    @Test
    void testGetGroupedWaitlist() {
        WaitingList wl1 = WaitingList.builder()
                .waitingId(1L)
                .book(book)
                .user(user)
                .status(WaitingList.Status.waiting)
                .joinedAt(LocalDateTime.now())
                .build();

        WaitingList wl2 = WaitingList.builder()
                .waitingId(2L)
                .book(book)
                .user(user)
                .status(WaitingList.Status.notified)
                .joinedAt(LocalDateTime.now())
                .build();

        when(waitingRepo.findAllOrderedWithBookAndUser(anyList()))
                .thenReturn(List.of(wl1, wl2));

        Map<String, Object> result = service.getGroupedWaitlist();

        assertEquals(1, result.get("totalBooks"));
        Map<Long, List<Map<String, Object>>> grouped = (Map<Long, List<Map<String, Object>>>) result.get("groupedWaitlist");
        assertTrue(grouped.containsKey(10L));
        assertEquals(2, grouped.get(10L).size());
        assertEquals("Test Book", grouped.get(10L).get(0).get("bookTitle"));
    }

    // ---------- getUserRanks ----------
    @Test
    void testGetUserRanks() {
        List<Map<String, Object>> dbRows = List.of(
                Map.of("userId", 1L, "bookId", 10L, "bookTitle", "BookA", "rankPosition", 1, "totalWaiters", 5, "joinedAt", LocalDateTime.now()),
                Map.of("userId", 2L, "bookId", 20L, "bookTitle", "BookB", "rankPosition", 2, "totalWaiters", 6, "joinedAt", LocalDateTime.now())
        );

        when(waitingRepo.findAllRanked()).thenReturn(dbRows);

        List<Map<String, Object>> result = service.getUserRanks(1L);

        assertEquals(1, result.size());
        Map<String, Object> row = result.get(0);
        assertEquals(10L, row.get("bookId"));
        assertEquals("BookA", row.get("bookTitle"));
        assertEquals(1, row.get("rankPosition"));
        verify(waitingRepo).findAllRanked();
    }
}
