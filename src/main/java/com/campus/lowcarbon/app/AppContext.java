package com.campus.lowcarbon.app;

import com.campus.lowcarbon.config.ConfigManager;
import com.campus.lowcarbon.dao.DaoFactory;
import com.campus.lowcarbon.db.DatabaseManager;
import com.campus.lowcarbon.db.TransactionTemplate;
import com.campus.lowcarbon.model.entity.User;
import com.campus.lowcarbon.pattern.DefaultCreditStrategy;
import com.campus.lowcarbon.service.AdminService;
import com.campus.lowcarbon.service.AuthService;
import com.campus.lowcarbon.service.FlowService;
import com.campus.lowcarbon.service.ItemService;
import com.campus.lowcarbon.service.RecommendService;
import com.campus.lowcarbon.service.ReviewService;
import com.campus.lowcarbon.service.SearchService;
import com.campus.lowcarbon.service.StatsService;
import com.campus.lowcarbon.service.UserService;
import com.campus.lowcarbon.service.impl.AdminServiceImpl;
import com.campus.lowcarbon.service.impl.AuthServiceImpl;
import com.campus.lowcarbon.service.impl.FlowServiceImpl;
import com.campus.lowcarbon.service.impl.ItemServiceImpl;
import com.campus.lowcarbon.service.impl.RecommendServiceImpl;
import com.campus.lowcarbon.service.impl.ReviewServiceImpl;
import com.campus.lowcarbon.service.impl.SearchServiceImpl;
import com.campus.lowcarbon.service.impl.StatsServiceImpl;
import com.campus.lowcarbon.service.impl.UserServiceImpl;

/**
 * 应用装配根：集中创建 DAO、Service 与当前登录用户。
 */
public final class AppContext {

    private static AppContext instance;

    private final ConfigManager configManager;
    private final DatabaseManager databaseManager;
    private final DaoFactory daoFactory;
    private final AuthService authService;
    private final UserService userService;
    private final ItemService itemService;
    private final SearchService searchService;
    private final FlowService flowService;
    private final ReviewService reviewService;
    private final StatsService statsService;
    private final AdminService adminService;
    private final RecommendService recommendService;

    private User currentUser;

    private AppContext() {
        this.configManager = ConfigManager.getInstance();
        this.databaseManager = DatabaseManager.getInstance();
        this.daoFactory = new DaoFactory();
        TransactionTemplate transactionTemplate = new TransactionTemplate(databaseManager);
        this.authService = new AuthServiceImpl(daoFactory.userDao(), daoFactory.operationLogDao());
        this.userService = new UserServiceImpl(daoFactory.userDao(), daoFactory.reviewDao());
        this.itemService = new ItemServiceImpl(daoFactory.itemDao(), daoFactory.categoryDao(),
                daoFactory.operationLogDao());
        this.searchService = new SearchServiceImpl(daoFactory.itemDao(), daoFactory.itemViewDao(),
                daoFactory.favoriteDao(), daoFactory.categoryDao(), daoFactory.operationLogDao());
        this.flowService = new FlowServiceImpl(daoFactory.itemDao(), daoFactory.flowRecordDao(),
                transactionTemplate, daoFactory.operationLogDao());
        this.reviewService = new ReviewServiceImpl(daoFactory.flowRecordDao(),
                daoFactory.reviewDao(), daoFactory.userDao(), new DefaultCreditStrategy(),
                transactionTemplate, daoFactory.operationLogDao());
        this.statsService = new StatsServiceImpl(daoFactory.itemDao(), daoFactory.flowRecordDao(),
                daoFactory.categoryDao(), daoFactory.favoriteDao(), daoFactory.userDao());
        this.adminService = new AdminServiceImpl(daoFactory.userDao(), daoFactory.itemDao(),
                daoFactory.categoryDao(), daoFactory.flowRecordDao(), transactionTemplate,
                daoFactory.operationLogDao(), databaseManager);
        this.recommendService = new RecommendServiceImpl(daoFactory.favoriteDao(),
                daoFactory.flowRecordDao(), daoFactory.itemViewDao(), daoFactory.itemDao());
    }

    public static synchronized AppContext create() {
        if (instance == null) {
            instance = new AppContext();
        }
        return instance;
    }

    public static synchronized AppContext get() {
        if (instance == null) {
            throw new IllegalStateException("应用上下文尚未初始化");
        }
        return instance;
    }

    public ConfigManager getConfigManager() {
        return configManager;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public DaoFactory getDaoFactory() {
        return daoFactory;
    }

    public AuthService getAuthService() {
        return authService;
    }

    public UserService getUserService() {
        return userService;
    }

    public ItemService getItemService() {
        return itemService;
    }

    public SearchService getSearchService() {
        return searchService;
    }

    public FlowService getFlowService() {
        return flowService;
    }

    public ReviewService getReviewService() {
        return reviewService;
    }

    public StatsService getStatsService() {
        return statsService;
    }

    public AdminService getAdminService() {
        return adminService;
    }

    public RecommendService getRecommendService() {
        return recommendService;
    }

    public User getCurrentUser() {
        return currentUser;
    }

    public void setCurrentUser(User currentUser) {
        this.currentUser = currentUser;
    }

    public long currentUserId() {
        if (currentUser == null) {
            throw new IllegalStateException("当前没有登录用户");
        }
        return currentUser.getId();
    }

    public void refreshCurrentUser() {
        if (currentUser == null) {
            return;
        }
        userService.findById(currentUser.getId()).ifPresent(user -> currentUser = user);
    }
}
