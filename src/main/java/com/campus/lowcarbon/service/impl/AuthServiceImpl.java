package com.campus.lowcarbon.service.impl;

import com.campus.lowcarbon.config.ConfigManager;
import com.campus.lowcarbon.dao.OperationLogDao;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.exception.AuthException;
import com.campus.lowcarbon.exception.ValidationException;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.Role;
import com.campus.lowcarbon.model.enums.UserStatus;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.service.AuthService;
import com.campus.lowcarbon.util.DateUtil;
import com.campus.lowcarbon.util.LogUtil;
import com.campus.lowcarbon.util.PasswordUtil;
import com.campus.lowcarbon.util.Validator;

public class AuthServiceImpl extends AbstractService implements AuthService {

    private final UserDao userDao;

    public AuthServiceImpl(UserDao userDao, OperationLogDao operationLogDao) {
        super(operationLogDao);
        this.userDao = userDao;
    }

    @Override
    public User login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new AuthException("请输入用户名和密码");
        }
        User user = userDao.findByUsername(username.trim()).orElse(null);
        if (user == null) {
            audit(null, "LOGIN", "USER", null, "用户名不存在：" + username.trim(), false);
            throw new AuthException("用户名或密码错误");
        }
        if (user.getStatus() == UserStatus.DISABLED) {
            audit(user.getId(), "LOGIN", "USER", user.getId(), "账号已禁用", false);
            throw new AuthException("账号已被禁用，请联系管理员");
        }
        if (!PasswordUtil.matches(password, user.getSalt(), user.getPasswordHash())) {
            audit(user.getId(), "LOGIN", "USER", user.getId(), "密码错误", false);
            throw new AuthException("用户名或密码错误");
        }
        audit(user.getId(), "LOGIN", "USER", user.getId(), "登录成功", true);
        return user;
    }

    @Override
    public User register(String username, String password, String confirmPassword) {
        String name = username == null ? "" : username.trim();
        try {
            Validator.validateUsername(name);
            Validator.validatePassword(password);
            if (!password.equals(confirmPassword)) {
                throw new ValidationException("两次输入的密码不一致");
            }
            if (userDao.findByUsername(name).isPresent()) {
                throw new ValidationException("用户名已存在，请更换");
            }
            String salt = PasswordUtil.newSalt();
            User user = new User();
            user.setUsername(name);
            user.setSalt(salt);
            user.setPasswordHash(PasswordUtil.hash(salt, password));
            user.setRole(Role.USER);
            int defaultCredit = ConfigManager.getInstance().getInt("credit.default", 100);
            user.setCreditScore(Math.max(0, Math.min(100, defaultCredit)));
            user.setStatus(UserStatus.ACTIVE);
            user.setCreatedAt(DateUtil.parse(DateUtil.nowText()));
            long id = userDao.insert(user);
            user.setId(id);
            audit(id, "REGISTER", "USER", id, "注册成功：" + name, true);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.USER);
            return user;
        } catch (AppException e) {
            audit(null, "REGISTER", "USER", null, "注册失败：" + name + "；" + e.getMessage(), false);
            throw e;
        }
    }

    @Override
    public void changePassword(long userId, String oldPassword, String newPassword) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new AuthException("用户不存在"));
        if (!PasswordUtil.matches(oldPassword, user.getSalt(), user.getPasswordHash())) {
            audit(userId, "PASSWORD_CHANGE", "USER", userId, "旧密码错误", false);
            throw new AuthException("旧密码不正确");
        }
        Validator.validatePassword(newPassword);
        String salt = PasswordUtil.newSalt();
        userDao.updatePassword(userId, PasswordUtil.hash(salt, newPassword), salt);
        audit(userId, "PASSWORD_CHANGE", "USER", userId, "修改密码成功", true);
        DataChangeBus.getInstance().publish(DataChangeBus.Topic.USER);
        LogUtil.info("用户修改密码成功：" + user.getUsername());
    }
}
