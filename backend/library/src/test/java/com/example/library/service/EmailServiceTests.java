package com.example.library.service;

import com.example.library.service.impl.EmailServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailServiceTests{

    private JavaMailSender mailSender;
    private EmailServiceImpl emailService;

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        emailService = new EmailServiceImpl(mailSender);

    }

    @Test
    void testSendSuccess() {
        // when
        emailService.send("to@example.com", "Subject", "Hello World");

        // then
        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, times(1)).send(captor.capture());

        SimpleMailMessage sentMsg = captor.getValue();
        assertEquals("to@example.com", sentMsg.getTo()[0]);
        assertEquals("Subject", sentMsg.getSubject());
        assertEquals("Hello World", sentMsg.getText());
    }

    @Test
    void testSendFailure() {
        doThrow(new RuntimeException("SMTP error"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        // should not throw exception
        assertDoesNotThrow(() ->
                emailService.send("fail@example.com", "Error Test", "body")
        );

        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }
}
