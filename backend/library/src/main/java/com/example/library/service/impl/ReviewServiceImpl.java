package com.example.library.service.impl;

import com.example.library.model.Book;
import com.example.library.model.Review;
import com.example.library.model.Review.Status;
import com.example.library.model.ReviewDTO;
import com.example.library.model.User;
import com.example.library.repository.BookRepository;
import com.example.library.repository.ReviewRepository;
import com.example.library.repository.UserRepository;
import com.example.library.service.ReviewService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ReviewServiceImpl implements ReviewService {

    private final ReviewRepository reviewRepo;
    private final BookRepository bookRepo;
    private final UserRepository userRepo;
    private final JdbcTemplate jdbcTemplate;

    public ReviewServiceImpl(ReviewRepository reviewRepo,
                             BookRepository bookRepo,
                             UserRepository userRepo,
                             JdbcTemplate jdbcTemplate) {
        this.reviewRepo = reviewRepo;
        this.bookRepo = bookRepo;
        this.userRepo = userRepo;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Review> listReviews(Long bookId, String statusOrNull) {
        if (statusOrNull == null || statusOrNull.isBlank()) {
            return reviewRepo.findByBook_BookIdOrderByCreatedAtDesc(bookId);
        }
        Review.Status s = Review.Status.valueOf(statusOrNull.toLowerCase(Locale.ROOT));
        return reviewRepo.findByBook_BookIdAndStatusOrderByCreatedAtDesc(bookId, s);
    }

    @Override
    @Transactional
    public Review createReview(Long bookId, String email, String content, Long parentReviewId) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("content must not be blank");
        }

        Book book = bookRepo.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("book not found: " + bookId));

        // resolve user by email
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("user not found: " + email));

        Review parent = null;
        if (parentReviewId != null) {
            parent = reviewRepo.findById(parentReviewId)
                    .orElseThrow(() -> new IllegalArgumentException("parent review not found: " + parentReviewId));
            if (!parent.getBook().getBookId().equals(bookId)) {
                throw new IllegalArgumentException("parent review not in the same book");
            }
        }

        // 1) build and save the review first
        Review r = new Review();
        r.setBook(book);
        r.setUser(user);
        r.setContent(content.trim());
        r.setStatus(Status.pending);
        r.setParentReview(parent);

        return reviewRepo.save(r);
    }


    @Override
    @Transactional
    public Review moderate(Long reviewId, String statusLiteral) {
        Review r = reviewRepo.findById(reviewId)
                .orElseThrow(() -> new IllegalArgumentException("review not found: " + reviewId));

        Status oldStatus = r.getStatus();
        Status newStatus = parseStatus(statusLiteral);
        if (newStatus == Status.pending) {
            throw new IllegalArgumentException("cannot set to 'pending' in moderation");
        }
        if (oldStatus == newStatus) {
            return r;
        }

        r.setStatus(newStatus);
        r = reviewRepo.save(r);

        int delta = 0;
        if (oldStatus == Status.pending && newStatus == Status.approved) {
            delta = +10;
        } else if (oldStatus == Status.pending && newStatus == Status.rejected) {
            delta = -10;
        }

        if (delta != 0) {
            User author = r.getUser();
            author.addActivityScore(delta);
            userRepo.save(author);
        }
        return r;
    }

    @Override
    @Transactional
    public void adminDelete(Long reviewId) {
        if (!reviewRepo.existsById(reviewId)) {
            throw new IllegalArgumentException("review not found: " + reviewId);
        }
        // detach children first to satisfy FK on parentReview
        reviewRepo.clearParentForChildren(reviewId);
        reviewRepo.deleteById(reviewId);
    }

    private Status parseStatus(String literal) {
        return Status.valueOf(literal.trim().toLowerCase(Locale.ROOT));
    }

    @Override
    public Page<ReviewDTO> findReviews(int page, int size, String username, String status) {
        Pageable pageable = PageRequest.of(page, size);

        Review.Status statusEnum = null;
        if (status != null && !status.isBlank()) {
            try {
                statusEnum = Review.Status.valueOf(status.toLowerCase());
            } catch (IllegalArgumentException e) {
                statusEnum = null;
            }
        }

        return reviewRepo.findAllReviews(username, statusEnum, pageable);
    }

    @Transactional
    @Override
    public Map<String, Object> deleteReview(Long reviewId, Long parentId) {
        Map<String, Object> result = new HashMap<>();

        if (parentId == null) {
            jdbcTemplate.update("DELETE FROM ratings WHERE review_id = ?", reviewId);

            jdbcTemplate.update("DELETE FROM reviews WHERE review_id = ?", reviewId);

            result.put("type", "parent");
            result.put("deletedParentId", reviewId);
            result.put("message", "Deleted parent review, its rating, and all child reviews automatically by cascade.");
        } else {
            jdbcTemplate.update("DELETE FROM reviews WHERE review_id = ?", reviewId);

            result.put("type", "child");
            result.put("deletedReviewId", reviewId);
            result.put("message", "Deleted child review successfully.");
        }

        return result;
    }


}
