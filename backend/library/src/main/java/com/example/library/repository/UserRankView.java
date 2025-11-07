package com.example.library.repository;

import java.time.LocalDateTime;

public interface UserRankView {
    String getUsername();
    Integer getMyPoints();
    Integer getMyRank();
    LocalDateTime getPointsUpdatedAt();
}