package com.example.library.controller;

import com.example.library.service.ReservationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService reservationService;

    /**
     * POST /api/reservations
     * Body: { "userId": 1, "bookId": 2 }
     */
    @PostMapping("/createReservation")
    public ResponseEntity<?> createReservation(@RequestBody Map<String, Long> request) {
        Long userId = request.get("userId");
        Long bookId = request.get("bookId");

        Map<String, Object> result = reservationService.createReservation(userId, bookId);
        return ResponseEntity.ok(result);
    }

    @GetMapping
    public ResponseEntity<Page<Map<String, Object>>> getReservations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String bookTitle
    ) {
        Page<Map<String, Object>> result = reservationService.getReservations(page, size, username, bookTitle);
        return ResponseEntity.ok(result);
    }

    @PutMapping("/{reservationId}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long reservationId,
                                          @RequestBody Map<String, String> body) {
        String newStatus = body.get("status");
        Map<String, Object> result = reservationService.updateReservationStatus(reservationId, newStatus);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/getReservationsByUser")
    public ResponseEntity<Map<String, Object>> getUserReservations(
            @RequestParam Long userId,
            @RequestParam(required = false) String bookTitle,
            @RequestParam(required = false, defaultValue = "active") String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Map<String, Object> result = reservationService.getUserReservations(userId, bookTitle, status, page, size);
        return ResponseEntity.ok(result);
    }

}
