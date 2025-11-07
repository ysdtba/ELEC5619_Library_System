package com.example.library.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import com.fasterxml.jackson.annotation.JsonIgnore;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "ratings",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_rating_review",
                        columnNames = {"review_id"}
                )
        },
        indexes = {
                @Index(name = "idx_rating_book", columnList = "book_id"),
                @Index(name = "idx_rating_user", columnList = "user_id")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"book", "user", "review"})
public class Rating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rating_id")
    private Long ratingId;

    // link to review ---
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "review_id",
            unique = true,
            foreignKey = @ForeignKey(name = "fk_rating_review")
    )
    @JsonIgnore
    private Review review;

    // --- Existing relations ---
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "book_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_rating_book")
    )
    private Book book;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_rating_user")
    )
    private User user;

    // Snapshot of user's status
    @Enumerated(EnumType.STRING)
    @Column(name = "user_status", nullable = false)
    private User.Status userStatus;

    @Column(nullable = false, precision = 2, scale = 1)
    @DecimalMin("0")
    @DecimalMax("5.0")
    private BigDecimal score;

    @CreationTimestamp
    @Column(nullable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime createdAt;

    // Keep userStatus synced automatically
    @PrePersist
    @PreUpdate
    private void syncUserStatusFromUser() {
        if (this.user != null) {
            this.userStatus = this.user.getStatus();
        }
        if (this.userStatus == null) {
            this.userStatus = User.Status.active;
        }
    }
}
