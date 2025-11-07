package com.example.library.repository;

import com.example.library.model.Book;
import com.example.library.model.Reservation;
import com.example.library.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /** Latest appointment record (used for status synchronization) */
    Optional<Reservation> findTopByBookAndUserOrderByReservedAtDesc(Book book, User user);

    boolean existsByUserAndBookAndStatusIn(User user, Book book, List<Reservation.Status> statuses);

    @Query("""
        SELECT r FROM Reservation r
        WHERE (:username IS NULL OR LOWER(r.user.username) LIKE LOWER(CONCAT('%', :username, '%')))
          AND (:bookTitle IS NULL OR LOWER(r.book.title) LIKE LOWER(CONCAT('%', :bookTitle, '%')))
        """)
    Page<Reservation> findAllWithFilter(@Param("username") String username,
                                        @Param("bookTitle") String bookTitle,
                                        Pageable pageable);

    @Query("""
        SELECT r FROM Reservation r
        WHERE r.user.userId = :userId
          AND (:status IS NULL OR r.status = :status)
          AND (:bookTitle IS NULL OR LOWER(r.book.title) LIKE LOWER(CONCAT('%', :bookTitle, '%')))
        ORDER BY r.reservedAt DESC
        """)
    Page<Reservation> findUserReservations(
            @Param("userId") Long userId,
            @Param("status") Reservation.Status status,
            @Param("bookTitle") String bookTitle,
            Pageable pageable
    );
}
