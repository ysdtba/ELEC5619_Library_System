package com.example.library.controller;

import com.example.library.model.User;
import com.example.library.repository.UserRepository;
import com.example.library.service.RatingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/books/{bookId}")
@RequiredArgsConstructor
public class RatingController {

    private final RatingService ratingService;
    private final UserRepository userRepository;

    /** Retrieve the authenticated user's rating for a book. Returns 404 if no rating exists. */
    @GetMapping("/rating")
    public Map<String, Object> myLatestRating(@PathVariable Long bookId, Authentication auth) {
        Long userId = currentUserId(auth);
        var r = ratingService.getLatestRatingOnBook(bookId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No rating found for this user and book"));

        Double avg = ratingService.getAverageForBook(bookId);
        long count = ratingService.getCountForBook(bookId);

        return Map.of(
                "bookId", bookId,
                "userId", userId,      // include userId
                "score", r.getScore(),
                "average", avg,
                "count", count
        );
    }

    /** Delete the authenticated user's rating for a book. */
    @DeleteMapping("/rating")
    public void deleteMyRating(@PathVariable Long bookId, @RequestParam(required = true) Long reviewId,Authentication auth) {
        Long userId = currentUserId(auth);
        ratingService.deleteMyRatingOnReview(bookId, userId);
    }

    /** Retrieve the rating summary for a book (average score and total count). */
    @GetMapping("/rating/summary")
    public Map<String, Object> summary(@PathVariable Long bookId) {
        Double avg = ratingService.getAverageForBook(bookId); // may be null
        long count = ratingService.getCountForBook(bookId);

        var resp = new LinkedHashMap<String, Object>();
        resp.put("bookId", bookId);
        resp.put("average", avg);
        resp.put("count", count);
        return resp;
    }

    private Long currentUserId(Authentication auth) {
        String email = auth.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + email));
        return user.getUserId();
    }
}