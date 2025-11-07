package com.example.library.service;

import com.example.library.model.*;
import com.example.library.repository.UserRankView;
import com.example.library.repository.UserRepository;
import com.example.library.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserServiceTests {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private UserServiceImpl service;
    private User user;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        service = new UserServiceImpl(userRepository, passwordEncoder);

        user = new User();
        user.setUserId(1L);
        user.setUsername("Tom");
        user.setEmail("tom@example.com");
        user.setStatus(User.Status.active);
        user.setActivityScore(100);
        user.setRole(User.Role.Reader);
        user.setPointsUpdatedAt(LocalDateTime.now());

        // ---- 模拟四种子列表 ----
        Reservation reservation = new Reservation();
        reservation.setUser(user);
        reservation.setReservationId(1L);
        reservation.setReservedAt(LocalDateTime.now());
        reservation.setStatus(Reservation.Status.active);
        user.setReservations(List.of(reservation));

        BorrowRecord borrowRecord = new BorrowRecord();
        borrowRecord.setUser(user);
        borrowRecord.setBorrowId(2L);
        borrowRecord.setBorrowDate(LocalDateTime.now());
        borrowRecord.setReturnDate(LocalDateTime.now());
        borrowRecord.setStatus(BorrowRecord.Status.borrowed);
        user.setBorrowRecords(List.of(borrowRecord));

        Review review = new Review();
        review.setUser(user);
        review.setReviewId(3L);
        review.setContent("Nice");
        review.setStatus(Review.Status.approved);
        review.setCreatedAt(LocalDateTime.now());
        user.setReviews(List.of(review));

        Rating rating = new Rating();
        rating.setUser(user);
        rating.setRatingId(4L);
        rating.setScore(BigDecimal.TEN);
        user.setRatings(List.of(rating));
    }

    // ---------- register ----------
    @Test
    void testRegisterSuccess() {
        when(userRepository.existsByEmail("tom@example.com")).thenReturn(false);
        when(userRepository.existsByUsername("Tom")).thenReturn(false);
        when(passwordEncoder.encode("pwd")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User saved = service.register("Tom", "pwd", "tom@example.com");

        assertEquals("Tom", saved.getUsername());
        assertEquals("hashed", saved.getPasswordHash());
        assertEquals(User.Role.Reader, saved.getRole());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void testRegisterEmailExists() {
        when(userRepository.existsByEmail("tom@example.com")).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> service.register("Tom", "pwd", "tom@example.com"));
    }

    @Test
    void testRegisterUsernameExists() {
        when(userRepository.existsByEmail("tom@example.com")).thenReturn(false);
        when(userRepository.existsByUsername("Tom")).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
                () -> service.register("Tom", "pwd", "tom@example.com"));
    }

    // ---------- findByEmail ----------
    @Test
    void testFindByEmail() {
        when(userRepository.findByEmail("tom@example.com")).thenReturn(Optional.of(user));
        Optional<User> result = service.findByEmail("tom@example.com");
        assertTrue(result.isPresent());
        assertEquals("Tom", result.get().getUsername());
    }

    // ---------- getUserInfoById ----------
    @Test
    void testGetUserInfoById() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        Map<String, Object> info = service.getUserInfoById(1L);
        assertEquals(1L, info.get("userId"));
        assertTrue(((List<?>) info.get("reservations")).size() > 0);
        assertTrue(((List<?>) info.get("borrowRecords")).size() > 0);
        assertTrue(((List<?>) info.get("reviews")).size() > 0);
        assertTrue(((List<?>) info.get("ratings")).size() > 0);
    }

    @Test
    void testGetUserInfoByIdNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> service.getUserInfoById(99L));
    }

    // ---------- updateUserStatus ----------
    @Test
    void testUpdateUserStatus() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.save(user)).thenReturn(user);

        User updated = service.updateUserStatus(1L, User.Status.banned);

        assertEquals(User.Status.banned, updated.getStatus());
        verify(userRepository).save(user);
    }

    @Test
    void testUpdateUserStatusNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> service.updateUserStatus(99L, User.Status.active));
    }

    // ---------- getActiveRanking ----------
    @Test
    void testGetActiveRankingDefaultAll() {
        User u = new User();
        u.setUsername("Alice");
        u.setActivityScore(200);
        u.setPointsUpdatedAt(LocalDateTime.of(2025, 1, 1, 12, 0));

        Page<User> page = new PageImpl<>(List.of(u));
        when(userRepository.findByRole(eq(User.Role.Reader), any(Pageable.class)))
                .thenReturn(page);

        Page<Map<String, Object>> result = service.getActiveRanking(1, 10, "all");

        assertEquals(1, result.getTotalElements());
        assertTrue(result.getContent().get(0).get("pointsUpdatedAt").toString().contains("2025"));
    }

    @Test
    void testGetActiveRankingMonth() {
        User u = new User();
        u.setUsername("Bob");
        u.setActivityScore(300);
        u.setPointsUpdatedAt(LocalDateTime.now());

        Page<User> page = new PageImpl<>(List.of(u));
        when(userRepository.findByRoleAndPointsUpdatedAtBetween(
                eq(User.Role.Reader), any(), any(), any(Pageable.class)))
                .thenReturn(page);

        Page<Map<String, Object>> result = service.getActiveRanking(1, 10, "month");
        assertEquals("Bob", result.getContent().get(0).get("username"));
    }

    // ---------- getUserRank ----------
    @Test
    void testGetUserRank() {
        UserRankView mockView = new UserRankView() {
            public String getUsername() { return "Tom"; }
            public Integer getMyPoints() { return 100; }
            public Integer getMyRank() { return 3; }
            public LocalDateTime getPointsUpdatedAt() { return null; }
        };
        when(userRepository.findUserRank("Tom")).thenReturn(mockView);

        UserRankView view = service.getUserRank("Tom");
        assertEquals("Tom", view.getUsername());
        assertEquals(3, view.getMyRank());
    }

    // ---------- getAllUsers ----------
    @Test
    void testGetAllUsersBothFilters() {
        Page<User> page = new PageImpl<>(List.of(user));
        when(userRepository.findByUsernameContainingIgnoreCaseAndStatus(
                eq("Tom"), eq(User.Status.active), any(Pageable.class)))
                .thenReturn(page);

        Map<String, Object> result = service.getAllUsers("Tom", "active", 0, 10);

        assertEquals(1, ((List<?>) result.get("content")).size());
        verify(userRepository).findByUsernameContainingIgnoreCaseAndStatus(anyString(), any(), any());
    }

    @Test
    void testGetAllUsersUsernameOnly() {
        Page<User> page = new PageImpl<>(List.of(user));
        when(userRepository.findByUsernameContainingIgnoreCase(eq("Tom"), any(Pageable.class)))
                .thenReturn(page);

        Map<String, Object> result = service.getAllUsers("Tom", "", 0, 10);

        assertEquals(1, ((List<?>) result.get("content")).size());
        verify(userRepository).findByUsernameContainingIgnoreCase(eq("Tom"), any());
    }

    @Test
    void testGetAllUsersStatusOnly() {
        Page<User> page = new PageImpl<>(List.of(user));
        when(userRepository.findByStatus(eq(User.Status.active), any(Pageable.class)))
                .thenReturn(page);

        Map<String, Object> result = service.getAllUsers(null, "active", 0, 10);

        assertEquals("Tom", ((List<Map<String, Object>>) result.get("content")).get(0).get("username"));
        verify(userRepository).findByStatus(eq(User.Status.active), any());
    }

    @Test
    void testGetAllUsersNoFilter() {
        Page<User> page = new PageImpl<>(List.of(user));
        when(userRepository.findAll(any(Pageable.class))).thenReturn(page);

        Map<String, Object> result = service.getAllUsers(null, null, 0, 10);

        assertEquals(1, ((List<?>) result.get("content")).size());
        verify(userRepository).findAll(any(Pageable.class));
    }

    @Test
    void testGetAllUsersInvalidStatusThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> service.getAllUsers("Tom", "invalid", 0, 10));
    }
}
