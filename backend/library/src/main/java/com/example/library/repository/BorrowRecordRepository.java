package com.example.library.repository;

import com.example.library.model.Book;
import com.example.library.model.BorrowRecord;
import com.example.library.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BorrowRecordRepository extends JpaRepository<BorrowRecord, Long> {

    // --- Duplicate-active-borrow guard (used in borrow()) ---
    @EntityGraph(attributePaths = {"book", "user"})
    Optional<BorrowRecord> findByBookAndUserAndStatus(Book book, User user, BorrowRecord.Status status);

    // --- Active borrows for a user ---
    // EntityGraph keeps it safe if you later show book/user info in responses
    @EntityGraph(attributePaths = {"book", "user"})
    List<BorrowRecord> findByUser_UserIdAndStatus(Long userId, BorrowRecord.Status status);

    // (kept for compatibility; not strictly needed if you use the one above everywhere)
    @Deprecated
    List<BorrowRecord> findByUserAndStatus(User user, BorrowRecord.Status status);

    // --- Single ACTIVE borrow (used in returnBook()) ---
    @EntityGraph(attributePaths = {"book", "user"})
    Optional<BorrowRecord> findFirstByUser_UserIdAndBook_BookIdAndStatus(
            Long userId, Long bookId, BorrowRecord.Status status);

    // --- History table for (user, book), newest first ---
    @Query("""
        select br
        from BorrowRecord br
        join fetch br.book b
        join fetch br.user u
        where u.userId = :userId and b.bookId = :bookId
        order by br.borrowDate desc
    """)
    List<BorrowRecord> findByUserAndBookWithJoinsOrderByBorrowDateDesc(
            @Param("userId") Long userId,
            @Param("bookId") Long bookId
    );

    // If you prefer derived method naming, keep this too (EntityGraph ensures eager load)
    @EntityGraph(attributePaths = {"book", "user"})
    List<BorrowRecord> findByUser_UserIdAndBook_BookIdOrderByBorrowDateDesc(Long userId, Long bookId);

    // Optional: DB-side status filter variant (also eager)
    @EntityGraph(attributePaths = {"book", "user"})
    List<BorrowRecord> findByUser_UserIdAndBook_BookIdAndStatusOrderByBorrowDateDesc(
            Long userId, Long bookId, BorrowRecord.Status status);

    Page<BorrowRecord> findByUser_UserId(Long userId, Pageable pageable);
    Page<BorrowRecord> findByUser_UserIdAndStatus(Long userId, BorrowRecord.Status status, Pageable pageable);
}