package com.example.library.controller;

import com.example.library.model.Review;
import com.example.library.model.ReviewDTO;
import com.example.library.model.User;
import com.example.library.repository.UserRepository;
import com.example.library.service.RatingService;
import com.example.library.service.ReviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class ReviewController {

    private final ReviewService reviewService;
    private final RatingService ratingService; // combine rating write here
    private final UserRepository userRepository; // resolve userId from email

    public ReviewController(ReviewService reviewService,
                            RatingService ratingService,
                            UserRepository userRepository) {
        this.reviewService = reviewService;
        this.ratingService = ratingService;
        this.userRepository = userRepository;
    }

    // Request body for the combined endpoint (rating and/or review)
    public static class BookFeedbackRequest {
        @DecimalMin("0")
        @DecimalMax("5.0")
        public BigDecimal rating;
        @Size(min = 1, max = 2000)
        public String reviewText;
        public Long parentReviewId;
    }

    // Inline response type so Swagger can show a clear schema
    public static class BookFeedbackResponse {
        public Long bookId;
        public Long userId;
        public String username;
        public RatingPayload rating; // present if a rating was saved
        public ReviewPayload review; // present if a review was saved
    }
    public static class RatingPayload {
        public Long userId;
        public String username;
        public BigDecimal score;
        public Double average;
        public Long count;
    }
    public static class ReviewPayload {
        public Long reviewId;
        public Long userId;
        public String username;
        public String content;
        public String status;
    }

    /**
     * 1) View comments (By default, only approved comments are returned)
     *    GET /api/books/{bookId}/reviews?approvedOnly=true|false
     *    Now each item includes: bookId, userId, username, content, status, createdAt, parentReviewId
     *    and the reviewer's rating for this book (if any) as "rating".
     */
    @GetMapping("/books/{bookId}/reviews")
    public List<Map<String, Object>> listReviews(@PathVariable Long bookId,
                                                 @RequestParam(defaultValue = "true") boolean approvedOnly) {
        List<Review> list = reviewService.listReviews(bookId, approvedOnly ? "approved" : null);
        return list.stream()
                .map(r -> toMap(r, bookId))
                .toList();
    }

    /**
     * 2) Combined write: create/update rating and/or create a review atomically.
     *    POST /api/books/{bookId}/reviews
     *    At least one of rating or reviewText must be provided.
     */
    @PostMapping("/books/{bookId}/reviews")
    @Transactional
    public BookFeedbackResponse submitFeedback(@PathVariable Long bookId,
                                               @Valid @RequestBody BookFeedbackRequest req,
                                               java.security.Principal principal) {
        String email = principal.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + email));
        Long userId = user.getUserId();
        String username = user.getUsername();

        // Validation: must provide at least one field
        if (req.rating == null && (req.reviewText == null || req.reviewText.isBlank())) {
            throw new IllegalArgumentException("At least one of rating or reviewText must be provided");
        }

        if (req.parentReviewId != null && req.rating != null) {
            throw new IllegalArgumentException("Replies cannot contain rating");
        }

        // Write a comment first (either a top-level comment or a reply)
        Review savedReview = null;
        if (req.reviewText != null && !req.reviewText.isBlank()) {
            savedReview = reviewService.createReview(bookId, email, req.reviewText, req.parentReviewId);
        }

        // Only when the "Top-level Comment + Rating submitted this Time" is it necessary to upsert the rating and bind it to this review
        var savedRating = (req.parentReviewId == null && req.rating != null && savedReview != null)
                ? ratingService.createMyRatingForReview(bookId, userId, savedReview.getReviewId(), req.rating)
                : null;


        // Build typed response (clear for Swagger)
        BookFeedbackResponse resp = new BookFeedbackResponse();
        resp.bookId = bookId;
        resp.userId = userId;
        resp.username = username;

        if (savedRating != null) {
            RatingPayload rp = new RatingPayload();
            rp.userId = userId;
            rp.username = username;
            rp.score = savedRating.getScore();
            rp.average = ratingService.getAverageForBook(bookId);
            rp.count = ratingService.getCountForBook(bookId);
            resp.rating = rp;
        }
        if (savedReview != null) {
            ReviewPayload vp = new ReviewPayload();
            vp.reviewId = savedReview.getReviewId();
            vp.userId = userId;
            vp.username = username;
            vp.content = savedReview.getContent();
            vp.status = savedReview.getStatus().name().toLowerCase();
            resp.review = vp;
        }
        return resp;
    }

    /**
     * 3) Administrator reviews comments
     *    PUT /api/reviews/{reviewId}/moderation?status=approved|rejected
     */
    @PutMapping("/reviews/{reviewId}/moderation")
    public Map<String, Object> moderate(@PathVariable Long reviewId,
                                        @RequestParam String status,
                                        @RequestParam Long userId) {
        Review saved = reviewService.moderate(reviewId, status);

        Optional<User> optUser = userRepository.findById(userId);
        if (optUser.isPresent()) {
            User user = optUser.get();
            if ("approved".equalsIgnoreCase(status)) {
                user.addActivityScore(10);
            } else if ("rejected".equalsIgnoreCase(status)) {
                user.addActivityScore(-10);
            }
            userRepository.save(user);
        } else {
            throw new IllegalArgumentException("User not found: " + userId);
        }

        Long bookId = (saved.getBook() != null ? saved.getBook().getBookId() : null);
        return toMap(saved, bookId);
    }


    /**
     * 4) LIBRARIAN: Delete a review (and detach its replies)
     *    DELETE /api/admin/reviews/{reviewId}
     *    Returns 204 No Content on success
     */
    @DeleteMapping("/admin/reviews/{reviewId}")
    @PreAuthorize("hasRole('LIBRARIAN')")
    public ResponseEntity<Void> delete(@PathVariable Long reviewId) {
        reviewService.adminDelete(reviewId);
        return ResponseEntity.noContent().build();
    }

    // Helper: map Review entity; include bookId, userId, username, content, createdAt, status, parentReviewId
    // and attach this user's rating for the same book (if present) as "rating".
    private Map<String, Object> toMap(Review r, Long bookId) {
        Map<String, Object> m = new LinkedHashMap<>();
        Long uid = (r.getUser() != null ? r.getUser().getUserId() : null);
        String uname = (r.getUser() != null ? r.getUser().getUsername() : null);

        m.put("bookId", bookId);
        m.put("reviewId", r.getReviewId());
        m.put("userId", uid);
        m.put("username", uname);
        m.put("content", r.getContent());
        m.put("createdAt", r.getCreatedAt());
        m.put("status", r.getStatus());
        m.put("parentReviewId", r.getParentReview() != null ? r.getParentReview().getReviewId() : null);

        if (uid != null && bookId != null) {
            ratingService.getLatestRatingOnBook(bookId, uid)
                    .ifPresent(rt -> m.put("rating", rt.getScore()));
        }
        return m;
    }

    @GetMapping("/reviews/getAllReviews")
    public Page<ReviewDTO> getReviews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String status) {
        return reviewService.findReviews(page, size, username, status);
    }

    @DeleteMapping("/deleteReviews/{reviewId}")
    public ResponseEntity<Map<String, Object>> deleteReview(
            @PathVariable Long reviewId,
            @RequestParam(required = false) Long parentId) {
        Map<String, Object> result = reviewService.deleteReview(reviewId, parentId);
        return ResponseEntity.ok(result);
    }

}