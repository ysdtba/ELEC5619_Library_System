package com.example.library.service;

import org.springframework.data.domain.Page;

import java.util.Map;

public interface ReservationService {
    public Map<String, Object> createReservation(Long userId, Long bookId);

    Page<Map<String, Object>> getReservations(int page, int size, String username, String bookTitle);

    Map<String, Object> updateReservationStatus(Long reservationId, String newStatus);

    Map<String, Object> getUserReservations(Long userId, String bookTitle, String status, int page, int size);
}
