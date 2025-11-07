package com.example.library.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "users",
        indexes = {
                @Index(name = "ix_users_email", columnList = "email"),
                @Index(name = "ix_users_username", columnList = "username")
        }
)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @EqualsAndHashCode.Include
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long userId;

    @NotBlank @Size(max = 50)
    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @ToString.Exclude
    @JsonIgnore
    @Column(nullable = false, length = 255)
    private String passwordHash;  // server-managed

    @NotBlank @Email @Size(max = 100)
    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.active;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder.Default
    @Column(nullable = false)
    private Integer activityScore = 0;

    @Column(name = "points_updated_at")
    private LocalDateTime pointsUpdatedAt;

    public enum Role { Visitor, Reader, Librarian }
    public enum Status { active, banned, pending }

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    @ToString.Exclude @JsonIgnore
    private List<Reservation> reservations;

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    @ToString.Exclude @JsonIgnore
    private List<WaitingList> waitingLists;

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    @ToString.Exclude @JsonIgnore
    private List<Review> reviews;

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    @ToString.Exclude @JsonIgnore
    private List<Rating> ratings;

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    @ToString.Exclude @JsonIgnore
    private List<BorrowRecord> borrowRecords;

    @OneToMany(mappedBy = "user", fetch = FetchType.LAZY)
    @ToString.Exclude @JsonIgnore
    private List<Notification> notifications;

    @PrePersist
    void ensureDefaults() {
        if (role == null) role = Role.Reader;
        if (status == null) status = Status.active;
        if (activityScore == null) activityScore = 0;
        // NEW: initialize pointsUpdatedAt on first insert
        if (pointsUpdatedAt == null) pointsUpdatedAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    @JsonIgnore
    public boolean isLibrarian() {
        return role == Role.Librarian;
    }

    // Change points and stamp the update time.
    public void addActivityScore(int delta) {
        if (this.activityScore == null) this.activityScore = 0;
        if (delta == 0) return; // no change, no timestamp bump
        this.activityScore += delta;
        if (this.activityScore < 0) this.activityScore = 0;
        // NEW: bump the timestamp whenever points change
        this.pointsUpdatedAt = LocalDateTime.now();
    }
}
