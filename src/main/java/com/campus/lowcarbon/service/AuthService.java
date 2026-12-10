package com.campus.lowcarbon.service;

import com.campus.lowcarbon.model.entity.User;

public interface AuthService {

    User login(String username, String password);

    User register(String username, String password, String confirmPassword);

    void changePassword(long userId, String oldPassword, String newPassword);
}
