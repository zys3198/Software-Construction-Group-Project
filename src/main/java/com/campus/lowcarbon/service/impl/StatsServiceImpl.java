package com.campus.lowcarbon.service.impl;

import com.campus.lowcarbon.dao.CategoryDao;
import com.campus.lowcarbon.dao.FavoriteDao;
import com.campus.lowcarbon.dao.FlowRecordDao;
import com.campus.lowcarbon.dao.ItemDao;
import com.campus.lowcarbon.dao.UserDao;
import com.campus.lowcarbon.exception.AppException;
import com.campus.lowcarbon.exception.BusinessException;
import com.campus.lowcarbon.model.entity.Category;
import com.campus.lowcarbon.model.entity.StatsRow;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.service.StatsService;
import com.campus.lowcarbon.util.CsvExporter;
import com.campus.lowcarbon.util.DateUtil;
import com.campus.lowcarbon.util.LogUtil;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StatsServiceImpl implements StatsService {

    private final ItemDao itemDao;
    private final FlowRecordDao flowRecordDao;
    private final CategoryDao categoryDao;
    private final FavoriteDao favoriteDao;
    private final UserDao userDao;

    public StatsServiceImpl(ItemDao itemDao, FlowRecordDao flowRecordDao, CategoryDao categoryDao,
                            FavoriteDao favoriteDao, UserDao userDao) {
        this.itemDao = itemDao;
        this.flowRecordDao = flowRecordDao;
        this.categoryDao = categoryDao;
        this.favoriteDao = favoriteDao;
        this.userDao = userDao;
    }

    @Override
    public List<StatsRow> personal(long userId) {
        return build("个人统计", userId, userId, userId);
    }

    @Override
    public List<StatsRow> platform(long adminId) {
        requireAdmin(adminId);
        return build("全平台统计", null, null, null);
    }

    @Override
    public void exportCsv(List<StatsRow> rows, Path target) {
        if (rows == null || rows.isEmpty()) {
            throw new AppException("没有可导出的统计数据");
        }
        try {
            CsvExporter.exportStats(rows, target);
            LogUtil.info("统计报表导出成功：" + target);
        } catch (IOException e) {
            throw new AppException("导出 CSV 失败：" + e.getMessage(), e);
        }
    }

    private void requireAdmin(long adminId) {
        User admin = userDao.findById(adminId)
                .orElseThrow(() -> new BusinessException("操作账号不存在"));
        if (!admin.isAdmin()) {
            throw new BusinessException("无管理员权限");
        }
    }

    private List<StatsRow> build(String scope, Long ownerId, Long sellerId, Long favoriteUserId) {
        Map<String, long[]> counters = new LinkedHashMap<>();
        for (StatsRow row : itemDao.publishStatsByCategory(ownerId)) {
            long[] values = counters.computeIfAbsent(row.category(), key -> new long[4]);
            values[0] = row.publishCount();
        }
        for (StatsRow row : flowRecordDao.completedStatsByCategory(sellerId)) {
            long[] values = counters.computeIfAbsent(row.category(), key -> new long[4]);
            values[1] = row.completedCount();
            values[2] = row.sellCount();
            values[3] = row.exchangeCount();
        }
        Map<String, Double> factors = new LinkedHashMap<>();
        for (Category category : categoryDao.findAll(false)) {
            factors.put(category.getName(), category.getCo2Factor());
        }

        String generatedAt = DateUtil.nowText();
        List<StatsRow> rows = new ArrayList<>();
        long totalPublish = 0;
        long totalCompleted = 0;
        long totalSell = 0;
        long totalExchange = 0;
        double totalCo2 = 0;
        for (Map.Entry<String, long[]> entry : counters.entrySet()) {
            long[] values = entry.getValue();
            double factor = factors.getOrDefault(entry.getKey(), 0D);
            double co2 = values[1] * factor;
            rows.add(new StatsRow(scope, entry.getKey(), values[0], values[1], 0,
                    values[2], values[3], co2, generatedAt));
            totalPublish += values[0];
            totalCompleted += values[1];
            totalSell += values[2];
            totalExchange += values[3];
            totalCo2 += co2;
        }
        long totalFavorite = favoriteUserId == null ? 0 : favoriteDao.countByUser(favoriteUserId);
        rows.add(new StatsRow(scope, "合计", totalPublish, totalCompleted, totalFavorite,
                totalSell, totalExchange, totalCo2, generatedAt));
        return rows;
    }
}
