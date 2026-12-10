# 低碳校园资源循环流转桌面系统

面向高校校园的闲置物品流转桌面应用。普通用户发布、检索、收藏闲置物品并发起流转意向，发布者接受意向后完成交易或交换，双方互相评价并影响信用分；管理员维护用户状态、分类与违规物品，查看全平台统计和操作日志。

## 功能

### 普通用户

- 注册、登录、修改密码；密码加盐哈希存储，不保存明文。
- 发布、修改、下架、重新上架闲置物品；支持售卖、交换、两者皆可三种流转方式，可上传图片。
- 按分类、关键词、价格区间检索，按发布时间或价格排序。
- 收藏与取消收藏物品。
- 「为你推荐」按浏览、收藏与已完成流转记录推荐物品，每条结果给出推荐理由。
- 发起流转意向；发布者接受、拒绝或完成流转；双方可取消进行中的流转。
- 完成流转后双方各评价一次，评分 1–5 星，系统按最近 10 次评价调整信用分。
- 查看个人发布数、成交数、收藏数、售卖数、交换数与估算减排量，可导出 CSV。

### 管理员

- 查询用户并按状态筛选，查看用户信用、发布记录与收到的评价，禁用或启用普通用户账号。
- 维护物品分类与低碳系数，新增、编辑、删除未被引用的分类。
- 查询全部物品，对违规物品执行违规下架并自动取消相关流转。
- 查看全平台分类统计并导出 CSV。
- 按关键词、用户与日期范围查询操作日志。
- 备份与恢复数据库；恢复前二次确认，成功后返回登录页。

## 技术栈

- Java 17（编译目标），Swing 桌面界面。
- SQLite 本地数据库，`org.xerial:sqlite-jdbc` 驱动。
- Maven 构建，`maven-shade-plugin` 生成带依赖的可执行 Jar。
- JUnit 5 单元与集成测试，`mvn test` 一次跑完。
- 日志使用 JDK 自带 `java.util.logging`，按天分文件，单日 1 MB 滚动，保留最近 7 天。

## 目录结构

```
.
├── pom.xml
├── README.md
├── scripts/start.bat                 Windows 启动脚本
├── sql/schema.sql                    SQLite 初始化脚本
├── src/main/java/com/campus/lowcarbon/
│   ├── app/                          入口与装配根
│   ├── config/                       配置单例
│   ├── dao/                          数据访问接口与实现
│   ├── db/                           连接、事务、建库
│   ├── exception/                    业务异常
│   ├── model/entity|enums/           实体与枚举
│   ├── pattern/                      设计模式落点
│   ├── service/                      业务服务接口与实现
│   ├── ui/                           窗口、面板、对话框、表格模型
│   └── util/                         密码、校验、文件、CSV、日志、路径
└── src/test/java/com/campus/lowcarbon/        14 个测试类与 TestSupport
```

运行时在 Jar 所在目录生成：

```
data/lowcarbon.db        数据库
data/images/             上传的图片
logs/app-<日期>-0.log     运行日志，按天分文件
config.properties        可选，覆盖默认配置
```

## 环境要求

- 运行：JRE 17 或更高版本。
- 构建：JDK 17 或更高版本，Maven 3.8 或更高版本。

## 构建

```bash
mvn clean package
```

构建完成后得到：

```
dist/lowcarbon-campus-1.0.0.jar     可执行 Jar（已内置 SQLite 驱动）
dist/sql/schema.sql                 数据库初始化脚本
dist/启动系统.bat                   Windows 双击启动脚本
dist/README.md                      本说明
```

运行测试：

```bash
mvn test
```

当前包含 14 个测试类、63 个用例，使用真实 SQLite 文件与真实服务层，不使用 mock。

## 运行

三种方式任选其一：

1. 双击 `dist/lowcarbon-campus-1.0.0.jar`（系统已把 `.jar` 关联到 Java 时）。
2. 双击 `dist/启动系统.bat`。
3. 命令行：

```bash
java -jar dist/lowcarbon-campus-1.0.0.jar
```

首次启动自动执行 `schema.sql` 建表、写入默认分类与配置，并创建默认管理员账号。数据库、图片与日志都写在 Jar 所在目录，整个 `dist` 目录可以拷贝到任意位置运行。

默认管理员账号：`admin`，初始密码取自配置项 `admin.default.password`。首次登录后请在“系统 → 修改密码”中立即修改。

## 数据库初始化

`sql/schema.sql` 可以独立执行，也可以由应用启动时执行。脚本包含：

- 9 张表：`user`、`category`、`item`、`favorite`、`flow_record`、`review`、`operation_log`、`app_config`、`item_view`。
- 外键、检查约束、查询索引，以及“同一物品只能有一条沟通中流转”的部分唯一索引。
- 5 个默认分类与低碳系数、5 条默认配置。

用 sqlite3 独立初始化：

```bash
sqlite3 data/lowcarbon.db < sql/schema.sql
```

应用内初始化不需要手工执行脚本：`SchemaInitializer` 从 classpath 读取同一份 `schema.sql`，并在管理员缺失时按 `admin.default.username` 与 `admin.default.password` 自动补建。

恢复时先校验完整性与 8 张核心表；缺少 `item_view` 的旧版本备份会自动补建该表后恢复。缺少核心表或完整性检查不通过的文件会被拒绝。

## 配置

在 Jar 所在目录新建 `config.properties` 可覆盖默认值，常用项：

```properties
db.path=data/lowcarbon.db
log.dir=logs
log.level=INFO
image.dir=data/images
credit.default=100
credit.min=0
credit.max=100
credit.recent.window=10
credit.threshold.excellent=4.5
credit.threshold.good=4.0
credit.threshold.fair=3.0
credit.threshold.poor=2.0
credit.delta.excellent=5
credit.delta.good=2
credit.delta.fair=0
credit.delta.poor=-3
credit.delta.bad=-5
admin.default.username=admin
admin.default.password=Admin123456
```

配置只在启动时读取，修改后重启生效。`admin.default.username` 与 `admin.default.password` 只在新建数据库、且该管理员账号尚不存在时用于创建初始账号，已有账号不会被重置。

## 设计模式

| 模式 | 落点 | 作用 |
|---|---|---|
| 单例 | `DatabaseManager`、`ConfigManager`、`DataChangeBus` | 全局唯一连接管理、配置与事件总线 |
| 工厂 | `DaoFactory` | 集中创建 DAO 实现 |
| 策略 | `CreditStrategy`、`DefaultCreditStrategy` | 信用分调整规则可替换 |
| 观察者 | `DataChangeBus` | 数据变化后通知各面板刷新 |
| 模板方法 | `BaseDao` | 统一连接、参数绑定、结果映射与异常转换 |

## 关键业务规则

- 物品状态：`ON_SALE → LOCKED → COMPLETED`；`ON_SALE → OFF_SHELF`；`OFF_SHELF → ON_SALE`；管理员可将未完成物品置为 `VIOLATED`。
- 流转状态：`PENDING → NEGOTIATING → COMPLETED`；`PENDING`、`NEGOTIATING` 可取消；完成后双方各评价一次。
- 接受某条意向时，自动取消该物品其余待确认意向，并把物品锁定。
- 只有物品发布者可以接受、拒绝、完成流转；买卖双方都可以取消进行中的流转。
- 信用分范围 0–100，按被评价人最近 10 次评价的平均分调整：≥4.5 加 5 分，≥4.0 加 2 分，≥3.0 不变，≥2.0 减 3 分，其余减 5 分。
- 估算减排量 = 成交数 × 分类低碳系数，单位 kg CO2e。

## 常见问题

- 双击 Jar 没有反应：确认已安装 JRE 17+，或改用 `启动系统.bat`、命令行运行。
- 提示数据库被锁：SQLite 是本地文件数据库，同一份 `data/lowcarbon.db` 只应由一个应用实例写入；关闭其他实例后重试。
- 想重新初始化数据：关闭应用，删除 Jar 同级的 `data/lowcarbon.db`，再次启动。图片与日志不影响建库。
- CSV 用 Excel 打开乱码：导出文件已带 UTF-8 BOM，若仍乱码请用“数据 → 从文本/CSV”并选择 UTF-8。
