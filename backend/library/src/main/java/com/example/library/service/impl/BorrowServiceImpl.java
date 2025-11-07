package com.example.library.service.impl;

import com.example.library.model.*;
import com.example.library.repository.*;
import com.example.library.service.BorrowService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.example.library.service.EmailService;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class BorrowServiceImpl implements BorrowService {

    private final BookRepository bookRepo;
    private final UserRepository userRepo;
    private final BorrowRecordRepository borrowRepo;
    private final WaitingListRepository waitingRepo;
    private final NotificationRepository notificationRepo;
    private final ReservationRepository reservationRepo;
    private final EmailService emailService;

    @Value("${library.borrow.days:14}")
    private int borrowDays;

    @Value("${library.waitlist.hold-minutes:5}")
    private int waitlistHoldMinutes;

    public BorrowServiceImpl(BookRepository bookRepo,
                             UserRepository userRepo,
                             BorrowRecordRepository borrowRepo,
                             WaitingListRepository waitingRepo,
                             NotificationRepository notificationRepo,
                             ReservationRepository reservationRepo,
                              EmailService emailService) {
        this.bookRepo = bookRepo;
        this.userRepo = userRepo;
        this.borrowRepo = borrowRepo;
        this.waitingRepo = waitingRepo;
        this.notificationRepo = notificationRepo;
        this.reservationRepo = reservationRepo;
        this.emailService = emailService;
    }

    /** Create a borrow record for (userId, bookId) */
    @Override
    @Transactional
    public BorrowRecord borrow(Long bookId, Long userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        if (user.getStatus() != User.Status.active) {
            throw new IllegalArgumentException("User status not allowed to borrow");
        }

        Book book = bookRepo.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book not found: " + bookId));

        // Check if user already has an active borrow
        borrowRepo.findByBookAndUserAndStatus(book, user, BorrowRecord.Status.borrowed)
                .ifPresent(br -> {
                    throw new IllegalArgumentException("You already borrowed this book");
                });

        var maybeHeld = waitingRepo.findByBookAndUserAndStatus(book, user, WaitingList.Status.notified);
        boolean honoringHold = maybeHeld
                .filter(w -> w.getExpireTime() != null && w.getExpireTime().isAfter(LocalDateTime.now()))
                .isPresent();

        // Check availability
        Integer avail = book.getCopiesAvailable();
        if (avail == null || avail <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No copies available — please reserve instead");
        }

        book.setCopiesAvailable(avail - 1);
        bookRepo.save(book);

        // If user had a notified hold, mark it as borrowed
        if (honoringHold) {
            WaitingList hold = maybeHeld.get();
            hold.setStatus(WaitingList.Status.borrowed);
            waitingRepo.save(hold);
        }

        // Create borrow record
        LocalDateTime now = LocalDateTime.now();

        BorrowRecord record = BorrowRecord.builder()
                .book(book)
                .user(user)
                .borrowDate(now)
                .status(BorrowRecord.Status.borrowed)
                .build();
        borrowRepo.save(record);

        // Complete any linked reservation
        reservationRepo.findTopByBookAndUserOrderByReservedAtDesc(book, user)
                .ifPresent(res -> {
                    if (res.getStatus() == Reservation.Status.pending || res.getStatus() == Reservation.Status.active) {
                        res.setStatus(Reservation.Status.completed);
                        reservationRepo.save(res);
                    }
                });

        return record;
    }


    /** List active borrows for a user */
    @Override
    @Transactional(readOnly = true)
    public List<BorrowRecord> listMyActive(Long userId) {
        return borrowRepo.findByUser_UserIdAndStatus(userId, BorrowRecord.Status.borrowed);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BorrowRecord> listByUserAndBook(Long userId, Long bookId) {
        return borrowRepo.findByUser_UserIdAndBook_BookIdOrderByBorrowDateDesc(userId, bookId);
    }

    /** Return a borrowed book */
    @Override
    @Transactional
    public BorrowRecord returnBook(Long bookId, Long userId) {
        Book book = bookRepo.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book not found: " + bookId));

        BorrowRecord record = borrowRepo.findFirstByUser_UserIdAndBook_BookIdAndStatus(
                        userId, bookId, BorrowRecord.Status.borrowed)
                .orElseThrow(() -> new IllegalArgumentException("No active borrow for this user and book"));

        if (record.getStatus() != BorrowRecord.Status.borrowed) {
            throw new IllegalArgumentException("Borrow already returned");
        }

        // Mark returned
        record.setStatus(BorrowRecord.Status.returned);
        record.setReturnDate(LocalDateTime.now());
        borrowRepo.save(record);

        // increment available copies
        int current = (book.getCopiesAvailable() == null ? 0 : book.getCopiesAvailable());
        book.setCopiesAvailable(current + 1);

        // notify the next waiting user
        waitingRepo.findFirstByBookAndStatusOrderByJoinedAtAsc(book, WaitingList.Status.waiting)
                .ifPresent(wait -> {
                    LocalDateTime now = LocalDateTime.now();
                    wait.setStatus(WaitingList.Status.notified);
                    wait.setNotifyTime(now);
                    wait.setExpireTime(now.plusMinutes(waitlistHoldMinutes));
                    waitingRepo.save(wait);

                    // Create a notification
                    Notification n = Notification.builder()
                            .user(wait.getUser())
                            .subject("Book Available: " + book.getTitle())
                            .message("Book '" + book.getTitle() + "' is reserved for you until " + wait.getExpireTime() + ".")
                            .type("WAITLIST_NOTIFY")
                            .isRead(false)
                            .emailSent(false)
                            .build();
                    notificationRepo.save(n);

                    // Try sending email notification
                    try {
                        emailService.send(
                                wait.getUser().getEmail(),
                                "Book Available: " + book.getTitle(),
                                "Hi " + wait.getUser().getUsername() + ",\n\n" +
                                        "The book '" + book.getTitle() + "' is now available for you.\n" +
                                        "Please borrow it before " + wait.getExpireTime() + ".\n\n" +
                                        "Library System"
                        );
                        n.setEmailSent(true);
                        notificationRepo.save(n);
                    } catch (Exception e) {
                        System.err.println("Failed to send email to " + wait.getUser().getEmail() + ": " + e.getMessage());
                    }
                });

        bookRepo.save(book);

        // Award return points
        User user = record.getUser();
        user.addActivityScore(10);
        userRepo.save(user);

        return record;
    }
    /** Cancel reservation */
    @Override
    @Transactional
    public void cancelReservation(Long bookId, Long userId) {
        Book book = bookRepo.findById(bookId)
                .orElseThrow(() -> new EntityNotFoundException("Book not found: " + bookId));
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));

        var waitingOpt = waitingRepo.findByBookAndUserAndStatus(book, user, WaitingList.Status.waiting);
        var notifiedOpt = waitingRepo.findByBookAndUserAndStatus(book, user, WaitingList.Status.notified);

        if (waitingOpt.isEmpty() && notifiedOpt.isEmpty()) {
            throw new IllegalArgumentException("No active reservation to cancel for this book");
        }

        reservationRepo.findTopByBookAndUserOrderByReservedAtDesc(book, user)
                .ifPresent(res -> {
                    if (res.getStatus() == Reservation.Status.pending || res.getStatus() == Reservation.Status.active) {
                        res.setStatus(Reservation.Status.cancelled);
                        reservationRepo.save(res);
                    }
                });

        if (waitingOpt.isPresent()) {
            WaitingList w = waitingOpt.get();
            w.setStatus(WaitingList.Status.canceled);
            waitingRepo.save(w);
        } else {
            // notified scenario
            WaitingList held = notifiedOpt.get();
            held.setStatus(WaitingList.Status.canceled);
            waitingRepo.save(held);

            // release a copy
            int current = (book.getCopiesAvailable() == null ? 0 : book.getCopiesAvailable());
            book.setCopiesAvailable(current + 1);

            // pass to next waiting user
            waitingRepo.findFirstByBookAndStatusOrderByJoinedAtAsc(book, WaitingList.Status.waiting)
                    .ifPresent(next -> {
                        LocalDateTime now = LocalDateTime.now();
                        next.setStatus(WaitingList.Status.notified);
                        next.setNotifyTime(now);
                        next.setExpireTime(now.plusMinutes(waitlistHoldMinutes));
                        waitingRepo.save(next);

                        Notification n = Notification.builder()
                                .user(next.getUser())
                                .message("Book '" + book.getTitle() + "' is reserved for you until " + next.getExpireTime() + ".")
                                .type("WAITLIST_NOTIFY")
                                .isRead(false)
                                .build();
                        notificationRepo.save(n);
                    });
        }

        bookRepo.save(book);
    }

    /** Librarian approval/rejection of waiting list entry */
    @Override
    @Transactional
    public WaitingList approveReservation(Long waitingId, boolean approve) {
        WaitingList record = waitingRepo.findById(waitingId)
                .orElseThrow(() -> new EntityNotFoundException("Waiting record not found: " + waitingId));

        if (record.getStatus() != WaitingList.Status.waiting) {
            throw new IllegalArgumentException("Only waiting entries can be approved/rejected");
        }

        Book book = record.getBook();
        User user = record.getUser();

        if (approve) {
            int avail = (book.getCopiesAvailable() == null ? 0 : book.getCopiesAvailable());
            if (avail <= 0) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "No copies available to approve");
            }

            // consume one copy
            book.setCopiesAvailable(avail - 1);
            bookRepo.save(book);

            LocalDateTime now = LocalDateTime.now();
            record.setStatus(WaitingList.Status.notified);
            record.setNotifyTime(now);
            record.setExpireTime(now.plusMinutes(waitlistHoldMinutes));
            waitingRepo.save(record);

            Notification n = Notification.builder()
                    .user(record.getUser())
                    .message("Your reservation for '" + book.getTitle() + "' has been approved. Hold until " + record.getExpireTime())
                    .type("ADMIN_APPROVAL")
                    .isRead(false)
                    .build();
            notificationRepo.save(n);

            reservationRepo.findTopByBookAndUserOrderByReservedAtDesc(book, user)
                    .ifPresentOrElse(res -> {
                        if (res.getStatus() == Reservation.Status.pending) {
                            res.setStatus(Reservation.Status.active);
                            reservationRepo.save(res);
                        }
                    }, () -> {
                        Reservation r = Reservation.builder()
                                .book(book).user(user)
                                .status(Reservation.Status.active)
                                .build();
                        reservationRepo.save(r);
                    });

        } else {
            record.setStatus(WaitingList.Status.canceled);
            waitingRepo.save(record);

            Notification n = Notification.builder()
                    .user(record.getUser())
                    .message("Your reservation for '" + book.getTitle() + "' has been rejected.")
                    .type("ADMIN_REJECT")
                    .isRead(false)
                    .build();
            notificationRepo.save(n);

            reservationRepo.findTopByBookAndUserOrderByReservedAtDesc(book, user)
                    .ifPresentOrElse(res -> {
                        if (res.getStatus() == Reservation.Status.pending || res.getStatus() == Reservation.Status.active) {
                            res.setStatus(Reservation.Status.cancelled);
                            reservationRepo.save(res);
                        }
                    }, () -> {
                        Reservation r = Reservation.builder()
                                .book(book).user(user)
                                .status(Reservation.Status.cancelled)
                                .build();
                        reservationRepo.save(r);
                    });
        }
        return record;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getBorrowRecords(Long userId, String status, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "borrowDate"));
        Page<BorrowRecord> recordsPage;

        if (status == null || status.isBlank()) {
            recordsPage = borrowRepo.findByUser_UserId(userId, pageable);
        } else {
            BorrowRecord.Status enumStatus;
            try {
                enumStatus = BorrowRecord.Status.valueOf(status.toLowerCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid status value. Use 'borrowed' or 'returned'.");
            }
            recordsPage = borrowRepo.findByUser_UserIdAndStatus(userId, enumStatus, pageable);
        }

        List<Map<String, Object>> records = recordsPage.getContent().stream().map(record -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("bookId", record.getBook().getBookId());
            map.put("bookTitle", record.getBook().getTitle());
            map.put("status", record.getStatus().name());
            map.put("borrowDate", record.getBorrowDate());
            map.put("returnDate", record.getReturnDate());
            return map;
        }).collect(Collectors.toList());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("content", records);
        result.put("currentPage", recordsPage.getNumber());
        result.put("totalPages", recordsPage.getTotalPages());
        result.put("totalElements", recordsPage.getTotalElements());
        result.put("pageSize", recordsPage.getSize());
        result.put("hasNext", recordsPage.hasNext());
        result.put("hasPrevious", recordsPage.hasPrevious());

        return result;
    }
}
