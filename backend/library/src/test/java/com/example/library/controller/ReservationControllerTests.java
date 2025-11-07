package com.example.library.controller;

import com.example.library.service.ReservationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ReservationController}.
 * Pure Mockito tests, compatible with Spring Boot 3.5+.
 */
class ReservationControllerTests {

    private ReservationService reservationService;
    private ReservationController controller;

    @BeforeEach
    void setUp() {
        reservationService = mock(ReservationService.class);
        controller = new ReservationController(reservationService);
    }

    // ---------- 1) createReservation ----------
    @Test
    void testCreateReservation_Success() {
        Map<String, Long> request = Map.of("userId", 1L, "bookId", 2L);
        Map<String, Object> mockResult = Map.of(
                "reservationId", 10L,
                "status", "active",
                "message", "Reservation created successfully"
        );

        when(reservationService.createReservation(1L, 2L)).thenReturn(mockResult);

        ResponseEntity<?> response = controller.createReservation(request);

        assertEquals(200, response.getStatusCodeValue());
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertEquals(10L, body.get("reservationId"));
        assertEquals("active", body.get("status"));
        assertEquals("Reservation created successfully", body.get("message"));
        verify(reservationService).createReservation(1L, 2L);
    }

    // ---------- 2) getReservations ----------
    @Test
    void testGetReservations_Success() {
        Map<String, Object> record = Map.of(
                "reservationId", 5L,
                "user", "Alice",
                "bookTitle", "Effective Java"
        );
        Page<Map<String, Object>> page = new PageImpl<>(List.of(record));

        when(reservationService.getReservations(0, 10, "Alice", "Effective Java")).thenReturn(page);

        ResponseEntity<Page<Map<String, Object>>> response =
                controller.getReservations(0, 10, "Alice", "Effective Java");

        assertEquals(200, response.getStatusCodeValue());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().getTotalElements());
        assertEquals("Alice", response.getBody().getContent().get(0).get("user"));
        verify(reservationService).getReservations(0, 10, "Alice", "Effective Java");
    }

    // ---------- 3) updateStatus ----------
    @Test
    void testUpdateStatus_Success() {
        Long reservationId = 99L;
        Map<String, String> request = Map.of("status", "cancelled");
        Map<String, Object> mockResult = Map.of(
                "reservationId", reservationId,
                "status", "cancelled",
                "message", "Reservation updated successfully"
        );

        when(reservationService.updateReservationStatus(reservationId, "cancelled")).thenReturn(mockResult);

        ResponseEntity<?> response = controller.updateStatus(reservationId, request);

        assertEquals(200, response.getStatusCodeValue());
        Map<?, ?> body = (Map<?, ?>) response.getBody();
        assertEquals(99L, body.get("reservationId"));
        assertEquals("cancelled", body.get("status"));
        assertEquals("Reservation updated successfully", body.get("message"));
        verify(reservationService).updateReservationStatus(reservationId, "cancelled");
    }

    // ---------- 4) getUserReservations ----------
    @Test
    void testGetUserReservations_Success() {
        Map<String, Object> mockResult = Map.of(
                "total", 2,
                "records", List.of(Map.of("bookTitle", "Clean Code"))
        );

        when(reservationService.getUserReservations(1L, "Clean Code", "active", 0, 10))
                .thenReturn(mockResult);

        ResponseEntity<Map<String, Object>> response =
                controller.getUserReservations(1L, "Clean Code", "active", 0, 10);

        assertEquals(200, response.getStatusCodeValue());
        assertNotNull(response.getBody());
        assertEquals(2, response.getBody().get("total"));
        verify(reservationService).getUserReservations(1L, "Clean Code", "active", 0, 10);
    }
}
