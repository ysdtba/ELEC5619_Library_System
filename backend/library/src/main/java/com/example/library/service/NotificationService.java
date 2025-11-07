package com.example.library.service;

import com.example.library.model.Book;
import com.example.library.model.Notification;
import com.example.library.model.User;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationService {
    List<Notification> listMine(String currentUserEmail, boolean unreadOnly);
    void markRead(Long notificationId, String currentUserEmail);
    int markAllRead(String currentUserEmail);

    void sendWaitlistNotify(User user, Book book, LocalDateTime expireTime);
    void sendHoldExpiredPenalty(User user, Book book, int penaltyPoints);
}