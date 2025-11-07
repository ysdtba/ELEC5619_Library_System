package com.example.library.controller;

import com.example.library.model.Book;
import com.example.library.model.Review;
import com.example.library.model.BorrowRecord;
import com.example.library.service.BookService;
import com.example.library.service.ReviewService;
import com.example.library.service.BorrowService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/books")
public class BookController {

    private final BookService svc;
    private final ReviewService reviewService;
    private final BorrowService borrowService;

    public BookController(BookService svc, ReviewService reviewService, BorrowService borrowService) {
        this.svc = svc;
        this.reviewService = reviewService;
        this.borrowService = borrowService;
    }

    /** 1) Search: bookname / author / ISBN */
    @GetMapping("/search")
    public Page<Book> search(@RequestParam(required = false) String keyword,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "10") int size) {
        return svc.search(keyword, page, size);
    }

    /** 2) Administrator add book */
    @PostMapping
    public Book create(@RequestBody Book book) {
        return svc.create(book);
    }

    /** 3) Administrator remove book */
    @DeleteMapping("/{bookId}")
    public void delete(@PathVariable Long bookId) {
        svc.delete(bookId);
    }

    /** 4) Query book details */
    @GetMapping("/{bookId}")
    public Map<String, Object> detail(@PathVariable Long bookId,
                                      @RequestParam(defaultValue = "true") boolean approvedOnly) {
        Book b = svc.getById(bookId);

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("bookId", b.getBookId());
        m.put("title", b.getTitle());
        m.put("author", b.getAuthor());
        m.put("isbn", b.getIsbn());
        m.put("copiesTotal", b.getCopiesTotal());
        m.put("copiesAvailable", b.getCopiesAvailable());
        m.put("publisher", b.getPublisher());
        m.put("description", b.getDescription());

        List<Review> list = reviewService.listReviews(bookId, approvedOnly ? "approved" : null);
        List<Map<String, Object>> reviews = list.stream().map(this::toReviewMap).toList();
        m.put("reviews", reviews);
        return m;
    }

    /** 5) Query Top Popular */
    @GetMapping("/popular")
    public List<Book> topPopular(@RequestParam(defaultValue = "4") int limit) {
        return svc.topPopular(limit);
    }

    /** 6) Query "New Added" */
    @GetMapping("/new")
    public List<Map<String, Object>> newAdded(@RequestParam(defaultValue = "4") int limit) {
        return svc.newAdded(limit).stream().map(b -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("bookId", b.getBookId());
            m.put("title", b.getTitle());
            m.put("author", b.getAuthor());
            return m;
        }).toList();
    }

    /** 7) Borrow a book */
    @PostMapping("/{bookId}/borrow")
    public Map<String, Object> borrow(@PathVariable Long bookId, @RequestParam Long userId) {
        BorrowRecord br = borrowService.borrow(bookId, userId);
        return toBorrowMap(br);
    }

    /** 8) Return a borrowed book by userId and bookId */
    @PostMapping("/{bookId}/return")
    public Map<String, Object> returnBook(@PathVariable Long bookId, @RequestParam Long userId) {
        BorrowRecord br = borrowService.returnBook(bookId, userId);
        return toBorrowMap(br);
    }

    /** 9) List borrow records (history) for a given user & book */
    @GetMapping("/{bookId}/borrows/table")
    public List<Map<String, Object>> borrowTable(
            @PathVariable("bookId") Long bookId,
            @RequestParam(name = "userId") Long userId,
            @RequestParam(name = "status", required = false) String status) {

        var rows = borrowService.listByUserAndBook(userId, bookId);

        if (status != null && !status.isBlank()) {
            var wanted = status.trim();
            rows = rows.stream()
                    .filter(br -> br.getStatus() != null && br.getStatus().name().equals(wanted))
                    .toList();
        }
        return rows.stream().map(this::toBorrowMap).toList();
    }

    /** Helper to shape the response (includes total/available copies and user points info) */
    private Map<String, Object> toBorrowMap(BorrowRecord br) {
        Map<String, Object> m = new LinkedHashMap<>();
        Book b = br.getBook();
        var user = br.getUser();

        m.put("bookId", b != null ? b.getBookId() : null);
        m.put("userId", user != null ? user.getUserId() : null);
        m.put("status", br.getStatus() != null ? br.getStatus().name().toLowerCase() : null);
        m.put("borrowDate", br.getBorrowDate());
        m.put("returnDate", br.getReturnDate());
        m.put("copiesTotal", b != null ? b.getCopiesTotal() : null);
        m.put("copiesAvailable", b != null ? b.getCopiesAvailable() : null);
        m.put("userActivityScore", user != null ? user.getActivityScore() : null);
        // NEW: expose when the user's points last changed
        m.put("userPointsUpdatedAt", user != null ? user.getPointsUpdatedAt() : null);

        return m;
    }

    /** Helper to map a Review to a response map */
    private Map<String, Object> toReviewMap(Review r) {
        Map<String, Object> rm = new LinkedHashMap<>();
        rm.put("reviewId", r.getReviewId());
        rm.put("userId", r.getUser() != null ? r.getUser().getUserId() : null);
        rm.put("content", r.getContent());
        rm.put("createdAt", r.getCreatedAt());
        rm.put("status", r.getStatus());
        rm.put("parentReviewId", r.getParentReview() != null ? r.getParentReview().getReviewId() : null);
        return rm;
    }

    @GetMapping("/allBooks")
    public Page<Book> getBooks(@RequestParam(defaultValue = "0") int page,
                               @RequestParam(defaultValue = "10") int size) {
        return svc.getBooks(page, size);
    }

    @GetMapping("/getBorrowRecordsById")
    public ResponseEntity<Map<String, Object>> getBorrowRecords(
            @RequestParam Long userId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Map<String, Object> result = borrowService.getBorrowRecords(userId, status, page, size);
        return ResponseEntity.ok(result);
    }
}
