package com.example.library.model;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RatingTest {

    private static Validator validator;

    @BeforeAll
    static void setupValidator() {
        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @Test
    void testBuilderAndToString() {
        User user = new User();
        user.setUserId(1L);
        user.setStatus(User.Status.active);

        Book book = new Book();
        book.setBookId(100L);

        Rating rating = Rating.builder()
                .ratingId(10L)
                .user(user)
                .book(book)
                .score(BigDecimal.valueOf(4.5))
                .build();

        assertEquals(10L, rating.getRatingId());
        assertEquals(user, rating.getUser());
        assertEquals(book, rating.getBook());
        assertEquals(BigDecimal.valueOf(4.5), rating.getScore());

        // Lombok toString excludes user/book/review
        String toString = rating.toString();
        assertTrue(toString.contains("ratingId=10"));
        assertFalse(toString.contains("User("));
    }

    @Test
    void testSyncUserStatusFromUserCopiesStatus() throws Exception {
        User user = new User();
        user.setStatus(User.Status.banned);

        Rating rating = new Rating();
        rating.setUser(user);

        Method m = Rating.class.getDeclaredMethod("syncUserStatusFromUser");
        m.setAccessible(true);
        m.invoke(rating);

        assertEquals(User.Status.banned, rating.getUserStatus());
    }

    @Test
    void testSyncUserStatusDefaultsToActiveIfNull() throws Exception {
        Rating rating = new Rating();
        rating.setUser(null);
        rating.setUserStatus(null);

        Method m = Rating.class.getDeclaredMethod("syncUserStatusFromUser");
        m.setAccessible(true);
        m.invoke(rating);

        assertEquals(User.Status.active, rating.getUserStatus());
    }

    @Test
    void testValidationFailsIfScoreOutOfRange() {
        Rating rating = new Rating();
        rating.setScore(BigDecimal.valueOf(6.0));

        Set<ConstraintViolation<Rating>> violations = validator.validate(rating);
        assertFalse(violations.isEmpty());

        Rating rating2 = new Rating();
        rating2.setScore(BigDecimal.valueOf(-1.0));

        Set<ConstraintViolation<Rating>> violations2 = validator.validate(rating2);
        assertFalse(violations2.isEmpty());
    }

    @Test
    void testValidationPassesIfScoreValid() {
        Rating rating = new Rating();
        rating.setScore(BigDecimal.valueOf(3.5));

        Set<ConstraintViolation<Rating>> violations = validator.validate(rating);
        assertTrue(violations.isEmpty());
    }
}
