package com.example.library.scheduler;

import com.example.library.model.Book;
import com.example.library.model.WaitingList;
import com.example.library.repository.BookRepository;
import com.example.library.repository.UserRepository;
import com.example.library.repository.WaitingListRepository;
import com.example.library.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Component
public class WaitlistScheduler {

    private static final Logger log = LoggerFactory.getLogger(WaitlistScheduler.class);

    private final WaitingListRepository waitingRepo;
    private final BookRepository bookRepo;
    private final UserRepository userRepo;
    private final NotificationService notificationService;

    @Value("${library.waitlist.hold-minutes:5}")
    private int waitlistHoldMinutes;

    public WaitlistScheduler(WaitingListRepository waitingRepo,
                             BookRepository bookRepo,
                             UserRepository userRepo,
                             NotificationService notificationService) {
        this.waitingRepo = waitingRepo;
        this.bookRepo = bookRepo;
        this.userRepo = userRepo;
        this.notificationService = notificationService;
    }

    // Runs at a configurable fixed rate; default 6 hours
    @Scheduled(fixedRateString = "${library.waitlist.scan-interval-ms:180000}")
    @Transactional
    public void expireHoldsAndCascade() {
        LocalDateTime now = LocalDateTime.now();

        List<WaitingList> expired = waitingRepo.findByStatusAndExpireTimeBefore(WaitingList.Status.notified, now);
        if (!expired.isEmpty()) {
            log.info("WaitlistScheduler: expiring {} holds at {}", expired.size(), now);
        }

        for (WaitingList wl : expired) {
            Book book = wl.getBook();

            // 1) Expire this hold
            wl.setStatus(WaitingList.Status.expired);
            waitingRepo.save(wl);

            // 2) Deduct -10 points from the user who missed the window (also updates pointsUpdatedAt)
            var user = wl.getUser();
            user.addActivityScore(-10);
            userRepo.save(user);

            // 3) Notify user about penalty (DB + email via service)
            notificationService.sendHoldExpiredPenalty(user, book, 10);

            // 4) Release the reserved copy back to pool
            int avail = book.getCopiesAvailable() == null ? 0 : book.getCopiesAvailable();
            book.setCopiesAvailable(avail + 1);
            bookRepo.save(book);

            // 5) While there are free copies, allocate to next waiters
            int notifiedCount = 0;
            while ((book.getCopiesAvailable() == null ? 0 : book.getCopiesAvailable()) > 0) {
                var nextOpt = waitingRepo.findFirstByBookAndStatusOrderByJoinedAtAsc(book, WaitingList.Status.waiting);
                if (nextOpt.isEmpty()) break;

                WaitingList next = nextOpt.get();

                // reserve for next (soft hold)
                book.setCopiesAvailable(Math.max(0, (book.getCopiesAvailable() == null ? 0 : book.getCopiesAvailable()) - 1));
                bookRepo.save(book);

                LocalDateTime notifyTime = LocalDateTime.now();
                next.setStatus(WaitingList.Status.notified);
                next.setNotifyTime(notifyTime);
                next.setExpireTime(notifyTime.plusMinutes(waitlistHoldMinutes));
                waitingRepo.save(next);

                // Use service helper for notify message (DB + email)
                notificationService.sendWaitlistNotify(next.getUser(), book, next.getExpireTime());

                notifiedCount++;
            }

            if (notifiedCount > 0) {
                log.info("WaitlistScheduler: notified {} next-in-line users for bookId={}", notifiedCount, book.getBookId());
            }
        }
    }
}
