package com.example.library.service;

import com.example.library.model.WaitingList;

import java.util.List;
import java.util.Map;

public interface WaitingListService {

    /** User reservation: Create a waiting record (no placeholder/notification) */
    WaitingList createWaiting(Long bookId, Long userId);

    /** User: View all queued records (in reverse chronological order by join time) */
    List<WaitingList> listMine(Long userId);

    /** Administrator: View a book's waiting queue (sorted in ascending order by join time) */
    List<WaitingList> listByBookWaiting(Long bookId);

    /** Administrator: View all waiting records (sorted in ascending order by join time) */
    List<WaitingList> listAllWaiting();

    Map<String, Object> getGroupedWaitlist();

    List<Map<String, Object>> getUserRanks(Long userId);
}
