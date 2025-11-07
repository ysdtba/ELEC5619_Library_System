package com.example.library.repository;

import com.example.library.model.Book;
import com.example.library.model.User;
import com.example.library.model.WaitingList;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface WaitingListRepository extends JpaRepository<WaitingList, Long> {

    // Head of the queue for a given book (used on return + scheduler cascade)
    Optional<WaitingList> findFirstByBookAndStatusOrderByJoinedAtAsc(Book book, WaitingList.Status status);

    // Handy for admin/debug views
    List<WaitingList> findByBookAndStatus(Book book, WaitingList.Status status);

    // Prevent duplicate entries in the same status
    boolean existsByBookAndUserAndStatus(Book book, User user, WaitingList.Status status);

    // Look up a specific entry (used to honor a user's notified/held spot on borrow)
    Optional<WaitingList> findByBookAndUserAndStatus(Book book, User user, WaitingList.Status status);

    // Scheduler: all NOTIFIED entries whose hold window has expired
    List<WaitingList> findByStatusAndExpireTimeBefore(WaitingList.Status status, LocalDateTime cutoff);

    // All user wait records (any status)
    List<WaitingList> findByUserOrderByJoinedAtDesc(User user);

    // Administrator view all records in waiting status
    List<WaitingList> findByStatusOrderByJoinedAtAsc(WaitingList.Status status);

    // View the waiting queue for a specific book
    List<WaitingList> findByBookAndStatusOrderByJoinedAtAsc(Book book, WaitingList.Status status);

    @Query("""
    select w from WaitingList w
    join fetch w.book b
    join fetch w.user u
    where u = :user
    order by w.joinedAt desc
""")
    List<WaitingList> findByUserWithBookAndUserOrderByJoinedAtDesc(@Param("user") User user);


    @Query("""
    select w from WaitingList w
    join fetch w.book b
    join fetch w.user u
    where w.status = :status
    order by w.joinedAt asc
""")
    List<WaitingList> findByStatusWithBookAndUserOrderByJoinedAtAsc(
            @Param("status") WaitingList.Status status);

    @Query("""
    select w from WaitingList w
    join fetch w.book b
    join fetch w.user u
    where b.bookId = :bookId and w.status = :status
    order by w.joinedAt asc
""")
    List<WaitingList> findByBookIdAndStatusWithBookAndUserOrderByJoinedAtAsc(
            @Param("bookId") Long bookId,
            @Param("status") WaitingList.Status status
    );

    boolean existsByUser_UserIdAndBook_BookIdAndStatusIn(
            Long userId, Long bookId, Collection<WaitingList.Status> statuses);


    void deleteByReservation_ReservationId(Long reservationId);

    @Query("""
    select wl
    from WaitingList wl
    join fetch wl.book b
    join fetch wl.user u
    where wl.status in (:statuses)
    order by b.bookId asc, wl.joinedAt asc
""")
    List<WaitingList> findAllOrderedWithBookAndUser(@Param("statuses") List<WaitingList.Status> statuses);


    @Query(value = """
        SELECT 
            wl.book_id AS bookId,
            b.title AS bookTitle,
            wl.user_id AS userId,
            u.username AS username,
            wl.joined_at AS joinedAt,
            COUNT(*) OVER (PARTITION BY wl.book_id) AS totalWaiters,
            ROW_NUMBER() OVER (PARTITION BY wl.book_id ORDER BY wl.joined_at ASC) AS rankPosition
        FROM waiting_list wl
        JOIN books b ON wl.book_id = b.book_id
        JOIN users u ON wl.user_id = u.user_id
        WHERE wl.status in ('waiting','notified')
    """, nativeQuery = true)
    List<Map<String, Object>> findAllRanked();

    Optional<WaitingList> findByReservation_ReservationId(Long reservationId);

}