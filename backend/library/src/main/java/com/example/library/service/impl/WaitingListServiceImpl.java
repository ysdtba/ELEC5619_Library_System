package com.example.library.service.impl;

import com.example.library.model.Book;
import com.example.library.model.Reservation;
import com.example.library.model.User;
import com.example.library.model.WaitingList;
import com.example.library.repository.BookRepository;
import com.example.library.repository.ReservationRepository;
import com.example.library.repository.UserRepository;
import com.example.library.repository.WaitingListRepository;
import com.example.library.service.WaitingListService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class WaitingListServiceImpl implements WaitingListService {

    private final WaitingListRepository waitingRepo;
    private final BookRepository bookRepo;
    private final UserRepository userRepo;
    private final ReservationRepository reservationRepo;

    public WaitingListServiceImpl(WaitingListRepository waitingRepo,
                                  BookRepository bookRepo,
                                  UserRepository userRepo,
                                  ReservationRepository reservationRepo) {
        this.waitingRepo = waitingRepo;
        this.bookRepo = bookRepo;
        this.userRepo = userRepo;
        this.reservationRepo = reservationRepo;
    }

    @Override
    public WaitingList createWaiting(Long bookId, Long userId) {
        Book book = bookRepo.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found: " + bookId));
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        // prevent duplicate
        boolean already = waitingRepo.existsByBookAndUserAndStatus(book, user, WaitingList.Status.waiting);
        if (already) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already waiting for this book");
        }

        WaitingList w = WaitingList.builder()
                .book(book)
                .user(user)
                .status(WaitingList.Status.waiting)
                .build();

        Reservation r = Reservation.builder()
                .book(book).user(user)
                .status(Reservation.Status.pending)
                .build();
        reservationRepo.save(r);

        return waitingRepo.save(w);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WaitingList> listMine(Long userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        return waitingRepo.findByUserWithBookAndUserOrderByJoinedAtDesc(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WaitingList> listByBookWaiting(Long bookId) {
        Book book = bookRepo.findById(bookId)
                .orElseThrow(() -> new IllegalArgumentException("Book not found: " + bookId));
        return waitingRepo.findByBookAndStatusOrderByJoinedAtAsc(book, WaitingList.Status.waiting);
    }

    @Override
    @Transactional(readOnly = true)
    public List<WaitingList> listAllWaiting() {
        return waitingRepo.findByStatusOrderByJoinedAtAsc(WaitingList.Status.waiting);
    }

    @Transactional(readOnly = true)
    @Override
    public Map<String, Object> getGroupedWaitlist() {
        List<WaitingList> all = waitingRepo.findAllOrderedWithBookAndUser(
                List.of(WaitingList.Status.waiting, WaitingList.Status.notified)
        );

        Map<Long, List<Map<String, Object>>> grouped = new LinkedHashMap<>();

        for (WaitingList wl : all) {
            Long bookId = wl.getBook().getBookId();

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("bookId", bookId);
            row.put("bookTitle", wl.getBook().getTitle());
            row.put("userId", wl.getUser().getUserId());
            row.put("username", wl.getUser().getUsername());
            row.put("joinedAt", wl.getJoinedAt());
            row.put("expireTime", wl.getExpireTime());
            row.put("notifyTime", wl.getNotifyTime());
            row.put("status", wl.getStatus().name());

            grouped.computeIfAbsent(bookId, k -> new ArrayList<>()).add(row);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalBooks", grouped.size());
        result.put("groupedWaitlist", grouped);
        return result;
    }


    @Transactional(readOnly = true)
    @Override
    public List<Map<String, Object>> getUserRanks(Long userId) {
        List<Map<String, Object>> all = waitingRepo.findAllRanked();

        return all.stream()
                .filter(r -> ((Number) r.get("userId")).longValue() == userId)
                .map(r -> Map.of(
                        "bookId", r.get("bookId"),
                        "bookTitle", r.get("bookTitle"),
                        "rankPosition", r.get("rankPosition"),
                        "totalWaiters", r.get("totalWaiters"),
                        "joinedAt", r.get("joinedAt")
                ))
                .toList();
    }

}
