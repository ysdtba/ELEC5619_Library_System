package com.example.library.controller;

import com.example.library.model.Rating;
import com.example.library.model.User;
import com.example.library.repository.UserRepository;
import com.example.library.service.RatingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RatingControllerTests {

    private RatingService ratingService;
    private UserRepository userRepository;
    private RatingController controller;
    private Authentication auth;
    private User mockUser;

    @BeforeEach
    void setUp() {
        ratingService = mock(RatingService.class);
        userRepository = mock(UserRepository.class);
        controller = new RatingController(ratingService, userRepository);

        auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("test@example.com");

        mockUser = new User();
        mockUser.setUserId(100L);
        mockUser.setEmail("test@example.com");

        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(mockUser));
    }

    @Test
    void testMyLatestRatingSuccess() {
        Rating r = new Rating();
        r.setScore(BigDecimal.valueOf(4.5));

        when(ratingService.getLatestRatingOnBook(1L, 100L))
                .thenReturn(Optional.of(r));
        when(ratingService.getAverageForBook(1L)).thenReturn(4.0);
        when(ratingService.getCountForBook(1L)).thenReturn(10L);

        Map<String, Object> resp = controller.myLatestRating(1L, auth);

        assertEquals(1L, resp.get("bookId"));
        assertEquals(100L, resp.get("userId"));
        assertEquals(BigDecimal.valueOf(4.5), resp.get("score"));
        assertEquals(4.0, resp.get("average"));
        assertEquals(10L, resp.get("count"));
    }

    @Test
    void testMyLatestRatingNotFound() {
        when(ratingService.getLatestRatingOnBook(2L, 100L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> controller.myLatestRating(2L, auth)
        );

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
        assertTrue(ex.getReason().contains("No rating found"));
    }

    @Test
    void testDeleteMyRating() {
        doNothing().when(ratingService).deleteMyRatingOnReview(1L, 100L);

        controller.deleteMyRating(1L, 99L, auth);

        verify(ratingService, times(1))
                .deleteMyRatingOnReview(1L, 100L);
    }

    @Test
    void testSummary() {
        when(ratingService.getAverageForBook(3L)).thenReturn(3.8);
        when(ratingService.getCountForBook(3L)).thenReturn(5L);

        Map<String, Object> resp = controller.summary(3L);

        assertEquals(3L, resp.get("bookId"));
        assertEquals(3.8, resp.get("average"));
        assertEquals(5L, resp.get("count"));
    }

    @Test
    void testUserNotFound() {
        when(userRepository.findByEmail("bad@example.com"))
                .thenReturn(Optional.empty());
        when(auth.getName()).thenReturn("bad@example.com");

        IllegalArgumentException ex = assertThrows(
                IllegalArgumentException.class,
                () -> controller.myLatestRating(1L, auth)
        );

        assertTrue(ex.getMessage().contains("User not found"));
    }
}
