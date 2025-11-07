package com.example.library.service;

import com.example.library.model.Book;
import com.example.library.model.Review;
import com.example.library.model.ReviewDTO;
import com.example.library.model.User;
import com.example.library.repository.BookRepository;
import com.example.library.repository.ReviewRepository;
import com.example.library.repository.UserRepository;
import com.example.library.service.impl.ReviewServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.*;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ReviewServiceImpl}.
 * Covers creation, moderation, deletion, listing, and edge cases.
 */
class ReviewServiceTests {

    private ReviewRepository reviewRepo;
    private BookRepository bookRepo;
    private UserRepository userRepo;
    private JdbcTemplate jdbcTemplate;
    private ReviewServiceImpl service;

    private Book book;
    private User user;

    @BeforeEach
    void setUp() {
        reviewRepo = mock(ReviewRepository.class);
        bookRepo = mock(BookRepository.class);
        userRepo = mock(UserRepository.class);
        jdbcTemplate = mock(JdbcTemplate.class);
        service = new ReviewServiceImpl(reviewRepo, bookRepo, userRepo, jdbcTemplate);

        book = new Book();
        book.setBookId(10L);

        user = new User();
        user.setUserId(1L);
        user.setUsername("Tom");
        user.setActivityScore(0);
    }

    // ---------- listReviews ----------
    @Test
    void testListReviewsAll() {
        Review r = new Review();
        when(reviewRepo.findByBook_BookIdOrderByCreatedAtDesc(10L))
                .thenReturn(List.of(r));

        List<Review> result = service.listReviews(10L, null);
        assertEquals(1, result.size());
    }

    @Test
    void testListReviewsWithStatus() {
        Review r = new Review();
        when(reviewRepo.findByBook_BookIdAndStatusOrderByCreatedAtDesc(10L, Review.Status.approved))
                .thenReturn(List.of(r));

        List<Review> result = service.listReviews(10L, "approved");
        assertEquals(1, result.size());
    }

    // ---------- createReview ----------
    @Test
    void testCreateReviewSuccess() {
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(userRepo.findByEmail("tom@example.com")).thenReturn(Optional.of(user));
        when(reviewRepo.save(any(Review.class))).thenAnswer(inv -> inv.getArgument(0));

        Review result = service.createReview(10L, "tom@example.com", "Nice Book", null);

        assertEquals("Nice Book", result.getContent());
        assertEquals(Review.Status.pending, result.getStatus());
        verify(reviewRepo).save(any(Review.class));
    }

    @Test
    void testCreateReviewBlankContentThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createReview(10L, "tom@example.com", "   ", null));
    }

    @Test
    void testCreateReviewBookNotFound() {
        when(bookRepo.findById(10L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.createReview(10L, "tom@example.com", "content", null));
    }

    @Test
    void testCreateReviewUserNotFound() {
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(userRepo.findByEmail("tom@example.com")).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.createReview(10L, "tom@example.com", "content", null));
    }

    @Test
    void testCreateReviewParentNotFound() {
        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(userRepo.findByEmail("tom@example.com")).thenReturn(Optional.of(user));
        when(reviewRepo.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service.createReview(10L, "tom@example.com", "content", 99L));
    }

    @Test
    void testCreateReviewParentDifferentBook() {
        Book other = new Book();
        other.setBookId(99L);

        Review parent = new Review();
        parent.setBook(other);

        when(bookRepo.findById(10L)).thenReturn(Optional.of(book));
        when(userRepo.findByEmail("tom@example.com")).thenReturn(Optional.of(user));
        when(reviewRepo.findById(5L)).thenReturn(Optional.of(parent));

        assertThrows(IllegalArgumentException.class,
                () -> service.createReview(10L, "tom@example.com", "Good", 5L));
    }

    // ---------- moderate ----------
    @Test
    void testModerateApproveIncreasesScore() {
        Review r = new Review();
        r.setReviewId(1L);
        r.setStatus(Review.Status.pending);
        r.setUser(user);

        when(reviewRepo.findById(1L)).thenReturn(Optional.of(r));
        when(reviewRepo.save(r)).thenReturn(r);

        Review result = service.moderate(1L, "approved");

        assertEquals(Review.Status.approved, result.getStatus());
        assertEquals(10, user.getActivityScore());
        verify(userRepo).save(user);
    }

    @Test
    void testModerateRejectNoScoreChange() {
        Review r = new Review();
        r.setReviewId(2L);
        r.setStatus(Review.Status.pending);
        r.setUser(user);

        when(reviewRepo.findById(2L)).thenReturn(Optional.of(r));
        when(reviewRepo.save(r)).thenReturn(r);

        Review result = service.moderate(2L, "rejected");

        assertEquals(Review.Status.rejected, result.getStatus());
        assertEquals(0, user.getActivityScore()); // -10 but user.addActivityScore may handle minimum zero
    }

    @Test
    void testModerateSameStatusNoChange() {
        Review r = new Review();
        r.setReviewId(3L);
        r.setStatus(Review.Status.approved);
        when(reviewRepo.findById(3L)).thenReturn(Optional.of(r));

        Review result = service.moderate(3L, "approved");
        assertEquals(Review.Status.approved, result.getStatus());
        verify(reviewRepo, never()).save(r);
    }

    @Test
    void testModerateSetPendingThrows() {
        Review r = new Review();
        r.setReviewId(4L);
        r.setStatus(Review.Status.pending);
        when(reviewRepo.findById(4L)).thenReturn(Optional.of(r));

        assertThrows(IllegalArgumentException.class, () -> service.moderate(4L, "pending"));
    }

    @Test
    void testModerateReviewNotFound() {
        when(reviewRepo.findById(9L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.moderate(9L, "approved"));
    }

    // ---------- adminDelete ----------
    @Test
    void testAdminDeleteSuccess() {
        when(reviewRepo.existsById(1L)).thenReturn(true);
        doNothing().when(reviewRepo).clearParentForChildren(1L);
        doNothing().when(reviewRepo).deleteById(1L);

        service.adminDelete(1L);

        verify(reviewRepo).clearParentForChildren(1L);
        verify(reviewRepo).deleteById(1L);
    }

    @Test
    void testAdminDeleteReviewNotFound() {
        when(reviewRepo.existsById(1L)).thenReturn(false);
        assertThrows(IllegalArgumentException.class, () -> service.adminDelete(1L));
    }

    // ---------- deleteReview (JDBC) ----------
    @Test
    void testDeleteParentReview() {
        when(jdbcTemplate.update(anyString(), anyLong())).thenReturn(1);

        Map<String, Object> result = service.deleteReview(5L, null);

        assertEquals("parent", result.get("type"));
        assertTrue(result.get("message").toString().contains("parent review"));
        verify(jdbcTemplate, times(2)).update(anyString(), eq(5L));
    }

    @Test
    void testDeleteChildReview() {
        when(jdbcTemplate.update(anyString(), anyLong())).thenReturn(1);

        Map<String, Object> result = service.deleteReview(7L, 100L);

        assertEquals("child", result.get("type"));
        assertTrue(result.get("message").toString().contains("child review"));
        verify(jdbcTemplate, times(1)).update(anyString(), eq(7L));
    }

    // ---------- findReviews ----------
    @Test
    void testFindReviewsWithStatus() {
        Page<ReviewDTO> page = new PageImpl<>(List.of(mock(ReviewDTO.class)));
        when(reviewRepo.findAllReviews(eq("Tom"), eq(Review.Status.approved), any(Pageable.class)))
                .thenReturn(page);

        Page<ReviewDTO> result = service.findReviews(0, 10, "Tom", "approved");
        assertEquals(1, result.getTotalElements());
    }

    @Test
    void testFindReviewsInvalidStatusDefaultsToNull() {
        Page<ReviewDTO> page = new PageImpl<>(List.of());
        when(reviewRepo.findAllReviews(eq("Tom"), isNull(), any(Pageable.class))).thenReturn(page);

        Page<ReviewDTO> result = service.findReviews(0, 10, "Tom", "invalid");
        assertEquals(0, result.getTotalElements());
    }
}
