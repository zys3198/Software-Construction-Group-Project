package com.campus.lowcarbon.dao;

import com.campus.lowcarbon.dao.impl.JdbcCategoryDao;
import com.campus.lowcarbon.dao.impl.JdbcConfigDao;
import com.campus.lowcarbon.dao.impl.JdbcFavoriteDao;
import com.campus.lowcarbon.dao.impl.JdbcFlowRecordDao;
import com.campus.lowcarbon.dao.impl.JdbcItemDao;
import com.campus.lowcarbon.dao.impl.JdbcItemViewDao;
import com.campus.lowcarbon.dao.impl.JdbcOperationLogDao;
import com.campus.lowcarbon.dao.impl.JdbcReviewDao;
import com.campus.lowcarbon.dao.impl.JdbcUserDao;

/**
 * DAO 工厂：界面与业务层不直接 new 具体实现，便于替换与测试。
 */
public class DaoFactory {

    private final UserDao userDao = new JdbcUserDao();
    private final CategoryDao categoryDao = new JdbcCategoryDao();
    private final ItemDao itemDao = new JdbcItemDao();
    private final ItemViewDao itemViewDao = new JdbcItemViewDao();
    private final FavoriteDao favoriteDao = new JdbcFavoriteDao();
    private final FlowRecordDao flowRecordDao = new JdbcFlowRecordDao();
    private final ReviewDao reviewDao = new JdbcReviewDao();
    private final OperationLogDao operationLogDao = new JdbcOperationLogDao();
    private final ConfigDao configDao = new JdbcConfigDao();

    public UserDao userDao() {
        return userDao;
    }

    public CategoryDao categoryDao() {
        return categoryDao;
    }

    public ItemDao itemDao() {
        return itemDao;
    }

    public ItemViewDao itemViewDao() {
        return itemViewDao;
    }

    public FavoriteDao favoriteDao() {
        return favoriteDao;
    }

    public FlowRecordDao flowRecordDao() {
        return flowRecordDao;
    }

    public ReviewDao reviewDao() {
        return reviewDao;
    }

    public OperationLogDao operationLogDao() {
        return operationLogDao;
    }

    public ConfigDao configDao() {
        return configDao;
    }
}
