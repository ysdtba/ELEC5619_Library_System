package com.example.library.controller;

import com.example.library.model.Notification;
import com.example.library.repository.NotificationRepository;
import com.example.library.service.EmailService;
import com.example.library.service.NotificationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService svc;
    private final NotificationRepository notificationRepo;
    private final EmailService emailService;


    public NotificationController(NotificationService svc,
                                  NotificationRepository notificationRepo,
                                  EmailService emailService) {
        this.svc = svc;
        this.notificationRepo = notificationRepo;
        this.emailService = emailService;
    }

    /** GET /api/notifications?unreadOnly=true */
    @GetMapping
    public ResponseEntity<?> myNotifications(
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            Authentication auth
    ) {
        if (auth == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        List<Notification> list = svc.listMine(auth.getName(), unreadOnly);
        return ResponseEntity.ok(list);
    }

    /** PATCH /api/notifications/{id}/read — mark single notification as read */
    @PatchMapping("/{id}/read")
    public ResponseEntity<?> markRead(@PathVariable Long id, Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        svc.markRead(id, auth.getName());
        return ResponseEntity.ok(Map.of(
                "notificationId", id,
                "status", "read",
                "message", "Notification marked as read"
        ));
    }

    /** PATCH /api/notifications/read-all — mark all as read for this user */
    @PatchMapping("/read-all")
    public ResponseEntity<?> markAll(Authentication auth) {
        if (auth == null) return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        int changed = svc.markAllRead(auth.getName());
        return ResponseEntity.ok(Map.of(
                "updated", changed,
                "message", "All notifications marked as read"
        ));
    }

    @GetMapping("/user")
    public ResponseEntity<List<Notification>> getUserNotifications(@RequestParam Long userId) {
        List<Notification> list = notificationRepo.findByUser_UserIdOrderByCreatedAtDesc(userId);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/send")
    public String testSend(@RequestParam String to) {
        emailService.send(to, "Test Email from Library System", "This is a test email via Gmail SMTP!");
        return "Mail sending triggered to: " + to;
    }
}
