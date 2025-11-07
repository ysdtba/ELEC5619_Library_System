package com.example.library.controller;

import com.example.library.model.Review;
import com.example.library.model.ReviewDTO;
import com.example.library.model.User;
import com.example.library.repository.UserRepository;
import com.example.library.service.RatingService;
import com.example.library.service.ReviewService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ReviewController}.
 * Covers listReviews, submitFeedback, moderation, and delete endpoints.
 */
class ReviewControllerTests {

    private ReviewService reviewService;
    private RatingService ratingService;
    private UserRepository userRepository;
    private ReviewController controller;

    private Principal principal;
    private User mockUser;

    @BeforeEach
    void setUp() {
        reviewService = mock(ReviewService.class);
        ratingService = mock(RatingService.class);
        userRepository = mock(UserRepository.class);
        controller = new ReviewController(reviewService, ratingService, userRepository);

        principal = mock(Principal.class);
        when(principal.getName()).thenReturn("test@example.com");

        mockUser = new User();
        mockUser.setUserId(100L);
        mockUser.setEmail("test@example.com");
        mockUser.setUsername("TestUser");
        mockUser.setActivityScore(0);

        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(mockUser));
    }

    // ---------- 1) listReviews ----------
    @Test
    void testListReviews() {
        Review r = new Review();
        r.setReviewId(1L);
        r.setContent("Great book!");
        r.setCreatedAt(LocalDateTime.now());
        r.setStatus(Review.Status.approved);
        r.setUser(mockUser);

        when(reviewService.listReviews(10L, "approved")).thenReturn(List.of(r));
        when(ratingService.getLatestRatingOnBook(10L, 100L)).thenReturn(Optional.empty());

        List<Map<String, Object>> list = controller.listReviews(10L, true);
        assertEquals(1, list.size());
        assertEquals("Great book!", list.get(0).get("content"));
        verify(reviewService).listReviews(10L, "approved");
    }

    // ---------- 2) submitFeedback ----------
    @Test
    void testSubmitFeedbackWithReviewAndRating() {
        ReviewController.BookFeedbackRequest req = new ReviewController.BookFeedbackRequest();
        req.rating = BigDecimal.valueOf(4.5);
        req.reviewText = "Amazing!";
        req.parentReviewId = null;

        Review savedReview = new Review();
        savedReview.setReviewId(200L);
        savedReview.setContent("Amazing!");
        savedReview.setStatus(Review.Status.approved);

        when(reviewService.createReview(1L, "test@example.com", "Amazing!", null))
                .thenReturn(savedReview);

        var ratingEntity = new com.example.library.model.Rating();
        ratingEntity.setScore(BigDecimal.valueOf(4.5));
        when(ratingService.createMyRatingForReview(1L, 100L, 200L, BigDecimal.valueOf(4.5)))
                .thenReturn(ratingEntity);
        when(ratingService.getAverageForBook(1L)).thenReturn(4.0);
        when(ratingService.getCountForBook(1L)).thenReturn(5L);

        ReviewController.BookFeedbackResponse resp = controller.submitFeedback(1L, req, principal);

        assertNotNull(resp.review);
        assertNotNull(resp.rating);
        assertEquals("Amazing!", resp.review.content);
        assertEquals(BigDecimal.valueOf(4.5), resp.rating.score);
        verify(reviewService).createReview(1L, "test@example.com", "Amazing!", null);
    }

    @Test
    void testSubmitFeedbackValidationFails() {
        ReviewController.BookFeedbackRequest req = new ReviewController.BookFeedbackRequest();
        req.rating = null;
        req.reviewText = null;

        assertThrows(IllegalArgumentException.class,
                () -> controller.submitFeedback(1L, req, principal));
    }

    @Test
    void testSubmitFeedbackRepliesCannotContainRating() {
        ReviewController.BookFeedbackRequest req = new ReviewController.BookFeedbackRequest();
        req.rating = BigDecimal.ONE;
        req.reviewText = "Reply";
        req.parentReviewId = 123L;

        assertThrows(IllegalArgumentException.class,
                () -> controller.submitFeedback(1L, req, principal));
    }

    // ---------- 3) moderate ----------
    @Test
    void testModerateReviewApprovedUpdatesUserScore() {
        Review r = new Review();
        r.setReviewId(300L);
        r.setContent("Needs moderation");
        r.setCreatedAt(LocalDateTime.now());
        r.setStatus(Review.Status.approved);
        r.setUser(mockUser);

        when(reviewService.moderate(300L, "approved")).thenReturn(r);
        when(userRepository.findById(100L)).thenReturn(Optional.of(mockUser));

        Map<String, Object> result = controller.moderate(300L, "approved", 100L);

        assertEquals(300L, result.get("reviewId"));
        assertEquals("Needs moderation", result.get("content"));
        verify(userRepository).save(mockUser);
        assertTrue(mockUser.getActivityScore() >= 10);
    }

    @Test
    void testModerateReviewRejectedDecreasesScore() {
        Review r = new Review();
        r.setReviewId(301L);
        r.setContent("Spam review");
        r.setCreatedAt(LocalDateTime.now());
        r.setStatus(Review.Status.rejected);
        r.setUser(mockUser);

        when(reviewService.moderate(301L, "rejected")).thenReturn(r);
        when(userRepository.findById(100L)).thenReturn(Optional.of(mockUser));

        Map<String, Object> result = controller.moderate(301L, "rejected", 100L);

        assertEquals(301L, result.get("reviewId"));
        assertEquals("Spam review", result.get("content"));
        verify(userRepository).save(mockUser);
        assertTrue(mockUser.getActivityScore() > -10);
    }

    @Test
    void testModerateUserNotFoundThrows() {
        Review r = new Review();
        r.setReviewId(999L);
        when(reviewService.moderate(999L, "approved")).thenReturn(r);
        when(userRepository.findById(500L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> controller.moderate(999L, "approved", 500L));
    }

    // ---------- 4) delete (admin) ----------
    @Test
    void testDeleteReview() {
        doNothing().when(reviewService).adminDelete(400L);

        var resp = controller.delete(400L);

        assertEquals(204, resp.getStatusCodeValue());
        verify(reviewService).adminDelete(400L);
    }

    // ---------- 5) getAllReviews ----------
    @Test
    void testGetAllReviews() {
        ReviewDTO dto = new ReviewDTO();
        dto.setReviewId(1L);
        dto.setContent("Nice book");

        Page<ReviewDTO> page = new PageImpl<>(List.of(dto));
        when(reviewService.findReviews(0, 10, "Tom", "approved")).thenReturn(page);

        Page<ReviewDTO> result = controller.getReviews(0, 10, "Tom", "approved");

        assertEquals(1, result.getTotalElements());
        assertEquals("Nice book", result.getContent().get(0).getContent());
        verify(reviewService).findReviews(0, 10, "Tom", "approved");
    }

    // ---------- 6) deleteReviews ----------
    @Test
    void testDeleteReviews() {
        Map<String, Object> mockResult = Map.of(
                "type", "parent",
                "message", "Deleted parent review"
        );
        when(reviewService.deleteReview(123L, null)).thenReturn(mockResult);

        ResponseEntity<Map<String, Object>> response = controller.deleteReview(123L, null);

        assertEquals(200, response.getStatusCodeValue());
        assertEquals("Deleted parent review", response.getBody().get("message"));
        verify(reviewService).deleteReview(123L, null);
    }
}
