package com.example.library.service.impl;

import com.example.library.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.from:noreply@example.com}")
    private String from;

    @Override
    public void send(String to, String subject, String text) {
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(from);
            msg.setTo(to);
            msg.setSubject(subject);
            msg.setText(text);

            mailSender.send(msg);

            System.out.println("Email sent successfully to " + to + " [" + subject + "]");
        } catch (Exception e) {
            // Log the error but don’t crash the system
            System.err.println(" Failed to send email to " + to + ": " + e.getMessage());
        }
    }
}
