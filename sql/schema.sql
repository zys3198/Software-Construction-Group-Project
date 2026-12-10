-- =====================================================================
-- 低碳校园资源循环流转桌面系统 SQLite 数据库初始化脚本
-- 数据库文件：lowcarbon.db
-- 说明：
--   1. 本脚本可独立用 sqlite3 执行，也可由应用首次启动时自动执行；
--   2. 密码只存加盐哈希，不存明文；初始管理员账号由应用首次启动时按
--      admin.default.username、admin.default.password 配置创建，
--      上线后请在“系统 -> 修改密码”中立即修改；
--   3. 时间统一使用 TEXT，格式 yyyy-MM-dd HH:mm:ss；
--   4. 外键需要在每个连接上执行 PRAGMA foreign_keys = ON。
-- =====================================================================

PRAGMA foreign_keys = ON;

-- ---------------------------------------------------------------------
-- 1. 用户表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      TEXT    NOT NULL UNIQUE,
    password_hash TEXT    NOT NULL,
    salt          TEXT    NOT NULL,
    role          TEXT    NOT NULL CHECK (role IN ('USER', 'ADMIN')),
    credit_score  INTEGER NOT NULL DEFAULT 100 CHECK (credit_score BETWEEN 0 AND 100),
    status        TEXT    NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DISABLED')),
    created_at    TEXT    NOT NULL,
    updated_at    TEXT
);

-- ---------------------------------------------------------------------
-- 2. 物品类别表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS category (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        TEXT    NOT NULL UNIQUE,
    description TEXT,
    co2_factor  REAL    NOT NULL DEFAULT 0 CHECK (co2_factor >= 0),
    status      TEXT    NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'DISABLED')),
    created_at  TEXT    NOT NULL
);

-- ---------------------------------------------------------------------
-- 3. 闲置物品表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS item (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    owner_id         INTEGER NOT NULL REFERENCES user (id),
    category_id      INTEGER NOT NULL REFERENCES category (id),
    title            TEXT    NOT NULL CHECK (length(title) BETWEEN 1 AND 50),
    description      TEXT    CHECK (description IS NULL OR length(description) <= 500),
    price            REAL    NOT NULL DEFAULT 0 CHECK (price >= 0),
    trade_mode       TEXT    NOT NULL CHECK (trade_mode IN ('SELL', 'EXCHANGE', 'BOTH')),
    status           TEXT    NOT NULL DEFAULT 'ON_SALE'
                     CHECK (status IN ('ON_SALE', 'LOCKED', 'COMPLETED', 'OFF_SHELF', 'VIOLATED')),
    tags             TEXT,
    image_path       TEXT,
    off_shelf_reason TEXT,
    created_at       TEXT    NOT NULL,
    updated_at       TEXT
);

CREATE INDEX IF NOT EXISTS idx_item_status_category ON item (status, category_id);
CREATE INDEX IF NOT EXISTS idx_item_owner ON item (owner_id);
CREATE INDEX IF NOT EXISTS idx_item_price ON item (price);

-- ---------------------------------------------------------------------
-- 4. 收藏表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS favorite (
    user_id    INTEGER NOT NULL REFERENCES user (id),
    item_id    INTEGER NOT NULL REFERENCES item (id),
    created_at TEXT    NOT NULL,
    PRIMARY KEY (user_id, item_id)
);

-- ---------------------------------------------------------------------
-- 5. 流转记录表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS flow_record (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    item_id       INTEGER NOT NULL REFERENCES item (id),
    buyer_id      INTEGER NOT NULL REFERENCES user (id),
    seller_id     INTEGER NOT NULL REFERENCES user (id),
    status        TEXT    NOT NULL DEFAULT 'PENDING'
                  CHECK (status IN ('PENDING', 'NEGOTIATING', 'COMPLETED', 'CANCELLED')),
    message       TEXT    CHECK (message IS NULL OR length(message) <= 300),
    cancel_reason TEXT,
    trade_type    TEXT    CHECK (trade_type IS NULL OR trade_type IN ('SELL', 'EXCHANGE')),
    created_at    TEXT    NOT NULL,
    updated_at    TEXT,
    completed_at  TEXT,
    CHECK (buyer_id <> seller_id)
);

CREATE INDEX IF NOT EXISTS idx_flow_item ON flow_record (item_id);
CREATE INDEX IF NOT EXISTS idx_flow_buyer ON flow_record (buyer_id);
CREATE INDEX IF NOT EXISTS idx_flow_seller ON flow_record (seller_id);
-- 同一物品同一时刻只能有一条“沟通中”记录
CREATE UNIQUE INDEX IF NOT EXISTS ux_flow_negotiating
    ON flow_record (item_id) WHERE status = 'NEGOTIATING';

-- ---------------------------------------------------------------------
-- 6. 评价表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS review (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    flow_id     INTEGER NOT NULL REFERENCES flow_record (id),
    reviewer_id INTEGER NOT NULL REFERENCES user (id),
    reviewee_id INTEGER NOT NULL REFERENCES user (id),
    rating      INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment     TEXT    CHECK (comment IS NULL OR length(comment) <= 200),
    created_at  TEXT    NOT NULL,
    UNIQUE (flow_id, reviewer_id),
    CHECK (reviewer_id <> reviewee_id)
);

CREATE INDEX IF NOT EXISTS idx_review_reviewee ON review (reviewee_id);

-- ---------------------------------------------------------------------
-- 7. 操作日志表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS operation_log (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id     INTEGER REFERENCES user (id),
    action      TEXT    NOT NULL,
    target_type TEXT,
    target_id   INTEGER,
    detail      TEXT,
    result      TEXT    NOT NULL DEFAULT 'SUCCESS' CHECK (result IN ('SUCCESS', 'FAIL')),
    created_at  TEXT    NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_log_created ON operation_log (created_at);

-- ---------------------------------------------------------------------
-- 8. 配置表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS app_config (
    "key"       TEXT PRIMARY KEY,
    value       TEXT NOT NULL,
    description TEXT,
    updated_at  TEXT
);

-- ---------------------------------------------------------------------
-- 9. 浏览记录表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS item_view (
    user_id        INTEGER NOT NULL REFERENCES user (id),
    item_id        INTEGER NOT NULL REFERENCES item (id),
    view_count     INTEGER NOT NULL DEFAULT 1 CHECK (view_count > 0),
    last_viewed_at TEXT    NOT NULL,
    PRIMARY KEY (user_id, item_id)
);

CREATE INDEX IF NOT EXISTS idx_view_user ON item_view (user_id, last_viewed_at DESC);

-- ---------------------------------------------------------------------
-- 初始化数据：默认类别与低碳系数
-- ---------------------------------------------------------------------
INSERT OR IGNORE INTO category (name, description, co2_factor, status, created_at) VALUES
    ('教材书籍', '教材、教辅、课外读物', 2.5, 'ACTIVE', datetime('now', 'localtime')),
    ('数码配件', '耳机、充电器、键鼠等数码周边', 8.0, 'ACTIVE', datetime('now', 'localtime')),
    ('文体用品', '体育器材、文具、乐器等', 3.0, 'ACTIVE', datetime('now', 'localtime')),
    ('生活物资', '生活日用品、小家电等', 5.0, 'ACTIVE', datetime('now', 'localtime')),
    ('其他', '未归类的闲置物品', 1.0, 'ACTIVE', datetime('now', 'localtime'));

-- 初始化数据：默认配置
INSERT OR IGNORE INTO app_config ("key", value, description, updated_at) VALUES
    ('credit.default', '100', '新用户默认信用分', datetime('now', 'localtime')),
    ('credit.min', '0', '信用分下限', datetime('now', 'localtime')),
    ('credit.max', '100', '信用分上限', datetime('now', 'localtime')),
    ('co2.unit', 'kg CO2e', '低碳减排量单位', datetime('now', 'localtime')),
    ('app.version', '1.0.0', '应用版本', datetime('now', 'localtime'));
