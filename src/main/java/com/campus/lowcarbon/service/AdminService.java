package com.campus.lowcarbon.service;

import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.OperationLog;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.ItemStatus;
import com.campus.lowcarbon.model.enums.UserStatus;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

public interface AdminService {

    List<User> searchUsers(String keyword, UserStatus status, long adminId);

    void setUserStatus(long targetUserId, UserStatus status, long adminId);

    List<Item> listAllItems(String keyword, ItemStatus status, long adminId);

    List<Item> listUserItems(long userId, long adminId);

    void violateOffShelf(long itemId, String reason, long adminId);

    List<Category> listAllCategories(long adminId);

    void addCategory(Category category, long adminId);

    void updateCategory(Category category, long adminId);

    void deleteCategory(long categoryId, long adminId);

    List<OperationLog> searchLogs(String keyword, String username, LocalDate from, LocalDate to,
                                  int limit, long adminId);

    void backupDatabase(Path target, long adminId);

    void restoreDatabase(Path source, long adminId);
}
