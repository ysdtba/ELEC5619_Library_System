package com.example.library.repository;

import com.example.library.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;


public interface UserRepository extends JpaRepository<User, Long> {
    boolean existsByEmail(String email);
    boolean existsByUsername(String username);
    Optional<User> findByEmail(String email);
    Page<User> findByRole(User.Role role, Pageable pageable);
    Page<User> findByRoleAndPointsUpdatedAtBetween(
            User.Role role,
            LocalDateTime start,
            LocalDateTime end,
            Pageable pageable);

    @Query(value = """
        SELECT
          u1.username AS username,
          u1.activity_score AS myPoints,
          1 + (
            SELECT COUNT(*)
            FROM users u2
            WHERE u2.role <> 'Librarian'
              AND (
                   u2.activity_score > u1.activity_score
                OR (u2.activity_score = u1.activity_score
                    AND IFNULL(u2.points_updated_at, '1970-01-01') < IFNULL(u1.points_updated_at, '1970-01-01'))
              )
          ) AS myRank,
          u1.points_updated_at AS pointsUpdatedAt          
        FROM users u1
        WHERE u1.username = :username
          AND u1.role <> 'Librarian'
        """, nativeQuery = true)
    UserRankView findUserRank(@Param("username") String username);

    Page<User> findByUsernameContainingIgnoreCase(String username, Pageable pageable);

    Page<User> findByStatus(User.Status status, Pageable pageable);

    Page<User> findByUsernameContainingIgnoreCaseAndStatus(String username, User.Status status, Pageable pageable);

}