package com.campus.lowcarbon.service.impl;

import com.campus.lowcarbon.dao.CategoryDao;
import com.campus.lowcarbon.dao.FlowRecordDao;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.dao.OperationLogDao;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.db.DatabaseManager;
import com.campus.lowcarbon.db.SchemaInitializer;
import com.campus.lowcarbon.db.TransactionTemplate;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.exception.ValidationException;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.entity.FlowRecord;
import com.campus.lowcarbon.model.entity.Item;
import com.campus.lowcarbon.model.entity.OperationLog;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.model.enums.CategoryStatus;
import com.campus.lowcarbon.model.enums.FlowStatus;
import com.campus.lowcarbon.model.enums.ItemStatus;
import com.campus.lowcarbon.model.enums.UserStatus;
import com.campus.lowcarbon.pattern.DataChangeBus;
import com.campus.lowcarbon.service.AdminService;
import com.campus.lowcarbon.util.LogUtil;
import com.campus.lowcarbon.util.Validator;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public class AdminServiceImpl extends AbstractService implements AdminService {

    private final UserDao userDao;
    private final ItemDao itemDao;
    private final CategoryDao categoryDao;
    private final FlowRecordDao flowRecordDao;
    private final TransactionTemplate transactionTemplate;
    private final DatabaseManager databaseManager;

    public AdminServiceImpl(UserDao userDao, ItemDao itemDao, CategoryDao categoryDao,
                            FlowRecordDao flowRecordDao, TransactionTemplate transactionTemplate,
                            OperationLogDao operationLogDao, DatabaseManager databaseManager) {
        super(operationLogDao);
        this.userDao = userDao;
        this.itemDao = itemDao;
        this.categoryDao = categoryDao;
        this.flowRecordDao = flowRecordDao;
        this.transactionTemplate = transactionTemplate;
        this.databaseManager = databaseManager;
    }

    @Override
    public List<User> searchUsers(String keyword, UserStatus status, long adminId) {
        requireAdmin(adminId);
        return userDao.search(keyword, status);
    }

    @Override
    public void setUserStatus(long targetUserId, UserStatus status, long adminId) {
        try {
            requireAdmin(adminId);
            User target = userDao.findById(targetUserId)
                    .orElseThrow(() -> new BusinessException("用户不存在"));
            if (targetUserId == adminId) {
                throw new BusinessException("不能修改自己的账号状态");
            }
            if (target.isAdmin()) {
                throw new BusinessException("不能禁用管理员账号");
            }
            if (target.getStatus() == status) {
                return;
            }
            userDao.updateStatus(targetUserId, status);
            audit(adminId, status == UserStatus.DISABLED ? "ADMIN_USER_DISABLE" : "ADMIN_USER_ENABLE",
                    "USER", targetUserId, "目标用户：" + target.getUsername(), true);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.USER);
        } catch (AppException e) {
            audit(adminId, status == UserStatus.DISABLED ? "ADMIN_USER_DISABLE" : "ADMIN_USER_ENABLE",
                    "USER", targetUserId, "失败：" + e.getMessage(), false);
            throw e;
        }
    }

    @Override
    public List<Item> listAllItems(String keyword, ItemStatus status, long adminId) {
        requireAdmin(adminId);
        return itemDao.listAll(keyword, status);
    }

    @Override
    public List<Item> listUserItems(long userId, long adminId) {
        requireAdmin(adminId);
        return itemDao.listByOwner(userId, null);
    }

    @Override
    public void violateOffShelf(long itemId, String reason, long adminId) {
        try {
            requireAdmin(adminId);
            if (reason == null || reason.isBlank()) {
                throw new ValidationException("请填写违规下架原因");
            }
            String finalReason = reason.trim();
            if (finalReason.length() > 200) {
                throw new ValidationException("下架原因不能超过 200 个字");
            }
            transactionTemplate.execute(() -> {
                Item item = itemDao.findById(itemId)
                        .orElseThrow(() -> new BusinessException("物品不存在"));
                if (item.getStatus() == ItemStatus.VIOLATED) {
                    throw new BusinessException("该物品已经是违规下架状态");
                }
                if (item.getStatus() == ItemStatus.COMPLETED) {
                    throw new BusinessException("已完成的物品不能违规下架");
                }
                for (FlowRecord flow : flowRecordDao.listActiveByItem(itemId)) {
                    flowRecordDao.updateStatus(flow.getId(), FlowStatus.CANCELLED,
                            "物品被管理员违规下架", null, null);
                }
                itemDao.updateStatus(itemId, ItemStatus.VIOLATED, finalReason);
                audit(adminId, "ADMIN_ITEM_VIOLATE", "ITEM", itemId,
                        "物品：" + item.getTitle() + "，原因：" + finalReason, true);
            });
        } catch (AppException e) {
            audit(adminId, "ADMIN_ITEM_VIOLATE", "ITEM", itemId,
                    "违规下架失败：" + e.getMessage(), false);
            throw e;
        }
        DataChangeBus.getInstance().publish(DataChangeBus.Topic.ITEM);
        DataChangeBus.getInstance().publish(DataChangeBus.Topic.FLOW);
    }

    @Override
    public List<Category> listAllCategories(long adminId) {
        requireAdmin(adminId);
        return categoryDao.findAll(false);
    }

    @Override
    public void addCategory(Category category, long adminId) {
        try {
            requireAdmin(adminId);
            Validator.validateCategoryName(category.getName());
            Validator.validateCo2Factor(category.getCo2Factor());
            String name = category.getName().trim();
            if (categoryDao.findByName(name).isPresent()) {
                throw new ValidationException("类别名称已存在");
            }
            category.setName(name);
            category.setStatus(category.getStatus() == null ? CategoryStatus.ACTIVE : category.getStatus());
            long id = categoryDao.insert(category);
            category.setId(id);
            audit(adminId, "ADMIN_CATEGORY_ADD", "CATEGORY", id, "新增类别：" + name, true);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.CATEGORY);
        } catch (AppException e) {
            Long targetId = category != null && category.getId() > 0 ? category.getId() : null;
            audit(adminId, "ADMIN_CATEGORY_ADD", "CATEGORY", targetId,
                    "新增类别失败：" + e.getMessage(), false);
            throw e;
        }
    }

    @Override
    public void updateCategory(Category category, long adminId) {
        try {
            requireAdmin(adminId);
            Validator.validateCategoryName(category.getName());
            Validator.validateCo2Factor(category.getCo2Factor());
            Category existing = categoryDao.findById(category.getId())
                    .orElseThrow(() -> new BusinessException("类别不存在"));
            String name = category.getName().trim();
            categoryDao.findByName(name).ifPresent(found -> {
                if (found.getId() != category.getId()) {
                    throw new ValidationException("类别名称已存在");
                }
            });
            category.setName(name);
            if (category.getStatus() == null) {
                category.setStatus(existing.getStatus());
            }
            categoryDao.update(category);
            audit(adminId, "ADMIN_CATEGORY_UPDATE", "CATEGORY", category.getId(),
                    "修改类别：" + name, true);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.CATEGORY);
        } catch (AppException e) {
            Long targetId = category != null && category.getId() > 0 ? category.getId() : null;
            audit(adminId, "ADMIN_CATEGORY_UPDATE", "CATEGORY", targetId,
                    "修改类别失败：" + e.getMessage(), false);
            throw e;
        }
    }

    @Override
    public void deleteCategory(long categoryId, long adminId) {
        try {
            requireAdmin(adminId);
            Category existing = categoryDao.findById(categoryId)
                    .orElseThrow(() -> new BusinessException("类别不存在"));
            if (categoryDao.isReferenced(categoryId)) {
                throw new BusinessException("该类别已被物品引用，不能删除");
            }
            categoryDao.delete(categoryId);
            audit(adminId, "ADMIN_CATEGORY_DELETE", "CATEGORY", categoryId,
                    "删除类别：" + existing.getName(), true);
            DataChangeBus.getInstance().publish(DataChangeBus.Topic.CATEGORY);
        } catch (AppException e) {
            audit(adminId, "ADMIN_CATEGORY_DELETE", "CATEGORY", categoryId,
                    "删除类别失败：" + e.getMessage(), false);
            throw e;
        }
    }

    @Override
    public List<OperationLog> searchLogs(String keyword, String username, LocalDate from,
                                         LocalDate to, int limit, long adminId) {
        requireAdmin(adminId);
        if (from != null && to != null && from.isAfter(to)) {
            throw new ValidationException("开始日期不能晚于结束日期");
        }
        return operationLogDao.search(keyword, username, from, to,
                Math.max(1, Math.min(limit, 1000)));
    }

    @Override
    public void backupDatabase(Path target, long adminId) {
        Path temp = null;
        try {
            requireAdmin(adminId);
            Path targetFile = target.toAbsolutePath().normalize();
            Path dbFile = databaseManager.getDbPath().toAbsolutePath().normalize();
            if (targetFile.equals(dbFile)) {
                throw new ValidationException("备份文件不能是当前数据库文件");
            }
            Path parent = targetFile.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            temp = targetFile.resolveSibling(targetFile.getFileName() + "."
                    + UUID.randomUUID() + ".tmp");
            Files.deleteIfExists(temp);
            databaseManager.vacuumInto(temp);
            Files.move(temp, targetFile, StandardCopyOption.REPLACE_EXISTING);
            temp = null;
            audit(adminId, "ADMIN_DB_BACKUP", "DATABASE", null,
                    "备份到：" + targetFile, true);
        } catch (IOException e) {
            audit(adminId, "ADMIN_DB_BACKUP", "DATABASE", null,
                    "备份失败：" + e.getMessage(), false);
            throw new AppException("备份数据库失败：" + e.getMessage(), e);
        } catch (AppException e) {
            audit(adminId, "ADMIN_DB_BACKUP", "DATABASE", null,
                    "备份失败：" + e.getMessage(), false);
            throw e;
        } finally {
            deleteQuietly(temp);
        }
    }

    @Override
    public void restoreDatabase(Path source, long adminId) {
        Path temp = null;
        Path safety = null;
        boolean keepSafety = false;
        try {
            requireAdmin(adminId);
            Path sourceFile = source.toAbsolutePath().normalize();
            if (!Files.isRegularFile(sourceFile)) {
                throw new ValidationException("备份文件不存在：" + sourceFile);
            }
            Path dbFile = databaseManager.getDbPath().toAbsolutePath().normalize();
            if (sourceFile.equals(dbFile)) {
                throw new ValidationException("不能从当前数据库文件恢复");
            }
            Path parent = dbFile.getParent();
            if (parent == null) {
                throw new AppException("无法确定数据库所在目录：" + dbFile, null);
            }
            Files.createDirectories(parent);
            temp = Files.createTempFile(parent, dbFile.getFileName() + ".restore-", ".tmp");
            Files.copy(sourceFile, temp, StandardCopyOption.REPLACE_EXISTING);
            databaseManager.verifyLegacyDatabaseFile(temp);
            SchemaInitializer.upgrade(temp);
            databaseManager.verifyDatabaseFile(temp);
            deleteSidecars(temp);
            safety = Files.createTempFile(parent, dbFile.getFileName() + ".restore-old-", ".tmp");
            if (Files.exists(dbFile)) {
                databaseManager.checkpoint();
                Files.copy(dbFile, safety, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.deleteIfExists(safety);
                safety = null;
            }
            deleteSidecars(dbFile);
            keepSafety = true;
            try {
                Files.move(temp, dbFile, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException moveError) {
                if (safety != null) {
                    restoreOldDatabase(dbFile, safety, moveError);
                    safety = null;
                    keepSafety = false;
                }
                throw moveError;
            }
            temp = null;
            try {
                databaseManager.verifyDatabaseFile(dbFile);
            } catch (RuntimeException verifyError) {
                if (safety != null) {
                    restoreOldDatabase(dbFile, safety, verifyError);
                    safety = null;
                    keepSafety = false;
                }
                throw verifyError;
            }
            deleteQuietly(safety);
            safety = null;
            keepSafety = false;
            audit(adminId, "ADMIN_DB_RESTORE", "DATABASE", null,
                    "从备份恢复：" + sourceFile, true);
        } catch (IOException e) {
            audit(adminId, "ADMIN_DB_RESTORE", "DATABASE", null,
                    "恢复失败：" + e.getMessage(), false);
            throw new AppException("恢复数据库失败：" + e.getMessage(), e);
        } catch (AppException e) {
            audit(adminId, "ADMIN_DB_RESTORE", "DATABASE", null,
                    "恢复失败：" + e.getMessage(), false);
            throw e;
        } finally {
            deleteQuietly(temp);
            if (!keepSafety) {
                deleteQuietly(safety);
            }
        }
    }

    private void restoreOldDatabase(Path dbFile, Path safety, Throwable cause) {
        try {
            deleteSidecars(dbFile);
            Files.move(safety, dbFile, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new AppException("恢复数据库失败，旧库副本保留在 " + safety
                    + "，请手动恢复：" + e.getMessage(), cause);
        }
    }

    private void deleteSidecars(Path dbFile) throws IOException {
        deleteSidecar(dbFile, "-wal");
        deleteSidecar(dbFile, "-shm");
        deleteSidecar(dbFile, "-journal");
    }

    private void deleteSidecar(Path dbFile, String suffix) throws IOException {
        Files.deleteIfExists(dbFile.resolveSibling(dbFile.getFileName() + suffix));
    }

    private void deleteQuietly(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException e) {
            LogUtil.error("删除临时数据库文件失败：" + file, e);
        }
    }

    private void requireAdmin(long adminId) {
        User admin = userDao.findById(adminId)
                .orElseThrow(() -> new BusinessException("操作账号不存在"));
        if (!admin.isAdmin()) {
            throw new BusinessException("无管理员权限");
        }
    }
}
