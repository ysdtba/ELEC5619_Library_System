package com.example.library.controller;

import com.example.library.model.Book;
import com.example.library.model.User;
import com.example.library.model.WaitingList;
import com.example.library.repository.BookRepository;
import com.example.library.repository.WaitingListRepository;
import com.example.library.service.BorrowService;
import com.example.library.service.UserService;
import com.example.library.service.WaitingListService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link WaitingListController}.
 * Covers user cancel, librarian approval, queries, and waitinglist group endpoints.
 */
class WaitingListControllerTests {

    private BorrowService borrowService;
    private UserService userService;
    private WaitingListRepository waitingRepo;
    private BookRepository bookRepo;
    private WaitingListService waitingListService;

    private WaitingListController controller;
    private Principal principal;
    private User user;
    private User librarian;

    @BeforeEach
    void setUp() {
        borrowService = mock(BorrowService.class);
        userService = mock(UserService.class);
        waitingRepo = mock(WaitingListRepository.class);
        bookRepo = mock(BookRepository.class);
        waitingListService = mock(WaitingListService.class);

        controller = new WaitingListController(
                borrowService, userService, waitingRepo, bookRepo, waitingListService);

        principal = mock(Principal.class);
        when(principal.getName()).thenReturn("user@example.com");

        user = new User();
        user.setUserId(1L);
        user.setUsername("NormalUser");
        user.setEmail("user@example.com");
        user.setActivityScore(50);
        user.setRole(User.Role.Reader);

        librarian = new User();
        librarian.setUserId(2L);
        librarian.setUsername("Librarian");
        librarian.setEmail("lib@example.com");
        librarian.setRole(User.Role.Librarian);
    }

    // ---------- 1) cancelMyReservation ----------
    @Test
    void testCancelMyReservation_Success() {
        when(userService.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        ResponseEntity<?> resp = controller.cancelMyReservation(10L, principal);

        assertEquals(200, resp.getStatusCodeValue());
        Map<?, ?> body = (Map<?, ?>) resp.getBody();
        assertEquals("Reservation canceled successfully.", body.get("message"));
        assertEquals(1L, body.get("userId"));
        verify(borrowService).cancelReservation(10L, 1L);
    }

    @Test
    void testCancelMyReservation_Unauthorized() {
        ResponseEntity<?> resp = controller.cancelMyReservation(10L, null);
        assertEquals(401, resp.getStatusCodeValue());
        assertEquals("Unauthorized", resp.getBody());
    }

    @Test
    void testCancelMyReservation_UserNotFound() {
        when(userService.findByEmail("user@example.com")).thenReturn(Optional.empty());

        ResponseEntity<?> resp = controller.cancelMyReservation(10L, principal);
        assertEquals(404, resp.getStatusCodeValue());
        assertEquals("User not found", resp.getBody());
    }

    // ---------- 2) approveOrReject ----------
    @Test
    void testApproveOrReject_Success() {
        when(userService.findByEmail("lib@example.com")).thenReturn(Optional.of(librarian));
        when(principal.getName()).thenReturn("lib@example.com");

        Book book = new Book();
        book.setBookId(10L);
        book.setTitle("BookTitle");

        WaitingList wl = new WaitingList();
        wl.setWaitingId(100L);
        wl.setBook(book);
        wl.setUser(user);
        wl.setStatus(WaitingList.Status.notified);

        when(borrowService.approveReservation(100L, true)).thenReturn(wl);

        ResponseEntity<?> resp = controller.approveOrReject(100L, true, principal);

        assertEquals(200, resp.getStatusCodeValue());
        Map<?, ?> body = (Map<?, ?>) resp.getBody();
        assertEquals("Reservation approved", body.get("message"));
        assertEquals(100L, body.get("waitingId"));
        assertEquals("BookTitle", ((Map<?, ?>) body.get("book")).get("title"));
    }

    @Test
    void testApproveOrReject_Forbidden() {
        when(userService.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        ResponseEntity<?> resp = controller.approveOrReject(1L, true, principal);
        assertEquals(403, resp.getStatusCodeValue());
        assertEquals("Forbidden", resp.getBody());
    }

    // ---------- 3) getMyWaitingList ----------
    @Test
    void testGetMyWaitingList_Success() {
        when(userService.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        WaitingList w1 = new WaitingList();
        w1.setWaitingId(1L);

        when(waitingRepo.findByUserWithBookAndUserOrderByJoinedAtDesc(user))
                .thenReturn(List.of(w1));

        ResponseEntity<?> resp = controller.getMyWaitingList(principal);

        assertEquals(200, resp.getStatusCodeValue());
        Map<?, ?> body = (Map<?, ?>) resp.getBody();
        assertEquals(1L, body.get("userId"));
        assertEquals(1, body.get("count"));
        assertTrue(((List<?>) body.get("records")).size() > 0);
    }

    // ---------- 4) listWaitingQueue ----------
    @Test
    void testListWaitingQueue_AllBooks() {
        when(userService.findByEmail("lib@example.com")).thenReturn(Optional.of(librarian));
        when(principal.getName()).thenReturn("lib@example.com");

        WaitingList w1 = new WaitingList();
        w1.setWaitingId(10L);

        when(waitingRepo.findByStatusWithBookAndUserOrderByJoinedAtAsc(WaitingList.Status.waiting))
                .thenReturn(List.of(w1));

        ResponseEntity<?> resp = controller.listWaitingQueue(null, principal);
        assertEquals(200, resp.getStatusCodeValue());
        Map<?, ?> body = (Map<?, ?>) resp.getBody();
        assertEquals(1, body.get("total"));
    }

    @Test
    void testListWaitingQueue_SpecificBook() {
        when(userService.findByEmail("lib@example.com")).thenReturn(Optional.of(librarian));
        when(principal.getName()).thenReturn("lib@example.com");

        Book book = new Book();
        book.setBookId(20L);
        book.setTitle("SomeBook");

        when(bookRepo.findById(20L)).thenReturn(Optional.of(book));
        when(waitingRepo.findByBookIdAndStatusWithBookAndUserOrderByJoinedAtAsc(
                20L, WaitingList.Status.waiting)).thenReturn(List.of());

        ResponseEntity<?> resp = controller.listWaitingQueue(20L, principal);
        assertEquals(200, resp.getStatusCodeValue());
        Map<?, ?> body = (Map<?, ?>) resp.getBody();
        assertEquals("SomeBook", body.get("title"));
        assertEquals(0, body.get("queueSize"));
    }

    // ---------- 5) create ----------
    @Test
    void testCreateWaitingList_Success() {
        when(userService.findByEmail("user@example.com")).thenReturn(Optional.of(user));

        WaitingList wl = new WaitingList();
        wl.setWaitingId(300L);

        when(waitingListService.createWaiting(10L, 1L)).thenReturn(wl);

        ResponseEntity<?> resp = controller.create(10L, principal);
        assertEquals(200, resp.getStatusCodeValue());
        Map<?, ?> body = (Map<?, ?>) resp.getBody();
        assertEquals("Added to waiting list successfully", body.get("message"));
        assertEquals(300L, body.get("waitingId"));
    }

    // ---------- 6) waitinglist/grouped ----------
    @Test
    void testGetWaitingListGrouped() {
        Map<String, Object> mockGrouped = Map.of(
                "totalBooks", 5,
                "waitingCounts", List.of(Map.of("book", "BookA", "count", 2))
        );

        when(waitingListService.getGroupedWaitlist()).thenReturn(mockGrouped);

        Map<String, Object> result = controller.getWaitingListGrouped();

        assertEquals(5, result.get("totalBooks"));
        verify(waitingListService).getGroupedWaitlist();
    }

    // ---------- 7) getUserWaitingList ----------
    @Test
    void testGetUserRanks() {
        List<Map<String, Object>> mockList = List.of(
                Map.of("bookTitle", "BookA", "rank", 1)
        );

        when(waitingListService.getUserRanks(1L)).thenReturn(mockList);

        ResponseEntity<List<Map<String, Object>>> resp = controller.getUserRanks(1L);

        assertEquals(200, resp.getStatusCodeValue());
        assertEquals(1, resp.getBody().size());
        assertEquals("BookA", resp.getBody().get(0).get("bookTitle"));
        verify(waitingListService).getUserRanks(1L);
    }
}
