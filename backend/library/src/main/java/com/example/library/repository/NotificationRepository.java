package com.example.library.repository;

import com.example.library.model.Notification;
import com.example.library.model.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /**
     * Fetch all notifications for a user, newest first.
     * Uses EntityGraph to eagerly fetch user to prevent LazyInitializationException.
     */
    @EntityGraph(attributePaths = "user")
    List<Notification> findByUserOrderByCreatedAtDesc(User user);

    List<Notification> findByUser_UserIdOrderByCreatedAtDesc(Long userId);

    /**
     * Fetch only unread notifications for a user, newest first.
     */
    @EntityGraph(attributePaths = "user")
    List<Notification> findByUserAndIsReadFalseOrderByCreatedAtDesc(User user);

    /**
     * Count unread notifications for quick badge display.
     */
    long countByUserAndIsReadFalse(User user);

    /**
     * Returns the number of updated rows.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("update Notification n set n.isRead = true where n.user = :user and n.isRead = false")
    int markAllReadFor(User user);
}
