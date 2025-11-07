package com.example.library.service.impl;

import com.example.library.model.Book;
import com.example.library.model.Rating;
import com.example.library.model.Review;
import com.example.library.model.User;
import com.example.library.repository.BookRepository;
import com.example.library.repository.RatingRepository;
import com.example.library.repository.ReviewRepository;
import com.example.library.repository.UserRepository;
import com.example.library.service.RatingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class RatingServiceImpl implements RatingService {

    private final RatingRepository ratingRepository;
    private final BookRepository bookRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public Rating createMyRatingForReview(Long bookId, Long userId, Long reviewId, BigDecimal score) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found: " + bookId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new IllegalArgumentException("Review not found: " + reviewId));

        if (review.getParentReview() != null) {
            throw new IllegalArgumentException("Only top-level review can have a rating");
        }
        if (!Objects.equals(review.getBook().getBookId(), bookId)) {
            throw new IllegalArgumentException("Review does not belong to this book");
        }

        Rating rating = Rating.builder()
                .book(book)
                .user(user)
                .review(review)
                .score(score)
                .userStatus(user.getStatus())
                .build();

        return ratingRepository.save(rating);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Rating> getLatestRatingOnBook(Long bookId, Long userId) {
        return Optional.ofNullable(
                ratingRepository.findTopByUser_UserIdAndBook_BookIdOrderByCreatedAtDesc(userId, bookId)
        );
    }

    @Override
    @Transactional
    public List<Rating> listMyRatingsOnBook(Long bookId, Long userId) {
        return ratingRepository.findByUser_UserIdAndBook_BookIdOrderByCreatedAtAsc(userId, bookId);
    }

    @Override
    @Transactional
    public void deleteMyRatingOnReview(Long reviewId, Long userId) {
        ratingRepository.deleteByUser_UserIdAndReview_ReviewId(userId, reviewId);
    }

    @Override
    @Transactional(readOnly = true)
    public Double getAverageForBook(Long bookId) {
        return ratingRepository.findAverageByBookId(bookId);
    }

    @Override
    @Transactional(readOnly = true)
    public long getCountForBook(Long bookId) {
        return ratingRepository.countByBook_BookId(bookId);
    }
}

