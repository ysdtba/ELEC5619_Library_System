package com.example.library.service;

public interface EmailService {
    void send(String to, String subject, String text);
}