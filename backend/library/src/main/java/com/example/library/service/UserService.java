package com.example.library.service;

import com.example.library.model.User;
import com.example.library.repository.UserRankView;
import org.springframework.data.domain.Page;

import java.util.Map;
import java.util.Optional;

public interface UserService {
    // register user: input
    User register(String username, String rawPassword, String email);
    // look up user by email, return Optional<User>, (user or empty)
    Optional<User> findByEmail(String email);

    Map<String, Object> getUserInfoById(Long userId); // 根据 ID 查询
    User updateUserStatus(Long userId, User.Status status);// 修改状态
    Page<Map<String, Object>> getActiveRanking(int page, int size, String filter);

    UserRankView getUserRank(String username);

    Map<String, Object> getAllUsers(String username, String status, int page, int size);
}