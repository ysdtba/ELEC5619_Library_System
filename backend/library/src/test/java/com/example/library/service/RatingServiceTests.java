package com.example.library.service;

import com.example.library.model.*;
import com.example.library.repository.*;
import com.example.library.service.impl.RatingServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RatingServiceTests {

    private RatingRepository ratingRepository;
    private BookRepository bookRepository;
    private ReviewRepository reviewRepository;
    private UserRepository userRepository;

    private RatingServiceImpl service;

    private Book book;
    private User user;
    private Review review;

    @BeforeEach
    void setUp() {
        ratingRepository = mock(RatingRepository.class);
        bookRepository = mock(BookRepository.class);
        reviewRepository = mock(ReviewRepository.class);
        userRepository = mock(UserRepository.class);

        service = new RatingServiceImpl(ratingRepository, bookRepository, reviewRepository, userRepository);

        book = new Book();
        book.setBookId(10L);

        user = new User();
        user.setUserId(1L);
        user.setStatus(User.Status.active);

        review = new Review();
        review.setReviewId(100L);
        review.setBook(book);
    }

    @Test
    void testCreateMyRatingForReviewSuccess() {
        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(reviewRepository.findById(100L)).thenReturn(Optional.of(review));

        Rating saved = Rating.builder()
                .book(book).user(user).review(review).score(BigDecimal.valueOf(4.5)).build();

        when(ratingRepository.save(any(Rating.class))).thenReturn(saved);

        Rating result = service.createMyRatingForReview(10L, 1L, 100L, BigDecimal.valueOf(4.5));

        assertEquals(BigDecimal.valueOf(4.5), result.getScore());
        verify(ratingRepository).save(any(Rating.class));
    }

    @Test
    void testCreateMyRatingBookNotFound() {
        when(bookRepository.findById(10L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.createMyRatingForReview(10L, 1L, 100L, BigDecimal.ONE));
    }

    @Test
    void testCreateMyRatingUserNotFound() {
        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));
        when(userRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.createMyRatingForReview(10L, 1L, 100L, BigDecimal.ONE));
    }

    @Test
    void testCreateMyRatingReviewNotFound() {
        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(reviewRepository.findById(100L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class,
                () -> service.createMyRatingForReview(10L, 1L, 100L, BigDecimal.ONE));
    }

    @Test
    void testCreateMyRatingWithParentReview() {
        Review childReview = new Review();
        childReview.setReviewId(200L);
        childReview.setBook(book);
        childReview.setParentReview(new Review());

        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(reviewRepository.findById(200L)).thenReturn(Optional.of(childReview));

        assertThrows(IllegalArgumentException.class,
                () -> service.createMyRatingForReview(10L, 1L, 200L, BigDecimal.ONE));
    }

    @Test
    void testCreateMyRatingReviewNotBelongToBook() {
        Book otherBook = new Book();
        otherBook.setBookId(99L);
        review.setBook(otherBook);

        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(reviewRepository.findById(100L)).thenReturn(Optional.of(review));

        assertThrows(IllegalArgumentException.class,
                () -> service.createMyRatingForReview(10L, 1L, 100L, BigDecimal.ONE));
    }

    @Test
    void testGetLatestRatingOnBook() {
        Rating r = new Rating();
        r.setScore(BigDecimal.TEN);
        when(ratingRepository.findTopByUser_UserIdAndBook_BookIdOrderByCreatedAtDesc(1L, 10L)).thenReturn(r);

        Optional<Rating> result = service.getLatestRatingOnBook(10L, 1L);
        assertTrue(result.isPresent());
        assertEquals(BigDecimal.TEN, result.get().getScore());
    }

    @Test
    void testListMyRatingsOnBook() {
        Rating r = new Rating();
        r.setScore(BigDecimal.ONE);
        when(ratingRepository.findByUser_UserIdAndBook_BookIdOrderByCreatedAtAsc(1L, 10L))
                .thenReturn(List.of(r));

        List<Rating> list = service.listMyRatingsOnBook(10L, 1L);
        assertEquals(1, list.size());
    }

    @Test
    void testDeleteMyRatingOnReview() {
        doNothing().when(ratingRepository).deleteByUser_UserIdAndReview_ReviewId(1L, 100L);
        service.deleteMyRatingOnReview(100L, 1L);
        verify(ratingRepository).deleteByUser_UserIdAndReview_ReviewId(1L, 100L);
    }

    @Test
    void testGetAverageForBook() {
        when(ratingRepository.findAverageByBookId(10L)).thenReturn(4.2);
        Double avg = service.getAverageForBook(10L);
        assertEquals(4.2, avg);
    }

    @Test
    void testGetCountForBook() {
        when(ratingRepository.countByBook_BookId(10L)).thenReturn(5L);
        long count = service.getCountForBook(10L);
        assertEquals(5L, count);
    }
}
