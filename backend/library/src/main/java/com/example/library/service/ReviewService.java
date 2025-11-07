package com.example.library.service;

import com.example.library.model.Review;
import com.example.library.model.ReviewDTO;
import org.springframework.data.domain.Page;

import java.util.List;
import java.util.Map;

public interface ReviewService {

    // By default, only "APPROVED" is returned; The status can be passed as "pending"/"approved"/"rejected"
    List<Review> listReviews(Long bookId, String statusOrNull);

    // create or reply to a comment: bookId, email, content, parentReviewId
    Review createReview(Long bookId, String email, String content, Long parentReviewId);

    // Administrator review: approved / rejected
    Review moderate(Long reviewId, String statusLiteral);

    // ADMIN: hard delete a review by id (also detaches children before delete)
    void adminDelete(Long reviewId);

    public Page<ReviewDTO> findReviews(int page, int size, String username, String status);

    public Map<String, Object> deleteReview(Long reviewId, Long parentId);
}