package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.UserStatus;

import java.util.List;
import java.util.Optional;

public interface UserDao {

    Optional<User> findById(long id);

    Optional<User> findByUsername(String username);

    long insert(User user);

    void updatePassword(long userId, String passwordHash, String salt);

    void updateCredit(long userId, int creditScore);

    void updateStatus(long userId, UserStatus status);

    List<User> search(String keyword, UserStatus status);

    long countAll();
}
