package com.example.library.service.impl;

import com.example.library.model.*;
import com.example.library.repository.*;
import com.example.library.service.ReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReservationServiceImpl implements ReservationService {

    private final ReservationRepository reservationRepo;
    private final UserRepository userRepo;
    private final BookRepository bookRepo;
    private final WaitingListRepository waitingListRepo;
    private final NotificationRepository notificationRepo;

    @Transactional
    @Override
    public Map<String, Object> createReservation(Long userId, Long bookId) {
        Map<String, Object> result = new HashMap<>();

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        Book book = bookRepo.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found: " + bookId));

        boolean exists = reservationRepo.existsByUserAndBookAndStatusIn(
                user,
                book,
                List.of(Reservation.Status.pending, Reservation.Status.active)
        );

        if (exists) {
            result.put("success", false);
            result.put("message", "You already have a reservation for this book.");
            return result;
        }

        Reservation reservation = Reservation.builder()
                .user(user)
                .book(book)
                .status(Reservation.Status.pending)
                .build();

        reservationRepo.save(reservation);

        result.put("success", true);
        result.put("message", "Reservation created successfully.");
        result.put("reservationId", reservation.getReservationId());
        return result;
    }

    @Override
    public Page<Map<String, Object>> getReservations(int page, int size, String username, String bookTitle) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "reservedAt"));
        Page<Reservation> reservations = reservationRepo.findAllWithFilter(username, bookTitle, pageable);

        // 将实体对象映射为自定义输出字段
        List<Map<String, Object>> mapped = reservations.getContent().stream().map(r -> {
            Map<String, Object> m = new HashMap<>();
            m.put("username", r.getUser().getUsername());
            m.put("bookTitle", r.getBook().getTitle());
            m.put("reservedAt", r.getReservedAt());
            m.put("status", r.getStatus().name());
            m.put("reservationId",  r.getReservationId());
            return m;
        }).collect(Collectors.toList());

        return new PageImpl<>(mapped, pageable, reservations.getTotalElements());
    }

    @Override
    @Transactional
    public Map<String, Object> updateReservationStatus(Long reservationId, String newStatus) {
        Map<String, Object> result = new HashMap<>();

        Reservation reservation = reservationRepo.findById(reservationId)
                .orElseThrow(() -> new IllegalArgumentException("Reservation not found: " + reservationId));

        newStatus = newStatus.toLowerCase();

        if (!List.of("active", "cancelled").contains(newStatus)) {
            result.put("success", false);
            result.put("message", "Invalid status. Only 'active' or 'cancelled' are allowed.");
            return result;
        }

        reservation.setStatus(Reservation.Status.valueOf(newStatus));
        reservationRepo.save(reservation);

        User user = reservation.getUser();
        Book book = reservation.getBook();

        if ("active".equals(newStatus)) {
            boolean exists = waitingListRepo.existsByUser_UserIdAndBook_BookIdAndStatusIn(
                    user.getUserId(),
                    book.getBookId(),
                    List.of(WaitingList.Status.waiting, WaitingList.Status.notified)
            );

            if (!exists) {
                WaitingList waiting = WaitingList.builder()
                        .user(user)
                        .book(book)
                        .reservation(reservation)
                        .status(WaitingList.Status.waiting)
                        .build();

                waitingListRepo.save(waiting);
                result.put("waitingListCreated", true);
            } else {
                result.put("waitingListCreated", false);
                result.put("message", "User already in waiting list for this book.");
            }

            Notification notification = Notification.builder()
                    .user(user)
                    .type("Reservation")
                    .subject("Reservation Approved")
                    .message("Your reservation for \"" + book.getTitle() + "\" has been approved and added to the waiting list.")
                    .emailSent(false)
                    .isRead(false)
                    .createdAt(LocalDateTime.now())
                    .build();
            notificationRepo.save(notification);

        }else if ("cancelled".equals(newStatus)) {
            Optional<WaitingList> maybeWaiting = waitingListRepo.findByReservation_ReservationId(reservationId);

            if (maybeWaiting.isPresent()) {
                WaitingList waiting = maybeWaiting.get();
                waiting.setStatus(WaitingList.Status.canceled);
                waitingListRepo.save(waiting);
                result.put("waitingListUpdated", true);
            } else {
                result.put("waitingListUpdated", false);
            }

            Notification notification = Notification.builder()
                    .user(user)
                    .type("Reservation")
                    .subject("Reservation Cancelled")
                    .message("Your reservation for \"" + book.getTitle() + "\" has been cancelled by the librarian.")
                    .emailSent(false)
                    .isRead(false)
                    .createdAt(LocalDateTime.now())
                    .build();
            notificationRepo.save(notification);
        }

        result.put("success", true);
        result.put("reservationId", reservationId);
        result.put("newStatus", reservation.getStatus().name());
        return result;
    }




    @Override
    public Map<String, Object> getUserReservations(Long userId, String bookTitle, String status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "reservedAt"));

        Reservation.Status enumStatus = null;
        if (status != null && !status.isBlank()) {
            try {
                enumStatus = Reservation.Status.valueOf(status.toLowerCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid status. Valid: active, cancelled, completed");
            }
        } else {
            enumStatus = Reservation.Status.active; // 默认值
        }

        Page<Reservation> pageResult = reservationRepo.findUserReservations(userId, enumStatus, bookTitle, pageable);

        List<Map<String, Object>> content = pageResult.getContent().stream().map(r -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("username", r.getUser().getUsername());
            map.put("userId", r.getUser().getUserId());
            map.put("bookTitle", r.getBook().getTitle());
            map.put("bookId", r.getBook().getBookId());
            map.put("reservationId", r.getReservationId());
            map.put("reservedAt", r.getReservedAt());
            map.put("status", r.getStatus().name());
            return map;
        }).toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", content);
        result.put("currentPage", pageResult.getNumber());
        result.put("totalPages", pageResult.getTotalPages());
        result.put("totalElements", pageResult.getTotalElements());
        result.put("pageSize", pageResult.getSize());
        result.put("hasNext", pageResult.hasNext());
        result.put("hasPrevious", pageResult.hasPrevious());

        return result;
    }
}
