package com.example.library.repository;

import com.example.library.model.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RatingRepository extends JpaRepository<Rating, Long> {

    // use nested property names explicitly:

    List<Rating> findByUser_UserIdAndBook_BookIdOrderByCreatedAtAsc(Long userId, Long bookId);

    Rating findTopByUser_UserIdAndBook_BookIdOrderByCreatedAtDesc(Long userId, Long bookId);

    long countByBook_BookId(Long bookId);

    @Query("select avg(r.score) from Rating r where r.book.bookId = :bookId")
    Double findAverageByBookId(@Param("bookId") Long bookId);


    void deleteByUser_UserIdAndReview_ReviewId(Long userId, Long reviewId);
}