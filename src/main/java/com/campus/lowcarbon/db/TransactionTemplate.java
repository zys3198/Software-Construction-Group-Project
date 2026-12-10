package com.campus.lowcarbon.db;

/**
 * 事务模板：业务层用它包裹需要原子提交的操作。
 */
public final class TransactionTemplate {

    private final DatabaseManager databaseManager;

    public TransactionTemplate(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public void execute(Runnable work) {
        databaseManager.runInTransaction(work);
    }

    public <T> T execute(java.util.function.Supplier<T> work) {
        return databaseManager.inTransaction(work);
    }
}
