package com.example.library.service.impl;

import com.example.library.model.Book;
import com.example.library.model.Notification;
import com.example.library.model.User;
import com.example.library.repository.NotificationRepository;
import com.example.library.repository.UserRepository;
import com.example.library.service.EmailService;
import com.example.library.service.NotificationService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepo;
    private final UserRepository userRepo;
    private final EmailService emailService;

    @Override
    @Transactional(readOnly = true)
    public List<Notification> listMine(String currentUserEmail, boolean unreadOnly) {
        User me = userRepo.findByEmail(currentUserEmail)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        var list = notificationRepo.findByUserOrderByCreatedAtDesc(me);
        if (!unreadOnly) return list;
        return list.stream()
                .filter(n -> !Boolean.TRUE.equals(n.getIsRead()))
                .toList();
    }

    @Override
    @Transactional
    public void markRead(Long notificationId, String currentUserEmail) {
        User me = userRepo.findByEmail(currentUserEmail)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        Notification n = notificationRepo.findById(notificationId)
                .orElseThrow(() -> new EntityNotFoundException("Notification not found"));

        if (!n.getUser().getUserId().equals(me.getUserId())) {
            throw new EntityNotFoundException("Notification not found");
        }

        if (!Boolean.TRUE.equals(n.getIsRead())) {
            n.setIsRead(true);
            notificationRepo.save(n);
        }
    }

    @Override
    @Transactional
    public int markAllRead(String currentUserEmail) {
        User me = userRepo.findByEmail(currentUserEmail)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));

        var list = notificationRepo.findByUserOrderByCreatedAtDesc(me);
        int changed = 0;
        for (var n : list) {
            if (!Boolean.TRUE.equals(n.getIsRead())) {
                n.setIsRead(true);
                changed++;
            }
        }
        if (changed > 0) notificationRepo.saveAll(list);
        return changed;
    }

    @Override
    @Transactional
    public void sendWaitlistNotify(User user, Book book, LocalDateTime expireTime) {
        String subject = "Your reserved book is ready";
        String body = "Book '" + book.getTitle() + "' is reserved for you until " + expireTime + ".";

        Notification saved = notificationRepo.save(
                Notification.builder()
                        .user(user)
                        .subject(subject)
                        .message(body)
                        .type("WAITLIST_NOTIFY")
                        .isRead(false)
                        .build()
        );

        try {
            emailService.send(user.getEmail(), subject, body);
            saved.setEmailSent(true);
            notificationRepo.save(saved);
        } catch (Exception e) {
        }
    }

    @Override
    @Transactional
    public void sendHoldExpiredPenalty(User user, Book book, int penaltyPoints) {
        String subject = "Reservation expired";
        String body = "Your reservation for '" + book.getTitle() + "' expired. "
                + penaltyPoints + " points were deducted.";

        Notification saved = notificationRepo.save(
                Notification.builder()
                        .user(user)
                        .subject(subject)
                        .message(body)
                        .type("WAITLIST_EXPIRED")
                        .isRead(false)
                        .build()
        );

        try {
            emailService.send(user.getEmail(), subject, body);
            saved.setEmailSent(true);
            notificationRepo.save(saved);
        } catch (Exception e) {
        }
    }


}
