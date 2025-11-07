package com.example.library.repository;

import com.example.library.model.Review;
import com.example.library.model.Review.Status;
import com.example.library.model.ReviewDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface ReviewRepository extends JpaRepository<Review, Long> {

    // View the comments (timeline) of a book, newest first, eagerly fetch reviewer (user)
    @EntityGraph(attributePaths = {"user"})
    List<Review> findByBook_BookIdOrderByCreatedAtDesc(Long bookId);

    // View comments of a book filtered by status, eagerly fetch reviewer (user)
    @EntityGraph(attributePaths = {"user"})
    List<Review> findByBook_BookIdAndStatusOrderByCreatedAtDesc(Long bookId, Status status);

    // Get replies of a parent review (add @EntityGraph here too if you need username on replies)
    List<Review> findByParentReview_ReviewIdOrderByCreatedAtAsc(Long parentReviewId);

    // Before deleting a review that may have replies, null out children's parent to avoid FK issues
    @Modifying
    @Query("update Review r set r.parentReview = null where r.parentReview.reviewId = :id")
    void clearParentForChildren(@Param("id") Long id);

    @Query("""
        SELECT new com.example.library.model.ReviewDTO(
            r.reviewId,
            r.content,
            CONCAT('', r.status),
            u.username,
            b.title,
            r.createdAt,
            r.parentReview.reviewId
        )
        FROM Review r
        JOIN r.user u
        JOIN r.book b
        WHERE (:username IS NULL OR u.username LIKE %:username%)
          AND (:status IS NULL OR r.status = :status)
        ORDER BY r.createdAt DESC
    """)
    Page<ReviewDTO> findAllReviews(
            @Param("username") String username,
            @Param("status") com.example.library.model.Review.Status status,
            Pageable pageable
    );

}