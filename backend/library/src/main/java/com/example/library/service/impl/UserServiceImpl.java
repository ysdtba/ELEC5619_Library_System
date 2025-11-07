package com.example.library.service.impl;

import com.example.library.model.User;
import com.example.library.repository.UserRankView;
import com.example.library.repository.UserRepository;
import com.example.library.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {
    // visit DB
    private final UserRepository userRepository;
    // password Bcrypt
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public User register(String name, String password, String email) {
        // check if email is in the DB
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email already registered");
        }
        // check if the username have been used
        if (userRepository.existsByUsername(name)) {
            throw new IllegalArgumentException("Username already taken");
        }

        // create new user
        User user = new User();
        user.setUsername(name);
        user.setEmail(email);
        // the password hashed with passwordEncoder
        user.setPasswordHash(passwordEncoder.encode(password));
        // default role Reader
        user.setRole(User.Role.Reader);
        // default status: active
        user.setStatus(User.Status.active);

        // save in the DB and return the new user
        return userRepository.save(user);
    }

    @Override
    // use for login
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }


    @Transactional
    @Override
    public Map<String, Object> getUserInfoById(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Map<String, Object> result = new HashMap<>();
        result.put("userId", user.getUserId());
        result.put("username", user.getUsername());
        result.put("email", user.getEmail());
        result.put("status", user.getStatus());
        result.put("activityScore", user.getActivityScore());

        // reservation info
        result.put("reservations", user.getReservations().stream().map(res -> {
            Map<String, Object> map = new HashMap<>();
            map.put("reservationId", res.getReservationId());
            map.put("reservedAt", res.getReservedAt());
            map.put("status", res.getStatus());
            map.put("bookTitle", res.getBook() != null ? res.getBook().getTitle() : null);
            return map;
        }).toList());

        // borrow info
        result.put("borrowRecords", user.getBorrowRecords().stream().map(borrow -> {
            Map<String, Object> map = new HashMap<>();
            map.put("borrowId", borrow.getBorrowId());
            map.put("borrowDate", borrow.getBorrowDate());
            map.put("returnDate", borrow.getReturnDate());
            map.put("status", borrow.getStatus());
            map.put("bookTitle", borrow.getBook() != null ? borrow.getBook().getTitle() : null);
            return map;
        }).toList());

        // reviews
        result.put("reviews", user.getReviews().stream().map(review -> {
            Map<String, Object> map = new HashMap<>();
            map.put("reviewId", review.getReviewId());
            map.put("content", review.getContent());
            map.put("status", review.getStatus());
            map.put("createdAt", review.getCreatedAt());
            map.put("bookTitle", review.getBook() != null ? review.getBook().getTitle() : null);
            return map;
        }).toList());

        // ratings
        result.put("ratings", user.getRatings().stream().map(rating -> {
            Map<String, Object> map = new HashMap<>();
            map.put("ratingId", rating.getRatingId());
            map.put("score", rating.getScore());
            map.put("bookTitle", rating.getBook() != null ? rating.getBook().getTitle() : null);
            return map;
        }).toList());

        return result;
    }

    @Override
    public User updateUserStatus(Long userId, User.Status status) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setStatus(status);
        return userRepository.save(user);
    }

    @Override
    public Page<Map<String, Object>> getActiveRanking(int page, int size, String filter) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "activityScore"));

        LocalDateTime startOfMonth = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        LocalDateTime endOfMonth = startOfMonth.plusMonths(1);

        Page<User> userPage;

        if ("month".equalsIgnoreCase(filter)) {
            userPage = userRepository.findByRoleAndPointsUpdatedAtBetween(
                    User.Role.Reader, startOfMonth, endOfMonth, pageable);
        } else {
            userPage = userRepository.findByRole(User.Role.Reader, pageable);
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        return userPage.map(u -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("username", u.getUsername());
            row.put("activityScore", u.getActivityScore());
            row.put("pointsUpdatedAt",
                    u.getPointsUpdatedAt() != null ? u.getPointsUpdatedAt().format(formatter) : null);
            return row;
        });
    }


    @Override
    public UserRankView getUserRank(String username) {
        return userRepository.findUserRank(username);
    }

    @Override
    public Map<String, Object> getAllUsers(String username, String status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "userId"));
        Page<User> usersPage;

        boolean hasUsername = username != null && !username.isBlank();
        boolean hasStatus = status != null && !status.isBlank();

        if (hasUsername && hasStatus) {
            User.Status enumStatus;
            try {
                enumStatus = User.Status.valueOf(status.toLowerCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid status. Valid: active, banned, pending");
            }
            usersPage = userRepository.findByUsernameContainingIgnoreCaseAndStatus(username, enumStatus, pageable);
        } else if (hasUsername) {
            usersPage = userRepository.findByUsernameContainingIgnoreCase(username, pageable);
        } else if (hasStatus) {
            User.Status enumStatus;
            try {
                enumStatus = User.Status.valueOf(status.toLowerCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid status. Valid: active, banned, pending");
            }
            usersPage = userRepository.findByStatus(enumStatus, pageable);
        } else {
            usersPage = userRepository.findAll(pageable);
        }

        List<Map<String, Object>> content = usersPage.getContent().stream().map(user -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("userId", user.getUserId());
            map.put("username", user.getUsername());
            map.put("email", user.getEmail());
            map.put("role", user.getRole().name());
            map.put("status", user.getStatus().name());
            map.put("score", user.getActivityScore());
            map.put("createdAt", user.getCreatedAt());
            map.put("lastUpdated", user.getPointsUpdatedAt());
            return map;
        }).collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", content);
        result.put("currentPage", usersPage.getNumber());
        result.put("totalPages", usersPage.getTotalPages());
        result.put("totalElements", usersPage.getTotalElements());
        result.put("pageSize", usersPage.getSize());
        result.put("hasNext", usersPage.hasNext());
        result.put("hasPrevious", usersPage.hasPrevious());

        return result;
    }

}
