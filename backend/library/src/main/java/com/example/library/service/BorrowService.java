package com.example.library.service;

import com.example.library.model.BorrowRecord;
import com.example.library.model.WaitingList;

import java.util.List;
import java.util.Map;

public interface BorrowService {

    /** Create a borrow record for the given user and book. */
    BorrowRecord borrow(Long bookId, Long userId);

    /** Return the ACTIVE borrow for the given user and book. */
    BorrowRecord returnBook(Long bookId, Long userId);

    /** List ACTIVE borrows for a user. */
    List<BorrowRecord> listMyActive(Long userId);

    /** List ALL borrow records (any status) for a given user and book. */
    List<BorrowRecord> listByUserAndBook(Long userId, Long bookId);

    /** User cancels reservation/queue (waiting or notified) */
    void cancelReservation(Long bookId, Long userId);

    /** Administrator Approval/Rejection Pending Record (waiting) */
    WaitingList approveReservation(Long waitingId, boolean approve);

    Map<String, Object> getBorrowRecords(Long userId, String status, int page, int size);
}