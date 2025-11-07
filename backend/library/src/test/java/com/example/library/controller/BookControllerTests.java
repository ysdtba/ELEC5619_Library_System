package com.example.library.controller;

import com.example.library.model.Book;
import com.example.library.model.BorrowRecord;
import com.example.library.model.Review;
import com.example.library.model.User;
import com.example.library.service.BookService;
import com.example.library.service.BorrowService;
import com.example.library.service.ReviewService;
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
 * Unit tests for {@link BookController}.
 * Compatible with Spring Boot 3.5+ (no deprecated @MockBean used).
 */
class BookControllerTests {

    private BookService bookService;
    private ReviewService reviewService;
    private BorrowService borrowService;
    private BookController controller;

    @BeforeEach
    void setUp() {
        bookService = mock(BookService.class);
        reviewService = mock(ReviewService.class);
        borrowService = mock(BorrowService.class);
        controller = new BookController(bookService, reviewService, borrowService);
    }

    // ---------- 1) Search ----------
    @Test
    void testSearchBooks() {
        Book b = new Book();
        b.setBookId(1L);
        b.setTitle("Java");
        Page<Book> page = new PageImpl<>(List.of(b));

        when(bookService.search("Java", 0, 10)).thenReturn(page);

        Page<Book> result = controller.search("Java", 0, 10);
        assertEquals(1, result.getTotalElements());
        assertEquals("Java", result.getContent().get(0).getTitle());
    }

    // ---------- 2) Create ----------
    @Test
    void testCreateBook() {
        Book b = new Book();
        b.setBookId(2L);
        b.setTitle("Spring Boot");

        when(bookService.create(b)).thenReturn(b);

        Book created = controller.create(b);
        assertEquals("Spring Boot", created.getTitle());
    }

    // ---------- 3) Delete ----------
    @Test
    void testDeleteBook() {
        doNothing().when(bookService).delete(3L);
        controller.delete(3L);
        verify(bookService, times(1)).delete(3L);
    }

    // ---------- 4) Detail ----------
    @Test
    void testBookDetail() {
        Book b = new Book();
        b.setBookId(4L);
        b.setTitle("Effective Java");
        b.setAuthor("Joshua Bloch");
        b.setIsbn("123456");
        b.setPublisher("Addison-Wesley");
        b.setDescription("A must-read for Java developers.");

        Review r = new Review();
        r.setReviewId(10L);
        r.setContent("Great book!");
        r.setStatus(Review.Status.approved);
        r.setCreatedAt(LocalDateTime.now());

        when(bookService.getById(4L)).thenReturn(b);
        when(reviewService.listReviews(4L, "approved")).thenReturn(List.of(r));

        Map<String, Object> detail = controller.detail(4L, true);

        assertEquals("Effective Java", detail.get("title"));
        assertEquals("Joshua Bloch", detail.get("author"));
        assertTrue(((List<?>) detail.get("reviews")).size() > 0);
    }

    // ---------- 5) Top Popular ----------
    @Test
    void testTopPopular() {
        Book b = new Book();
        b.setBookId(5L);
        b.setTitle("Hot Book");

        when(bookService.topPopular(4)).thenReturn(List.of(b));

        List<Book> list = controller.topPopular(4);
        assertEquals(1, list.size());
        assertEquals("Hot Book", list.get(0).getTitle());
    }

    // ---------- 6) New Added ----------
    @Test
    void testNewAdded() {
        Book b = new Book();
        b.setBookId(6L);
        b.setTitle("New Book");
        b.setAuthor("Author A");

        when(bookService.newAdded(2)).thenReturn(List.of(b));

        List<Map<String, Object>> list = controller.newAdded(2);
        assertEquals(1, list.size());
        assertEquals("New Book", list.get(0).get("title"));
        assertEquals("Author A", list.get(0).get("author"));
    }

    // ---------- 7) Borrow ----------
    @Test
    void testBorrowBook() {
        Book b = new Book();
        b.setBookId(7L);
        b.setCopiesTotal(10);
        b.setCopiesAvailable(9);

        User u = new User();
        u.setUserId(100L);
        u.setActivityScore(50);

        BorrowRecord br = new BorrowRecord();
        br.setBook(b);
        br.setUser(u);
        br.setStatus(BorrowRecord.Status.borrowed);
        br.setBorrowDate(LocalDateTime.now());

        when(borrowService.borrow(7L, 100L)).thenReturn(br);

        Map<String, Object> map = controller.borrow(7L, 100L);
        assertEquals(7L, map.get("bookId"));
        assertEquals(100L, map.get("userId"));
        assertEquals("borrowed", map.get("status"));
    }

    // ---------- 8) Return ----------
    @Test
    void testReturnBook() {
        Book b = new Book();
        b.setBookId(8L);

        User u = new User();
        u.setUserId(200L);

        BorrowRecord br = new BorrowRecord();
        br.setBook(b);
        br.setUser(u);
        br.setStatus(BorrowRecord.Status.returned);
        br.setReturnDate(LocalDateTime.now());

        when(borrowService.returnBook(8L, 200L)).thenReturn(br);

        Map<String, Object> map = controller.returnBook(8L, 200L);
        assertEquals(8L, map.get("bookId"));
        assertEquals("returned", map.get("status"));
    }

    // ---------- 9) Borrow Table ----------
    @Test
    void testBorrowTableWithFilter() {
        Book b = new Book();
        b.setBookId(9L);
        User u = new User();
        u.setUserId(300L);

        BorrowRecord br1 = new BorrowRecord();
        br1.setBook(b);
        br1.setUser(u);
        br1.setStatus(BorrowRecord.Status.borrowed);

        BorrowRecord br2 = new BorrowRecord();
        br2.setBook(b);
        br2.setUser(u);
        br2.setStatus(BorrowRecord.Status.returned);

        when(borrowService.listByUserAndBook(300L, 9L)).thenReturn(List.of(br1, br2));

        List<Map<String, Object>> rows = controller.borrowTable(9L, 300L, "borrowed");

        assertEquals(1, rows.size());
        assertEquals("borrowed", rows.get(0).get("status"));
    }

    // ---------- 10) All Books (new API) ----------
    @Test
    void testGetAllBooks() {
        Book b = new Book();
        b.setBookId(10L);
        b.setTitle("Complete Reference");
        Page<Book> page = new PageImpl<>(List.of(b));

        when(bookService.getBooks(0, 10)).thenReturn(page);

        Page<Book> result = controller.getBooks(0, 10);
        assertEquals(1, result.getTotalElements());
        assertEquals("Complete Reference", result.getContent().get(0).getTitle());
    }

    // ---------- 11) getBorrowRecordsById (new API) ----------
    @Test
    void testGetBorrowRecordsById() {
        Map<String, Object> mockResult = Map.of(
                "total", 2,
                "records", List.of(Map.of("bookId", 11L))
        );

        when(borrowService.getBorrowRecords(400L, "borrowed", 0, 10)).thenReturn(mockResult);

        ResponseEntity<Map<String, Object>> response =
                controller.getBorrowRecords(400L, "borrowed", 0, 10);

        assertEquals(200, response.getStatusCodeValue());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().get("total"));
    }
}
