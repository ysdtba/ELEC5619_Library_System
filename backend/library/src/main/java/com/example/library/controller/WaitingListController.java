package com.example.library.controller;

import com.example.library.model.User;
import com.example.library.model.WaitingList;
import com.example.library.service.BorrowService;
import com.example.library.repository.WaitingListRepository;
import com.example.library.repository.BookRepository;
import com.example.library.service.UserService;
import com.example.library.service.WaitingListService;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/waiting-list")
public class WaitingListController {

    private final BorrowService borrowService;
    private final UserService userService;
    private final WaitingListRepository waitingRepo;
    private final BookRepository bookRepo;
    private final WaitingListService waitingListService;

    public WaitingListController(BorrowService borrowService,
                                 UserService userService,
                                 WaitingListRepository waitingRepo,
                                 BookRepository bookRepo, WaitingListService waitingListService) {
        this.borrowService = borrowService;
        this.userService = userService;
        this.waitingRepo = waitingRepo;
        this.bookRepo = bookRepo;
        this.waitingListService = waitingListService;
    }

    /** User cancels their reservation/waitlist (waiting or notified) for a book */
    @DeleteMapping("/{bookId}")
    public ResponseEntity<?> cancelMyReservation(@PathVariable Long bookId, Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body("Unauthorized");

        User me = userService.findByEmail(principal.getName())
                .orElse(null);
        if (me == null) return ResponseEntity.status(404).body("User not found");

        borrowService.cancelReservation(bookId, me.getUserId());

        // Note: cancel does NOT change points (only expiry does). Still return current score for UI.
        return ResponseEntity.ok(Map.of(
                "message", "Reservation canceled successfully.",
                "bookId", bookId,
                "userId", me.getUserId(),
                "userActivityScore", me.getActivityScore()
        ));
    }

    /** Administrator: Approve/Reject a waiting record */
    @PutMapping("/{waitingId}/approval")
    public ResponseEntity<?> approveOrReject(@PathVariable Long waitingId,
                                             @RequestParam boolean approve,
                                             Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body("Unauthorized");

        User me = userService.findByEmail(principal.getName())
                .orElse(null);
        if (me == null) return ResponseEntity.status(404).body("User not found");
        if (!me.isLibrarian()) return ResponseEntity.status(403).body("Forbidden");

        WaitingList updated = borrowService.approveReservation(waitingId, approve);
        var body = Map.of(
                "message", approve ? "Reservation approved" : "Reservation rejected",
                "waitingId", updated.getWaitingId(),
                "status", updated.getStatus().name(),
                "book", Map.of(
                        "bookId", updated.getBook().getBookId(),
                        "title",  updated.getBook().getTitle()
                ),
                "user", Map.of(
                        "userId",   updated.getUser().getUserId(),
                        // 按你的User字段改：username / email / name 其一
                        "username", updated.getUser().getUsername()
                )
        );
        return ResponseEntity.ok(body);
    }

    /** Regular Users: View your current queue/appointment records */
    @GetMapping("/me")
    public ResponseEntity<?> getMyWaitingList(Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body("Unauthorized");

        User me = userService.findByEmail(principal.getName())
                .orElse(null);
        if (me == null) return ResponseEntity.status(404).body("User not found");

        //var myList = waitingRepo.findByUserOrderByJoinedAtDesc(me);
        var myList = waitingRepo.findByUserWithBookAndUserOrderByJoinedAtDesc(me);
        return ResponseEntity.ok(Map.of(
                "userId", me.getUserId(),
                "username", me.getUsername(),
                "activityScore", me.getActivityScore(),
                "count", myList.size(),
                "records", myList
        ));
    }

    /** Administrator: View the waiting queue for a specific book (optional parameter: bookId) */
    @GetMapping
    public ResponseEntity<?> listWaitingQueue(@RequestParam(required = false) Long bookId,
                                              Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body("Unauthorized");

        User me = userService.findByEmail(principal.getName())
                .orElse(null);
        if (me == null) return ResponseEntity.status(404).body("User not found");
        if (!me.isLibrarian()) return ResponseEntity.status(403).body("Forbidden");

        if (bookId == null) {
            var allWaiting = waitingRepo
                    .findByStatusWithBookAndUserOrderByJoinedAtAsc(WaitingList.Status.waiting);
            return ResponseEntity.ok(Map.of(
                    "total", allWaiting.size(),
                    "records", allWaiting
            ));
        } else {
            var book = bookRepo.findById(bookId).orElse(null);
            if (book == null) return ResponseEntity.status(404).body("Book not found");

            var queue = waitingRepo.findByBookIdAndStatusWithBookAndUserOrderByJoinedAtAsc(
                    bookId, WaitingList.Status.waiting);
            return ResponseEntity.ok(Map.of(
                    "bookId", bookId,
                    "title", book.getTitle(),
                    "queueSize", queue.size(),
                    "waitingList", queue
            ));
        }
    }

    /** Create a waiting list record */
    @PostMapping
    public ResponseEntity<?> create(@RequestParam Long bookId, Principal principal) {
        if (principal == null) return ResponseEntity.status(401).body("Unauthorized");
        User me = userService.findByEmail(principal.getName()).orElse(null);
        if (me == null) return ResponseEntity.status(404).body("User not found");

        WaitingList w = waitingListService.createWaiting(bookId, me.getUserId());
        return ResponseEntity.ok(Map.of(
                "message", "Added to waiting list successfully",
                "waitingId", w.getWaitingId(),
                "bookId", bookId,
                "userId", me.getUserId()
        ));
    }

    @GetMapping("/waitinglist/grouped")
    @Transactional(readOnly = true)
    public Map<String, Object> getWaitingListGrouped() {
        return waitingListService.getGroupedWaitlist();
    }

    @GetMapping("/getUserWaitingList")
    public ResponseEntity<List<Map<String, Object>>> getUserRanks(@RequestParam Long userId) {
        List<Map<String, Object>> result = waitingListService.getUserRanks(userId);
        return ResponseEntity.ok(result);
    }

}