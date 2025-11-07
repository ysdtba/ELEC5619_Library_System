package com.example.library.service;
import com.example.library.model.Rating;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface RatingService {

    /**
     * Create or update (upsert) the current user's rating for a book.
     *
     * @param bookId   target book
     * @param userId   current user
     * @param reviewId
     * @param score    rating score (1–5); validation is enforced in entity/controller
     * @return the persisted Rating entity
     */
    Rating createMyRatingForReview(Long bookId, Long userId, Long reviewId, BigDecimal score);

    /**
     * Get the current user's rating for a book, if any.
     */
    Optional<Rating> getLatestRatingOnBook(Long bookId, Long userId);

    List<Rating> listMyRatingsOnBook(Long bookId, Long userId);
    /**
     * Delete the current user's rating for a book (no-op if not present).
     */
    void deleteMyRatingOnReview(Long bookId, Long userId);

    /**
     * Compute the average score for a book (null if no ratings yet).
     */
    Double getAverageForBook(Long bookId);

    /**
     * Count ratings for a book.
     */
    long getCountForBook(Long bookId);

}