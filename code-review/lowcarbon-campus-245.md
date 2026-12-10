# 低碳校园资源循环流转桌面系统 代码审查（第 1 轮）

- **审查结论：不通过。** 已确认阻塞 2 项；另有 1 项候选阻塞、1 项 M 级半成品和 1 项打包可移植性风险待人工判定。
- **报告状态：** 本轮两轴审查、必要核实与汇总已完成；审查只给判断，未修改被审代码，未合并、未推送远程。
- **审查对象：** 交付物 2（完整 Maven 源码工程）、交付物 4（SQLite 初始化脚本）、交付物 5（可执行 Jar 的源码与打包配置），并按 SRS 覆盖全部功能与非功能条目。无票号，按无票任务处理。

## 适用前提与覆盖

- 固定点：`b8c9fc5`（仓库唯一提交），审查时 `HEAD` 仍为该提交。
- 工作区状态：`README.md` 有未提交修改（166 行新增）；`pom.xml`、`.gitignore`、`scripts/`、`sql/`、`src/`、`dist/`、`docs/` 均未跟踪。`src/` 按当前工作区内容审查，不依赖历史 diff。
- 可复核快照：`pom.xml`、`README.md`、`.gitignore` 与 `src/`、`sql/`、`scripts/` 共 113 个文件，排序后清单 SHA-256 为 `57c0a2755e730d1876b034c140f1307a60b7e8384ab8f768867a2cbf61e80f1e`。
- 任务要求版本：SRS `docs/低碳校园资源循环流转桌面系统需求规格文档.docx`，SHA-256 `62eca94f07fb27c7eb8b8f345ac999c95e7755eed6e7e2160a929f3536fae964`；交付物要求 `docs/2026软件构造分组实验v3.docx`，SHA-256 `b3daec8a1b1fdc79856ddf70834f1bdbb9aefa0fba8306b7c9bd434839fce29d`。
- 覆盖范围：`src/main/java` 全部 115 个 Java 文件（7,256 行）、`src/test/java`、`pom.xml`、`sql/schema.sql`、`scripts/start.bat`、`README.md`、`.gitignore`；`dist/` 只核对副本一致性、清单与资源，不审 Jar 字节码。
- 排除范围：`docs/` 下的需求输入与 UML 材料、`target/`、`data/`、`logs/`、`.git` 历史。
- 调用方与已有测试依据：仓库只有 `ApplicationSmokeTest` 一个集成测试。本轮在主工作区执行 `mvn -B -q test`，退出码 0；Surefire 为 1 个测试、0 失败、0 错误，日志覆盖注册、发布、检索、收藏、发起/接受/完成、评价、统计导出、禁用/启用、违规下架。运行时有 `SLF4J: Failed to load class "org.slf4j.impl.StaticLoggerBinder"` 警告。
- 审查限制：未做干净环境构建、未启动 Swing 做点击走查、未做 1 万条数据性能测试与故障注入；运行结论只在上述 `mvn test` 范围内成立。`sqlite-jdbc` 版本串在本审查环境被显示为 `public-ip-…` 形式，外部干净环境的真实坐标无法从本机核实，相关判断列入待验证。

## Standards

三切片原始发现共 68 条（基座 19、核心 21、界面与测试 28）。按根因合并后，确认阻塞 2 项、候选阻塞 1 项、M 级半成品 1 项，其余为已确认缺陷、可能缺陷与建议。

### 已确认阻塞

**S-B01 非法流转与失败操作不写操作日志**

- 位置：`src/main/java/com/campus/lowcarbon/service/impl/FlowServiceImpl.java:68-70、93-95、109-111、117-119、136-141`；`src/main/java/com/campus/lowcarbon/service/impl/AbstractService.java:20-43`；`src/main/java/com/campus/lowcarbon/ui/UiSupport.java:26-28`。
- 现象：`accept`、`reject`、`complete`、`cancel` 在状态不符、操作者不是发布者或不是流转双方时直接抛出 `BusinessException`，抛出前没有调用 `audit(..., false)`。`AbstractService.audit` 已支持失败结果，但全项目只有 `AuthServiceImpl` 在登录失败时使用。界面捕获 `AppException` 后只弹窗，不写 `LogUtil`。
- 依据：SRS FR-T-06（M）“非法转换拒绝并记录日志”；FR-L-01、BR-11“关键操作和异常写日志”。
- 核实：源码路径完整；`mvn test` 日志只有成功动作，没有 `FAIL` 操作记录；现有测试未覆盖非法流转。已确认。

**S-B02 管理员违规下架缺少二次确认**

- 位置：`src/main/java/com/campus/lowcarbon/ui/panel/admin/AdminItemPanel.java:101-119`；对照 `src/main/java/com/campus/lowcarbon/ui/panel/MyItemPanel.java:121`。
- 现象：管理员选中物品后，只弹出一次“请填写违规下架原因”的输入框；按确定即调用 `violateOffShelf`，没有 `UiSupport.confirm`。输入框提示不含被选中物品名称；原因为空时也不在界面拦截，提交后才由服务抛出“请填写违规下架原因”。普通用户下架自己的物品反而有明确的二次确认。
- 依据：SRS BR-12“备份恢复、删除类别、下架物品等危险操作必须二次确认”；FR-G-05（S）“危险操作二次确认”。违规下架属于下架物品，且会同时取消进行中流转，影响面更大。
- 核实：源码路径完整；现有测试直接调用服务，不经过该界面，未覆盖确认步骤。已确认。

### 候选阻塞（需性能实测或人工判定）

**S-B03 数据库、图片与 CSV 操作全部在 EDT 同步执行，且无耗时提示**

- 位置：`src/main/java/com/campus/lowcarbon/ui/LoginFrame.java:90-99`；`.../ui/panel/StatsPanel.java:83-101`；`.../ui/dialog/ItemDetailDialog.java:131-148`；`.../ui/dialog/ItemEditDialog.java:145-161`；`.../ui/MainFrame.java:125-129`；`.../ui/AdminFrame.java:18-22`；`.../ui/dialog/CreditDialog.java:24-26`。
- 现象：登录按钮直接执行 `login`；主界面构造时五个面板各自 `reload()`；导出按钮直接执行 `exportCsv`；图片详情用 `ImageIO.read`/`getScaledInstance`；图片选择用 `FileUtil.copyImage`。全项目没有 `SwingWorker`、`new Thread`、`Executor`、`CompletableFuture`、等待光标或进度组件。
- 依据：SRS FR-G-04（M）“耗时操作有提示”；NFR-P-01“1 万条物品内检索 ≤2 秒、保存 ≤1 秒、CSV 导出 ≤5 秒”；Swing 的 EDT 不应承担阻塞 IO。
- 核实：源码与全仓搜索确认没有后台执行/提示机制；性能尚未实测。结构性缺陷已确认，是否构成验收阻塞取决于“当前数据量下是否出现可感知卡顿”与人工取向。

### M 级半成品

**S-B04 管理员读接口与全平台统计没有服务层角色校验**

- 位置：`src/main/java/com/campus/lowcarbon/service/impl/AdminServiceImpl.java:45-48、70-78、111-114、170-173`；`src/main/java/com/campus/lowcarbon/service/impl/StatsServiceImpl.java:42-45`；`src/main/java/com/campus/lowcarbon/ui/AdminFrame.java:13-27`。
- 现象：`requireAdmin` 只覆盖 `setUserStatus`、`violateOffShelf`、`addCategory`、`updateCategory`、`deleteCategory` 五个写方法。`searchUsers`、`listAllItems`、`listUserItems`、`listAllCategories`、`searchLogs` 与 `platform()` 都不接收操作者 id，也没有角色判断；`AdminFrame` 构造器本身不校验角色。
- 依据：SRS FR-U-03（M）“越权操作被拦截”；FR-A-01（M）“仅管理员可见和进入后台”；NFR-S-01“角色权限校验”。
- 核实：所有调用点都在管理员界面组件内（`UserManagePanel`、`CategoryPanel`、`AdminItemPanel`、`LogPanel`、`UserDetailDialog`、`StatsPanel(context,true)`），`AdminFrame` 只由 `MainFrame` 在 `isAdmin()` 为真时创建；普通用户当前没有界面路径。功能上“普通用户无法进入后台”成立，服务层纵深防御不完整。

### 其他已确认缺陷

| 编号 | 位置 | 现象 | 依据/判据 |
|---|---|---|---|
| S-D01 | `model/enums/FlowStatus.java:3-26`；`ui/panel/FlowPanel.java:74-77` | `FlowStatus` 没有覆盖 `toString()`，流转状态下拉显示 `PENDING/NEGOTIATING/COMPLETED/CANCELLED` 英文名；同项目其他状态枚举都有中文 `toString()`。 | SRS FR-G-05（S）“中文界面、无英文乱码”。 |
| S-D02 | `ui/table/ItemTableModel.java:31`；`ui/table/StatsTableModel.java:35`；`ui/table/ListTableModel.java:7-35` | 价格、减排量被格式化为字符串，表格模型未覆盖 `getColumnClass`；`TableRowSorter` 按字符串比较，价格 10.00 会排在 2.00 前，编号 10 会排在 2 前。 | SRS FR-S-03（S）“排序结果正确”；表头排序是用户可触发的入口。 |
| S-D03 | `ui/panel/ItemListPanel.java:41、43-48、89-96` | 分类下拉只在构造时加载；管理员新增、改名、删除或停用分类后，物品市场下拉不刷新，直到重启。 | SRS FR-S-02（M）“按分类组合筛选”；数据与筛选入口不一致。 |
| S-D04 | `ui/panel/FlowPanel.java:147-171` | `updateButtons()` 每次选择都查询 `hasReviewed`；异常被 `catch (RuntimeException ignored)` 吞掉并把按钮置为不可用，用户无法区分“已评价”和“查询失败”。 | SRS AC-04“数据库异常有提示且不崩溃”；NFR-R-01。 |
| S-D05 | `ui/dialog/ItemDetailDialog.java:103、131-158`；`ui/dialog/ItemEditDialog.java:117-118`；`ui/dialog/CreditDialog.java:24-26`；调用方各面板 | 对话框构造器中的 `isFavorite`、`listCategories`、`ImageIO.read`、`refreshCurrentUser`、`listReviews` 没有 try/catch，调用方也不捕获；数据库异常会从 EDT 抛出，界面无提示。 | SRS FR-G-05（S）、AC-04、NFR-R-01。 |
| S-D06 | `pattern/DataChangeBus.java:39-42`；十个面板 `subscribe` 调用；`ui/MainFrame.java:83-86、115-119`；`ui/AdminFrame.java:15-26` | `subscribe` 返回的 `AutoCloseable` 全部被丢弃；`AdminFrame` 默认 `HIDE_ON_CLOSE`，重复打开会累积隐藏窗口和监听器，隐藏面板仍会在每次数据变更时查库。 | 观察者生命周期与资源泄漏；无直接 SRS 条款，属可靠性问题。 |
| S-D07 | `ui/panel/StatsPanel.java:88-101`；`util/CsvExporter.java:29-31` | 保存 CSV 不检查目标是否已存在、无覆盖确认；`newBufferedWriter` 先截断目标，写入中途失败可能留下空文件或部分内容。 | SRS BR-10“导出失败不得破坏原数据”；FR-ST-05（M）“异常提示”。对“原数据”是否包含目标文件存在歧义。 |
| S-D08 | `service/impl/AdminServiceImpl.java:170-173`；`ui/panel/admin/LogPanel.java:24-49、62-69` | 日志查询只有关键词和条数，没有时间范围、用户精确筛选控件或参数。 | SRS FR-A-06（S）“按时间/用户筛选”。 |
| S-D09 | `pattern/DefaultCreditStrategy.java:32-42`；`app/AppContext.java:60-62` | 4.5/4.0/3.0/2.0 阈值与 +5/+2/0/-3/-5 增量全部硬编码，`config.properties` 只能改上下限和窗口，不能改公式。 | SRS FR-R-04（S）“公式可配置”；替换实现类不等于运行时可配置。 |
| S-D10 | `config/ConfigManager.java:31-32`；`pattern/DefaultCreditStrategy.java:17-18、43`；`sql/schema.sql:23` | `credit.min/max` 没有夹到 0–100；配置 `min=-1` 或 `min>max` 时，评价更新可能触发 schema 的 `CHECK (credit_score BETWEEN 0 AND 100)`，导致事务失败；`credit.default` 也可配置成越界值。 | SRS BR-07“信用分 0–100”；配置与数据库约束需一致。默认配置下不触发。 |
| S-D11 | `service/impl/StatsServiceImpl.java:37-40`；`dao/impl/JdbcFlowRecordDao.java:120-142`；`ui/panel/StatsPanel.java:52` | `personal(userId)` 的成交/售卖/交换按 `seller_id` 过滤，买方完成的流转不计入个人“成交数”；界面未写明口径。 | SRS FR-ST-01“本人成交数”、BR-09；口径需产品确认。 |
| S-D12 | `service/impl/FlowServiceImpl.java:65-83、106-129、132-154`；`dao/impl/JdbcFlowRecordDao.java:89-95`；`dao/impl/JdbcItemDao.java:127-130` | 事务内先 `findById` 读状态，再用 `UPDATE ... WHERE id = ?` 无条件更新；并发完成/取消、违规下架/接受时，读到的状态可能已被另一连接改写。`initiate` 的先查后插也没有 `PENDING` 唯一约束。 | SRS BR-04/05、NFR-R-01；桌面单用户场景概率低，但服务层缺少条件更新兜底。 |
| S-D13 | `service/impl/SearchServiceImpl.java:46-76`；`service/impl/StatsServiceImpl.java:37-40`；`service/impl/ItemServiceImpl.java:104-107`；`service/impl/FlowServiceImpl.java:156-169`；`service/impl/ReviewServiceImpl.java:82-90`；`service/impl/UserServiceImpl.java:27-30` | 收藏/取消收藏、个人统计、我的物品、流转列表、评价列表都把外部传入的 `userId` 当主体，不校验“调用者是否等于该 id”；`favorite`/`unfavorite` 可替别人写入或删除收藏。 | SRS FR-U-05、FR-R-03、FR-ST-01、NFR-S-01；UI 只传当前用户，服务层边界不成立。 |
| S-D14 | `dao/impl/JdbcItemDao.java:166-175`；`dao/impl/JdbcUserDao.java:77-90`；`dao/impl/JdbcOperationLogDao.java:44-57` | 关键词只用 `"%" + keyword.trim() + "%"` 绑定参数，`%`/`_` 未转义；搜索 `%` 匹配任意文本，搜索 `_` 匹配任意单字符。`ApplicationSmokeTest` 的 `searchUsers("_smoke")` 依赖该通配行为。 | SRS FR-S-02 模糊匹配；不是 SQL 注入，但关键字语义被改变。 |
| S-D15 | `service/impl/SearchServiceImpl.java:32-39`；`util/Validator.java:133-145` | `search` 只比较下限大于上限，不拒绝负价格或 `NaN`/`Infinity`；`parseOptionalMoney` 只用 `value < 0`，`"NaN"` 会通过。UI 当前会拦截负值，服务层最后一道校验缺失。 | SRS BR-03“价格非负”；FR-S-02 价格区间。 |
| S-D16 | `util/FileUtil.java:50-55`；`ui/dialog/ItemDetailDialog.java:132` | `imageDir.resolve(relativePath).normalize()` 没有 `startsWith(imageDir)` 校验；数据库 `image_path` 被改成 `../...` 或绝对路径时可读取图片目录外文件。正常发布写入 UUID 文件名，风险主要来自篡改数据库。 | 路径穿越与文件访问边界；NFR-S-01。 |
| S-D17 | `util/CsvExporter.java:34-50、56-64` | CSV 转义只处理逗号、引号、换行，不处理以 `= + - @` 开头的字段；管理员可创建 `=1+1` 之类分类名，Excel 打开会当公式执行。 | CSV 公式注入；NFR-S-01，属安全加固。 |
| S-D18 | `db/SchemaInitializer.java:51-55` | `script.split(";")` 直接按分号切分；当前 schema 的 21 个分号都是语句终止符，能执行；字符串、注释或触发器中的 ASCII 分号会截断语句。`initialize()` 未把整份脚本包在事务里，中途失败会留下部分 DDL。 | 脚本解析健壮性与幂等/演进能力；当前 schema 可执行。 |
| S-D19 | `db/DatabaseManager.java:96-102` | `DriverManager.getConnection` 后用 try-with-resources 只包住 `Statement`；PRAGMA 抛 `SQLException` 时连接不会被关闭。正常路径由外层 try-with-resources 关闭。 | JDBC 连接释放；失败路径泄漏。 |
| S-D20 | `db/DatabaseManager.java:28-36`；`app/Main.java:34-41` | 构造函数把建目录失败与 `Class.forName` 失败都包装成“初始化 SQLite 驱动失败”；`invokeLater` 中 `LoginFrame` 构造异常发生在 EDT，外层 try 已退出，可能只写日志而无界面提示；catch 中又在主线程调用 `JOptionPane`。 | 启动失败诊断与 EDT 约定。 |
| S-D21 | `db/DatabaseManager.java:71-75` | 嵌套 `inTransaction` 直接复用外层连接，不建 savepoint；内层失败若被外层捕获，外层仍可提交已完成部分。当前服务层未发现嵌套调用。 | 事务边界与嵌套语义；潜在问题。 |
| S-D22 | `README.md:9、104、137`；`config/ConfigManager.java:30`；`sql/schema.sql:6、163` | 默认管理员口令以明文出现在 README、配置默认值和 SQL 注释中；数据库只存盐和哈希，但没有首次登录强制改密。SRS BR-01 的字面范围是“界面和日志”，文档/源码不在字面内，但属于凭据暴露风险。 | SRS BR-01、NFR-S-01；具体口令值不在本报告转录。 |
| S-D23 | `ui/dialog/ItemEditDialog.java:76-80、93-94、145-161、163-192` | 选择图片后立即复制到 `data/images`；取消、清除、换图都不删除旧文件，产生无数据库引用的孤儿图片。 | 资源卫生；FR-I-06（C）只要求路径不失效。 |
| S-D24 | `ui/panel/admin/AdminItemPanel.java:42-55`；`ui/panel/admin/UserManagePanel.java:41-55`；`ui/panel/admin/LogPanel.java:41-49` | 管理员面板的状态/条数下拉没有 `addActionListener`，改选项后必须再点“查询/刷新”；`MyItemPanel`、`FlowPanel` 是立即生效，行为不一致。 | SRS FR-G-04（M）选择事件绑定监听器；不影响最终查询结果。 |
| S-D25 | `src/test/java/com/campus/lowcarbon/ApplicationSmokeTest.java:38-42、44-59` | 测试设置全局系统属性 `lowcarbon.home`，无 `@AfterAll` 清理；固定用户名 `alice_smoke`/`bob_smoke`；单例 `ConfigManager`/`DatabaseManager`/`LogUtil` 进程级复用，增加第二个测试类或并行执行时可能互相污染。 | 测试隔离与可重复性；NFR-T-01。 |
| S-D26 | `.gitignore:1-12` | 未忽略 `dist/`、`config.properties`、`*.log`、Eclipse `.project/.classpath/.settings`；`dist` 目前含 13.7 MB Jar，`config.properties` 可能含自定义管理员口令。 | 仓库卫生与凭据入库存风险。 |
| S-D27 | `README.md:114-138、164` | README 的 `sqlite3 lowcarbon.db < sql/schema.sql` 会在当前目录建库，应用默认读 Jar 同级的 `data/lowcarbon.db`，按说明操作应用不会使用该库；`admin.default.password` 在 schema 已插入 admin 时对新库不生效；`ui.font` 从未被读取；常见问题把 SQLite 说成可能“端口占用”。 | README 自声明契约与实现不一致；交付说明问题。 |
| S-D28 | `scripts/start.bat:4-5、11-16` | `java -version` 只判断退出码，Java 8 也会通过，随后 `UnsupportedClassVersionError`；通配符循环取最后一个 `lowcarbon-campus-*.jar`，dist 残留多版本时可能运行旧包。 | README 声明的 JRE 17 契约与启动可靠性。 |

### 坏味道与建议（合并）

- **Speculative Generality / 死代码**：`ItemDao.countByOwner`/`countByOwnerAndStatus`/`countAll`、`UserDao.countAll`、`ReviewDao.countByReviewee`、`FlowRecordDao.hasActiveFlow`/`countCompletedBySeller`/`countCompletedPlatform`/`countByStatus`、`ConfigDao`/`JdbcConfigDao`/`AppConfig`、`ReviewService.listByReviewee`、`FlowService.get`、`ItemStatus.isVisibleInMarket`、`ListTableModel.getRows()`、`ConfigManager.configFile()`/`getDouble`、`FileUtil.copyFile`、`TransactionTemplate.execute(Supplier)`、`DefaultCreditStrategy(int,int)` 无调用点；`app_config` 的 5 条种子也没有业务层读取，形成第二套无效配置源。`ui.font` 同样未被消费。
- **Middle Man / 可替换性过度承诺**：`DaoFactory` 字段全部硬编码 `new Jdbc...Dao()`，注释写“便于替换与测试”但没有构造注入或第二实现；`UserServiceImpl` 只转发 `userDao`/`reviewDao`；`TransactionTemplate` 两个 `execute` 只是一行转发 `DatabaseManager`。
- **Duplicated Code / Shotgun Surgery**：关键字 `%` 包裹逻辑三处重复；原因非空/trim/200 字检查在物品下架、流转拒绝/取消、管理员违规下架重复；`listByBuyer`/`listBySeller` 只差过滤列；UI 的 `initiateFlow`、`selectedItem`、订阅块、表单行重复；CSV 表头与 `StatsTableModel` 列名重复维护（“估算减排量”与“减排量”已漂移）；状态规则在 UI 与服务层重复，DAO 又重复 `'PENDING'`/`'NEGOTIATING'` 字面量。
- **Divergent Change**：`AdminServiceImpl` 同时管用户状态、违规下架、分类增删改查、日志查询；`JdbcItemDao` 同时管市场搜索、所有者列表、管理员全量列表、收藏列表与两类统计；`StatsServiceImpl` 同时组装统计与导出 CSV；`FlowPanel` 同时管筛选、选择状态和五种流转动作；`ConfigManager` 同时管默认值、外部覆盖、路径解析和管理员凭据；`AppContext` 同时是装配根与会话状态。
- **Feature Envy / Data Clumps / Primitive Obsession**：`resolveTradeType` 只依赖 `TradeMode`，评价对象计算只依赖 `FlowRecord` 双方字段，更适合放到枚举/实体；`StatsServiceImpl.build` 有三个同类型 `Long` 用户 id，参数顺序交换编译器不会报错；流转更新把 `status`、`cancelReason`、`tradeType`、`completedAt` 四个字段一起传递，`updateStatus` 名不副实；金额用 `double`/REAL，操作日志 `result` 用字符串，实体同时携带 JOIN 展示字段。
- **Mysterious Name**：`FlowTableModel(false/true)`、`StatsPanel(context, true)` 的布尔参数不可读；`SqlWork.execute` 名称过泛；`FlowStatus` 缺 `toString()` 导致界面显示枚举名。

## Spec

两路共核对 85 行需求/交付条目（核心业务 39 行、统计后台与交付 46 行），按编号去重后覆盖 SRS 的 FR/NFR/BR/AC 与 6 项交付物。判定缺失 3 项、部分实现 20 项、实现错误 2 项（其中 1 项经核实为审查环境屏蔽，不计）。

### 主要判定

| 编号 | 判定 | 证据与说明 |
|---|---|---|
| FR-U-01 注册 | 已实现 | `AuthServiceImpl.java:50-74`、`Validator.java`、`PasswordUtil.java`；用户名 3–20 位字母数字下划线、密码 ≥6 且含字母数字、确认一致、16 字节随机盐 + SHA-256(salt:password)、用户名 UNIQUE。并发重复注册由 UNIQUE 兜底，但抛数据库异常，提示不如业务校验友好。 |
| FR-U-02 登录 | 已实现 | 先判 DISABLED 再比对哈希；角色随 User 加载；冒烟测试覆盖禁用后登录失败。 |
| FR-U-03 角色权限 | **部分** | 管理员菜单/工具栏按角色隐藏，五个写方法有 `requireAdmin`；但六个读方法和 `platform()` 无服务层校验，`AdminFrame` 构造器无角色守卫。见 S-B04。 |
| FR-U-04 修改密码 | 已实现 | 校验旧密码，新密码同规则，重新生成盐并更新哈希。 |
| FR-U-05 信用展示 | 已实现 | `CreditDialog` 展示当前信用与收到评价，评价后刷新。 |
| FR-U-06 管理员用户管理 | 已实现 | 关键词/状态筛选、禁用/启用、详情含信用/发布记录/收到评价；列表不显示密码。 |
| FR-U-07 初始管理员 | 已实现 | `schema.sql:162-174` 种子与 `SchemaInitializer.ensureDefaultAdmin`；盐与默认口令重算哈希一致，`mvn test` 登录成功。 |
| FR-I-01 发布物品 | 已实现 | 标题 ≤50、描述 ≤500、标签 ≤5、价格非负、分类必须 ACTIVE；附加：单标签 ≤20、售卖价格 0 也接受（规格只明确交换可为 0）。 |
| FR-I-02 修改物品 | 已实现 | 非发布者拒绝；仅 ON_SALE/OFF_SHELF 可改；更新 SQL 不改 owner/status。 |
| FR-I-03 下架/重新上架 | 已实现 | 所有者校验、LOCKED 下架提示先取消流转、状态限制、原因与审计；检索固定 `status='ON_SALE'`。 |
| FR-I-04 我的物品 | 已实现 | 按 owner 查询全部状态；状态下拉完整。 |
| FR-I-05 物品状态 | 已实现 | 五状态齐全，服务层状态判断 + 数据库 CHECK。 |
| FR-I-06 图片 | 已实现 | 限 jpg/jpeg/png/gif/bmp 且 ≤2 MB；UUID 文件名、相对路径、详情预览；孤儿文件问题见 S-D23。 |
| FR-S-01 物品列表 | 已实现 | SQL 固定 `WHERE i.status = 'ON_SALE'`，排除下架/违规/成交/锁定。 |
| FR-S-02 组合筛选 | 已实现 | 分类、关键词（title/description/tags）、价格区间可组合；下限大于上限拒绝；LIKE 通配符问题见 S-D14。 |
| FR-S-03 排序 | 已实现（主排序） | 下拉按发布时间/价格升/降序，SQL 稳定排序；表头排序的数值列按字符串比较，见 S-D02。 |
| FR-S-04 收藏 | 已实现 | 先查重 + `INSERT OR IGNORE` + 主键唯一；取消删除；服务层 actor 归属问题见 S-D13。 |
| FR-S-05 详情 | 已实现 | 标题、分类、价格、方式、状态、发布者信用、标签、时间、下架原因、描述、图片。 |
| FR-T-01 发起意向 | 已实现 | 物品存在、非本人、ON_SALE、同买家无活跃意向；留言 ≤300。 |
| FR-T-02 处理意向 | 已实现 | 仅 PENDING、仅卖家；接受事务内置 NEGOTIATING、锁物品、取消其他 PENDING；拒绝原因 ≤200。 |
| FR-T-03 完成流转 | 已实现 | 仅 NEGOTIATING、仅卖家、物品 LOCKED；按 trade_mode 解析 SELL/EXCHANGE/BOTH；事务更新流转与物品。 |
| FR-T-04 取消流转 | 已实现 | 非空原因、仅 active、买卖双方；NEGOTIATING 且物品 LOCKED 时恢复 ON_SALE。 |
| FR-T-05 历史记录 | 已实现 | 我发起的/我收到的两页签、状态筛选、持久化。 |
| FR-T-06 状态机校验 | **部分** | 非法状态/非本人/物品状态不符均抛 `BusinessException` 并回滚；失败分支不写操作日志/文件日志。见 S-B01。 |
| FR-R-01 双方互评 | 已实现 | 仅 COMPLETED、仅买卖双方、1–5 分、评论 ≤200、每人每流转一次、不能自评。 |
| FR-R-02 信用更新 | 已实现 | 评价插入、最近 N 条平均分、策略调整、信用更新、审计在同一事务；0–100 夹取 + DB CHECK。 |
| FR-R-03 评价查看 | 已实现 | 用户“我的信用”与管理员用户详情“收到评价”页签；读接口鉴权见 S-B04。 |
| FR-R-04 默认信用规则 | **部分** | 初始 100、最近窗口 10、阈值与增量正确、上下限可配；阈值/增量硬编码，不能通过 `config.properties` 修改。 |
| FR-ST-01 个人统计 | 已实现 | 发布数按 owner、成交/售卖/交换按 COMPLETED 且 seller 侧、收藏数本人总数、含合计；买方侧成交口径见 S-D11。 |
| FR-ST-02 全平台统计 | 已实现 | 三过滤参数为 null，按分类汇总发布/完成/售卖/交换/减排量，含合计。 |
| FR-ST-03 低碳估算 | 已实现 | 每次从 categoryDao 读取系数，`co2 = completed × factor`；分类维护后刷新。 |
| FR-ST-04 报表展示 | 已实现 | 统计范围、分类、发布/成交/收藏/售卖/交换数、减排量、生成时间；刷新/排序可用。 |
| FR-ST-05 CSV 导出 | 已实现 | UTF-8 BOM、逗号/引号/换行转义、JFileChooser 选路径、自动补 `.csv`、成功/失败提示；覆盖/截断风险见 S-D07。 |
| FR-A-01 后台入口 | **部分** | 菜单/工具栏按角色隐藏，AdminFrame 可进入；读接口与构造器无服务层角色校验。见 S-B04。 |
| FR-A-02 用户管理 | 已实现 | 查询/筛选/启用禁用/详情；不显示密码；不能禁用自己或其他管理员。 |
| FR-A-03 违规下架 | 已实现 | 原因非空 ≤200、事务内取消进行中流转、置 VIOLATED、审计；检索/发起意向校验状态；界面确认缺失见 S-B02。 |
| FR-A-04 类别维护 | 已实现 | 增删改查、名称去重、系数非负/NaN/Infinity、被引用不可删、删除二次确认。 |
| FR-A-05 全平台统计 | 已实现 | 管理员后台“全平台统计”页签复用 `platform()` 与 CSV 导出。 |
| FR-A-06 操作日志查看 | **部分** | 表含时间/操作者/动作/对象/详情/结果，可按关键词模糊匹配和限制条数；无时间范围、无独立用户精确筛选。 |
| FR-G-01 登录注册 | 已实现 | 中文窗口、输入校验、错误提示、不裸抛栈。 |
| FR-G-02 主界面 | 已实现 | 菜单栏、工具栏、物品表格页签、筛选栏、状态栏；管理员菜单按角色显示。 |
| FR-G-03 对话框 | 已实现 | 发布/编辑、详情、意向、评价、类别维护均有对话框/独立窗口。 |
| FR-G-04 事件驱动 | **部分** | 按钮/菜单/双击/选择均绑定；检索、统计刷新、CSV 导出同步执行，无等待光标/进度/耗时提示。见 S-B03。 |
| FR-G-05 界面规范 | **部分** | 中文界面、统一字体基本成立；删除类别、禁用/启用、下架、接受/完成有确认；违规下架无二次确认；`FlowStatus` 下拉英文。见 S-B02、S-D01。 |
| FR-L-01 关键操作日志 | **部分** | 登录、发布、下架、成交、评价、管理员操作、未捕获异常有记录，无密码；已处理业务异常只弹窗不写日志；1 MB×7 份按容量不按天。见 S-B01。 |
| FR-B-01 备份恢复 | **缺失** | 全仓库无实现；C 级选做，不阻断主流程。 |
| FR-REC-01 智能推荐 | **缺失** | 全仓库无实现；C 级选做，不阻断主流程。 |
| BR-08 类别引用/系数 | 已实现 | 被引用不可删，系数非负 + DB CHECK。 |
| BR-09 统计口径 | 已实现 | 只统计 COMPLETED 流转，减排量 = 完成数 × 当前分类系数。 |
| BR-10 CSV 安全 | 已实现 | BOM、字段转义、异常提示；目标文件截断风险见 S-D07。 |
| BR-11 日志与脱敏 | **部分** | 关键操作/未捕获异常有日志，无密码；已处理异常未写日志；容量保留非按天。 |
| BR-12 危险操作确认 | **部分** | 删除类别、禁用/启用、发布者下架、接受/完成有确认；管理员违规下架缺二次确认；备份恢复未实现。 |
| AC-01 账号与权限 | 已实现（有 S-B04 缺口） | 注册、登录、禁用、角色菜单、冒烟测试覆盖；读接口纵深防御不完整。 |
| AC-02 主链路 | 已实现（运行时部分未验证） | 源码齐全，冒烟测试按序调用；信用断言只判 ≥100，无法证明加分；只测买家评卖家一侧。 |
| AC-03 管理员后台 | 已实现 | 用户管理、违规下架、类别维护、全平台统计可用；日志筛选受 FR-A-06 限制。 |
| AC-04 异常与防御 | 已实现（有 S-D04/S-D05 缺口） | 服务层抛业务异常、界面弹窗、事务回滚；数据库锁/只读/磁盘满未实测。 |
| AC-05 测试质量 | **部分** | 仅 1 个集成冒烟测试，无单元测试、无回归测试、无覆盖率报告，无法证明 ≥60%。交付物 3 不属于本次 245 范围，但影响完整验收。 |
| AC-06 打包部署 | **部分/待验证** | Jar 静态结构完整（Main-Class、schema、SQLite 驱动、native 库、class major 61）；未在干净 JRE 17 双击实测；干净构建受审查环境版本屏蔽影响，见待验证。 |
| AC-07 设计质量 | **部分** | 分层、接口/实现分离、5 种模式落点存在；无独立 UML 类图/时序图文件、无重构说明、无静态分析插件/报告。 |
| AC-08 交付物 | **部分** | 源码、schema、Jar、README 存在；课程报告、测试报告、工作记录/提交截图、PPT、运行视频未见。 |
| NFR-S-01 安全 | **部分** | 密码加盐哈希、SQL 参数化、写操作 requireAdmin、日志无明文；读接口无角色校验，LIKE/CSV/图片路径见 S-D14/S-D16/S-D17。 |
| NFR-R-01 可靠性 | 已实现（有 S-D12 风险） | 事务回滚、外键/检查约束、未捕获异常日志、界面弹窗；异常场景未故障注入。 |
| NFR-U-01 易用性 | **部分** | 中文界面、主流程步数短、错误提示多为中文；流转状态英文、数据库异常文案偏笼统、无耗时提示。 |
| NFR-M-01 可维护性 | 已实现 | 分层 model/dao/service/ui/util/config/pattern，接口与实现分离，AppContext 装配；坏味道见 Standards。 |
| NFR-T-01 可测试性 | **部分** | 集成测试覆盖主流程；无单元/回归/覆盖率，核心类 ≥60% 无法证明。 |
| NFR-Port-01 可移植性 | **部分/待验证** | Java 17 编译、shade 内嵌依赖、启动脚本、SQLite 本地文件；干净环境构建与双击未实测。 |
| NFR-L-01 日志 | **部分** | UTF-8、按大小滚动、7 份、级别 INFO/WARNING/SEVERE；不保证按天保留 ≥7 天。 |
| NFR-Q-01 静态分析 | **缺失** | pom 只有 compiler/surefire/shade/antrun，无 Checkstyle/SpotBugs/PMD/Sonar 配置或报告。 |
| NFR-D-01 数据 | 已实现 | 8 表、外键、唯一、非空、CHECK、UTF-8；schema 独立执行通过（8 表、5 分类、5 配置、admin ACTIVE）。 |
| 交付物 2 Maven 工程 | 部分/待验证 | 源码层次完整；pom 声明 Java 17、依赖、shade、antrun；干净环境构建未在本轮完成，坐标显示受环境屏蔽。 |
| 交付物 3 测试用例 | **部分（范围外）** | 只有 1 个集成冒烟测试，无单元测试、无回归、无覆盖率报告。 |
| 交付物 4 初始化脚本 | 已实现 | `sql/schema.sql` 可独立执行；根目录与 `dist/sql/schema.sql` 哈希一致。 |
| 交付物 5 可执行 Jar | 部分/待验证 | `dist/lowcarbon-campus-1.0.0.jar` 静态自包含、Main-Class 正确、schema 内嵌、native 库存在；未双击实测；生成它的工程未在干净环境复现。 |
| 交付物 6 部署说明 | 部分 | README 有构建/运行/配置/FAQ；sqlite3 路径、admin 密码、ui.font、端口占用表述与实际不符，见 S-D27。 |

### 未被要求的行为（不计违约）

密码上限 50 位、单个标签 ≤20 字、意向留言 ≤300 字、收藏仅限 ON_SALE 物品、管理员不能禁用自己或其他管理员、售卖价格为 0 也接受（规格只明确交换可为 0）。这些限制未阻断主流程，但属于规格未要求的附加行为；如课程验收严格按“只做规格要求”，可在报告中说明或收窄。

### 实现错误

- **FlowStatus 下拉英文**（S-D01）：`JComboBox` 直接加入枚举，未重写 `toString()`；同项目 `ItemStatus` 等已实现中文 `toString()`。
- **sqlite-jdbc 坐标**：Spec 轴曾报 `pom.xml:26` 的 `3.45.3.0` 为非公开版本；主代理复核发现本审查环境把该依赖的所有版本显示为 `public-ip-…` 令牌，本地 Maven 从 `alimaven` 解析成功，Jar 内 `VERSION` 为 3.45.3。无法据此认定源码坐标不可移植，降级为待验证，不计实现错误。

## 核实与深入检查

- **派发与回执**：Standards 3 路（基座、核心、界面与测试）、Spec 2 路（核心业务、统计后台与交付）并行审查，均使用全新上下文；5 路全部完成并返回完整发现清单，无 `TaskStop`、无重派、无写文件、无唯一写入者冲突。
- **S-B01 核实**：主代理读 `FlowServiceImpl` 与 `AbstractService`，确认失败分支只 `throw` 不 `audit`；`mvn test` 日志无 `FAIL` 记录；`ApplicationSmokeTest` 未覆盖非法流转。局部证据完整，确认阻塞。
- **S-B02 核实**：主代理读 `AdminItemPanel`，确认原因输入后直接调用服务；对照 `MyItemPanel` 与 `CategoryPanel` 均有 `UiSupport.confirm`。局部证据完整，确认阻塞。未做 GUI 点击，确认步骤为源码事实。
- **S-B03 核实**：全仓搜索无 `SwingWorker`/`new Thread`/`Executor`/进度组件；`StatsPanel` 在按钮回调直接 `exportCsv`，面板构造器直接查库，详情对话框直接 `ImageIO.read`。结构性事实确认；1 万条性能未测，是否造成可感知卡顿待人工判定。
- **S-B04 核实**：主代理列全部 `getAdminService` 与 `platform()` 调用点，均在管理员界面组件；`AdminFrame` 仅由 `MainFrame` 在 `isAdmin()` 为真时创建。当前无普通用户界面路径，属服务层纵深防御缺口，确认 M 级半成品。
- **已复核并排除的误报/降级**：
  - `UiSupport.selected` 正确使用 `convertRowIndexToModel`，各面板未按视图行取模型数据，不存在排序后选错行。
  - DAO 查询/更新 helper 均 try-with-resources；唯一失败路径是 `DatabaseManager` PRAGMA 抛异常时的连接泄漏（S-D19）。
  - 评价+信用、完成+物品状态、接受+锁定+取消其他意向、违规下架+取消流转均在事务内；异常回滚路径正确。并发条件更新问题保留为 S-D12。
  - 所有 DAO 使用 `PreparedStatement`；`orderBy` 由 `ItemSort` 白名单映射，未发现 SQL 注入；LIKE 通配符是语义问题不是注入。
  - `schema.sql` 独立执行通过，8 表/5 分类/5 配置/admin 齐全；admin 盐与默认口令哈希一致，`mvn test` 登录成功。
  - `dist/README.md`、`dist/sql/schema.sql`、`dist/启动系统.bat` 与源文件 SHA-256 一致；Jar 的 `Main-Class` 与内嵌 `schema.sql` 存在。
  - `sqlite-jdbc` 坐标的“非公开版本”结论经跨源复核后降级为待验证，未计入缺陷。

## 待验证与人工决定

### 待验证

1. **干净环境构建**：在不受本审查环境版本屏蔽影响的机器或容器，用空 `~/.m2` 执行 `mvn clean package`，确认 `sqlite-jdbc` 坐标能解析、Jar 能生成。当前环境显示为 `public-ip-…`，无法独立确认公开坐标。
2. **干净 JRE 17 双击运行**：在无 Maven、仅 JRE 17 的目录双击 `dist/lowcarbon-campus-1.0.0.jar` 与 `dist/启动系统.bat`，确认首次建库、默认管理员登录、SWT/native 库解压正常。
3. **NFR-P-01 性能**：构造 1 万条物品数据集，测启动、检索、保存、CSV 导出；同时观察 EDT 卡顿时长，决定 S-B03 是否升级为确认阻塞。
4. **GUI 走查**：实际打开流转记录、物品市场、管理员后台，观察 `FlowStatus` 英文下拉、分类下拉不刷新、违规下架确认步骤、表格表头排序、错误弹窗文案。
5. **数据库异常**：把数据库设为只读/被占用/磁盘满，验证 S-D04、S-D05、S-D19、S-D20 的实际表现与回滚结果。
6. **日志保留**：按实际日志量估算 1 MB×7 份能否覆盖 7 天；若不能，NFR-L-01 需调整或说明。
7. **个人统计口径**：确认“本人成交数”是否包含买入；当前实现只算卖方。
8. **CSV BR-10 口径**：确认“原数据”是否包含目标 CSV 文件；当前覆盖/截断风险只影响目标文件，不影响数据库。
9. **分类停用语义**：确认停用分类后，已有物品是否仍可检索/编辑/重新上架；当前 publish 校验 ACTIVE，update/relist 只校验存在，搜索不校验分类状态。
10. **AC-07 UML/重构/静态分析材料**：`docs/` 只有需求、题目、模块化、表设计 4 份 docx，未见独立 UML 类图/时序图、重构说明、静态分析报告；需展开 docx 或补充材料后判定。

### 人工决定

| 编号 | 问题 | 影响与建议 |
|---|---|---|
| H01 | S-B04 管理员读接口鉴权是否按阻塞处理 | 当前 UI 无普通用户路径；若课程评审把服务层当安全边界，应补 `requireAdmin` 或把操作者 id 传入读接口。建议至少修 `AdminFrame` 构造器与 `platform()`，读接口按需加守卫。 |
| H02 | S-B03 EDT/耗时提示是否按阻塞处理 | 建议用 `SwingWorker` 包检索、导出、图片加载，并加等待光标/进度；若课程数据量很小，可作为已知限制记录。需实测 1 万条后再定。 |
| H03 | S-B02 违规下架的原因输入是否算“二次确认” | 建议显式加 `UiSupport.confirm` 并在提示中带物品名称；若认为输入框本身即确认，应在 README/验收说明写清。 |
| H04 | S-D11 个人统计成交口径 | 明确“本人成交”是卖出还是买卖都算；当前按卖方，与“本人发布数”口径一致。 |
| H05 | 交付物 3（JUnit 全部测试）与 NFR-Q-01（静态分析）是否纳入本次 245 | 两者不属于交付物 2/4/5，但影响 AC-05/AC-07 与完整项目验收；建议另行安排，不在本轮代码修复中混做。 |
| H06 | S-D22 默认管理员明文凭据 | 课程演示可接受；若要收紧，移除 README/源码/SQL 注释中的明文，改为首次启动生成或强制改密。 |
| H07 | S-D07 CSV 覆盖/截断 | 明确 BR-10 的“原数据”范围；建议导出到临时文件再原子替换，或覆盖前确认。 |
| H08 | S-D12 并发条件更新 | 单机单用户可接受；若要加固，把状态条件写进 `UPDATE ... WHERE id=? AND status=?`，并检查更新行数。 |
| H09 | 日志保留 NFR-L-01 | 采用按天滚动或同时按大小/日期；当前 1 MB×7 份需说明在高日志量下的覆盖窗口。 |
| H10 | sqlite-jdbc 外部坐标 | 在不受屏蔽的环境核对 pom 真实版本；若确为镜像私有坐标，改为公开版本并复验构建。 |

## 后续入口

- **修复顺序**：先处理 S-B01（失败审计）与 S-B02（违规下架确认），再按 H02 决定 S-B03；随后处理 S-B04（读接口鉴权）与 S-D01/D02/D03/D07/D08/D09 等用户可见缺陷；文档类 S-D27、启动脚本 S-D28 在打包前修。
- **回归测试建议**：新增非法流转失败审计断言（查 `operation_log` 的 `FAIL` 行与文件日志）；新增违规下架确认的界面/服务测试；补重复收藏、事务回滚、CSV 转义、类别增删改、卖方评价、自评拒绝等用例；为 `FlowStatus` 下拉与数值排序加轻量 UI 测试或人工走查记录。
- **打包验证**：在干净 `~/.m2` 执行 `mvn clean package`，检查 `dist` 三个副本哈希、Jar `Main-Class`、`schema.sql` 内嵌；在仅 JRE 17 的目录双击运行并完成首次建库/登录。
- **下一轮入口**：提供本报告 + 修复 diff，按本报告编号复验；只重查受影响结论，原处置理由与适用前提仍有效时直接承接。下一轮由调用者启动，不自动重审；最终交付由人工确认放行。

## 计数

- **Standards 轴**：三切片原始 68 条（基座 19、核心 21、界面与测试 28）；按根因合并后，确认阻塞 2 项（S-B01、S-B02）、候选阻塞 1 项（S-B03）、M 级半成品 1 项（S-B04），其余为已确认缺陷、可能缺陷与建议。最严重项：失败操作不写日志（S-B01）与违规下架缺二次确认（S-B02）。
- **Spec 轴**：两路核对 85 行（核心 39、统计后台与交付 46）；缺失 3 项（NFR-Q-01、FR-B-01、FR-REC-01，后两项 C 级选做）、部分 20 项、实现错误 1 项（FlowStatus 本地化；sqlite 坐标经复核降级为待验证）。最严重项：FR-T-06 失败日志（M）与 NFR-Q-01 静态分析缺失（完整项目验收）。
- 两轴不跨轴排名；合并后的已确认阻塞项为 2 项，候选阻塞 1 项，M 级半成品 1 项，待验证 10 项，人工决定 10 项。

---

# 低碳校园资源循环流转桌面系统 代码审查（第 2 轮）

- **审查结论：不通过。** 第 1 轮确认阻塞 S-B02 已修复；S-B01 只修复了接受、拒绝、完成、取消四类状态转换的失败审计，发起意向、评价、注册重名等失败操作仍不写审计，按部分修复保留为阻塞。新增恢复数据库顺序缺陷等已确认问题，交付物与证据链也有缺口。
- **报告状态：** 第 2 轮续审完成；只读审查，未修改源码与文档，未合并、未推送。为满足每轮运行要求，本轮重新执行了测试、打包与 JRE 17 启动复核。
- **审查对象：** 交付物 2（Maven 源码工程）、交付物 4（SQLite 初始化脚本）、交付物 5（可执行 Jar）与 SRS 全部功能、非功能、业务规则、验收标准；按核心与数据层、界面层、测试与交付三片覆盖。

## 适用前提与覆盖

- 固定点：`b8c9fc5`（仓库唯一提交），审查时 `HEAD` 仍为该提交，`git log b8c9fc5..HEAD` 为空。
- 工作区状态：`pom.xml`、`README.md`、`.gitignore`、`src/`、`sql/`、`scripts/` 均未跟踪，没有可用 `git diff`，直接读磁盘文件。审查期间未修改这些文件。
- 可复核快照：`src/`、`sql/`、`scripts/`、`pom.xml`、`README.md`、`.gitignore` 共 128 个文件，按路径排序后逐个 SHA-256 再汇总为 `453001aeb7840547be91a45578c68bd9d0bf8f4687c2728d106521deeba18a92`。本轮重建只改 `target/` 与 `dist/`，未改快照文件。
- 代码规模：主代码 112 个 Java 文件 9,401 行；测试 14 个文件 1,571 行；界面层 4,589 行；核心与数据层 4,768 行。
- 任务要求：SRS SHA-256 `62eca94f07fb27c7eb8b8f345ac999c95e7755eed6e7e2160a929f3536fae964`；实验题目 SHA-256 `b3daec8a1b1fdc79856ddf70834f1bdbb9aefa0fba8306b7c9bd434839fce29d`。两份文件第 1 轮后未变。
- 本轮运行证据：22:25 `mvn -B -Dmaven.repo.local=/tmp/lowcarbon-m2 clean test`，13 个测试类、49 个用例，`Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`；22:26 同一命令执行 `package`，`BUILD SUCCESS`；22:26 用 Temurin JRE 17 以 `-Dlowcarbon.home=C:\ZYS\Workspace\.tmp\review2-run` 启动新的 `dist/lowcarbon-campus-1.0.0.jar`，自动创建 `data/lowcarbon.db` 与按天日志，登录校验输出 `ADMIN_USERNAME=admin`、`ADMIN_ROLE=ADMIN`、`ADMIN_STATUS=正常`、`CATEGORY_COUNT=5`、`USER_COUNT=1`、`ADMIN_LOGIN=OK`。
- 本轮重建产物：`dist/lowcarbon-campus-1.0.0.jar` SHA-256 `91ddf688310191115f70ddbf6e9692c907e3feec999842eb311f4e42c3f0af65`，14,880,783 字节。重建前记录为 `0d115005b39038848e9e6f84bb5deb32f45e2026ae70aff3185cf13674e237b7`。
- 覆盖率：本轮 `target/site/jacoco/jacoco.csv` 按门禁包含范围合计 793/837 行（94.74%），指令 3,663/3,864（94.80%）；同一份 `target/site/jacoco/index.html` 全项目口径为行 1,616/4,636（34.86%）、指令 14,555/21,925（33%）。
- 第 1 轮报告：`code-review/lowcarbon-campus-245.md` 上文。本轮逐项复核 32 项，并核对新增功能与回归。
- 审查限制：界面未做真实点击走查，只读源码与静态截图；JRE 17 版本字符串在本机被环境掩码；SpotBugs 未在 `package` 阶段重跑；1 万条数据性能未复测；恢复数据库的 Windows 文件锁与并发场景未实测。
- 子代理派发：Standards A（核心与数据）、Standards C（测试与交付）、Spec A（核心业务）、Spec B（统计后台与交付）四路返回完整结果；Standards B（界面）运行约 45 分钟、连续 15 分钟无输出，已停止，由主代理按同一底稿完成界面复核。界面结论因此为单路审查，没有第二路独立复核。

## Standards

本轮复核第 1 轮 32 项：已修复 10 项、部分修复 6 项、未修复 16 项、回归 0 项。新增发现按根因合并为 20 组，其中含已确认缺陷 11 组、可能缺陷 6 组、建议 3 组；同一组内可能同时含确认项与建议项。

### 第 1 轮发现处置

| 编号 | 第 1 轮问题 | 本轮状态 | 证据 |
|---|---|---|---|
| S-B01 | 失败操作不写操作日志 | **部分修复（保留阻塞）** | `FlowServiceImpl.executeFlowAction` 已覆盖接受、拒绝、完成、取消；`initiate` 四个失败分支、`ReviewServiceImpl.submit` 的全部失败、`AuthServiceImpl` 注册重名仍不写 `FAIL` 审计；`UiTask.showFailure` 对 `AppException` 只弹窗不写文件日志。 |
| S-B02 | 违规下架缺少二次确认 | 已修复 | `AdminItemPanel.java:119-124` 在原因输入后增加 `UiSupport.confirm`，提示含物品名称。 |
| S-B03 | 数据库、图片、CSV 在 EDT 同步执行 | 已修复 | `UiTask` 覆盖登录、检索、收藏、流转、统计、CSV、图片与管理员查询；`StatsPanel.java:79-84`、`FlowPanel.java:124`、`ItemDetailDialog`、`ItemEditDialog` 均已走后台任务。 |
| S-B04 | 管理员读接口与全平台统计无服务层校验 | 已修复 | `AdminServiceImpl` 全部公开方法先 `requireAdmin`；`StatsServiceImpl.platform` 校验；`AdminFrame` 构造器守卫；`AdminServiceTest.everyOperationRejectsNonAdmin` 覆盖 12 个方法。 |
| S-D01 | `FlowStatus` 下拉英文 | 已修复 | `FlowStatus.toString()` 返回中文 `label`。 |
| S-D02 | 数值列按字符串排序 | 已修复 | 六个表模型覆盖 `getColumnClass`；编号、价格、信用与统计数返回 `Long`/`Double`/`Integer`。 |
| S-D03 | 分类下拉不刷新 | 已修复 | `ItemListPanel` 订阅 `CATEGORY` 事件后重新加载分类并保留原选中项。 |
| S-D04 | `hasReviewed` 异常被吞 | 已修复 | `FlowPanel` 把 `hasReviewed` 放入 `UiTask` 的 `loadData`，异常由统一失败处理，不再静默禁用按钮。 |
| S-D05 | 对话框构造器数据库异常无提示 | 已修复 | 分类、收藏、图片、信用等加载改走 `UiTask`。 |
| S-D06 | 订阅不释放、后台窗口累积 | 部分修复 | `AdminFrame` 现为 `DISPOSE_ON_CLOSE`；`DataChangeBus.subscribe` 返回的 `AutoCloseable` 仍全部丢弃，监听器继续持有已释放面板；每次点击仍 `new AdminFrame`。 |
| S-D07 | CSV 覆盖无确认、截断风险 | 未修复 | `CsvExporter.java:29` 直接 `Files.newBufferedWriter(target, UTF_8)` 截断目标；`StatsPanel.exportCsv` 没有覆盖确认；见 N2-03。 |
| S-D08 | 日志无时间/用户筛选 | 已修复 | `LogPanel` 提供用户与日期输入；`AdminServiceImpl.searchLogs` 接收起止时间并在非法区间时拒绝。 |
| S-D09 | 信用阈值与增减分硬编码 | 已修复 | 阈值与增减分全部从 `credit.threshold.*`、`credit.delta.*` 读取；自定义配置测试仍缺，见 N2-13。 |
| S-D10 | 信用上下限未夹取 0–100 | 未修复 | 策略按配置的 `min`/`max` 夹取，没有把配置值本身夹到 0–100；越界配置会被数据库 `CHECK` 拒绝。 |
| S-D11 | 个人成交数只算卖方 | 未修复（口径待定） | `StatsServiceImpl.personal` 仍只按 `seller_id` 统计完成记录，界面未注明卖方口径；H04 待人工决定。 |
| S-D12 | 事务内无条件 UPDATE | 未修复 | 三处 `updateStatus`/`updateCredit` 仍为 `WHERE id = ?`，不检查影响行数；并发读改写可覆盖。 |
| S-D13 | 服务层不校验调用者身份 | 未修复 | 收藏、个人统计、我的物品、流转列表、评价列表仍信任传入的 `userId`；当前界面没有普通用户越权路径。 |
| S-D14 | LIKE 通配符未转义 | 未修复（判定依赖验收口径） | 三处 DAO 仍拼接 `"%" + keyword.trim() + "%"`；测试用 `_smoke`/`_admin` 反而依赖 `_` 的通配语义。 |
| S-D15 | 负价格/NaN 服务层未拒 | 部分修复 | `validatePrice` 已拒负数、NaN、Infinity；`parseOptionalMoney` 与 `SearchServiceImpl.search` 仍接受 NaN/Infinity；见 N2-04。 |
| S-D16 | 图片路径穿越 | 未修复 | `FileUtil.resolveImage` 只做 `normalize()`，没有 `startsWith(imageDir)` 校验；需篡改数据库才能触发。 |
| S-D17 | CSV 公式注入 | 未修复 | `CsvExporter.escape` 未处理 `= + - @` 前缀；当前导出字段的用户可控面较窄。 |
| S-D18 | schema 按分号切分、初始化无事务 | 未修复 | `SchemaInitializer` 仍 `script.split(";")` 后逐条执行，整份脚本没有事务包裹。 |
| S-D19 | PRAGMA 异常时连接泄漏 | 未修复 | `DatabaseManager.getConnection` 的连接不在 try-with-resources 内，PRAGMA 抛异常时不会关闭。 |
| S-D20 | 启动失败诊断与 EDT | 未修复 | 构造器仍把建目录失败与驱动加载失败统一包装成“初始化 SQLite 驱动失败”；`invokeLater` 内 `LoginFrame` 构造异常没有弹窗。 |
| S-D21 | 嵌套事务无 savepoint | 未修复 | 已有 ThreadLocal 连接时直接复用；当前三个事务调用点都是顶层调用。 |
| S-D22 | 默认管理员明文口令 | 未修复 | `README.md`、`sql/schema.sql` 注释、`ConfigManager` 默认值仍含同一口令；没有首次登录强制改密。 |
| S-D23 | 取消编辑遗留孤儿图片 | 未修复 | 选择文件后立即复制；取消、清除、换图都不删除上一次复制的 UUID 文件。 |
| S-D24 | 管理员下拉无监听器 | 未修复 | `UserManagePanel.statusCombo` 等仍要在改选项后再点“查询/刷新”；`MyItemPanel`、`FlowPanel` 是立即生效。 |
| S-D25 | 测试全局状态与固定用户名 | 部分修复 | `TestSupport` 每个用例删库并重建 schema；`ConfigManager`/`DatabaseManager`/`LogUtil` 单例未复位，`@AfterAll` 未清理系统属性，固定用户名仍在。 |
| S-D26 | `.gitignore` 缺项 | 部分修复 | 已忽略 `dist/`、`*.db`、`*.db-journal`、`*.db-wal`、`*.db-shm`、IDE 与 `.tmp/`；仍缺 `config.properties`、根目录 `*.log`、`.project`、`.classpath`、`.settings/`。 |
| S-D27 | README 与实现不一致 | 部分修复 | 仍写 `logs/app-0.log`、按 1 MB 保留 7 份、`sqlite3 lowcarbon.db`、`ui.font`、`admin.default.password`、端口占用；见 N2-15。 |
| S-D28 | `start.bat` 不校验 Java 版本、通配符取最后一个 jar | 未修复 | 只检查 `java -version` 退出码；`for %%f in (lowcarbon-campus-*.jar)` 取最后一个匹配项。 |

### 已确认阻塞

**S-B01（部分修复，保留为阻塞）失败操作审计覆盖不完整**

- 位置：`src/main/java/com/campus/lowcarbon/service/impl/FlowServiceImpl.java:41-51、172-179`；`service/impl/ReviewServiceImpl.java:40-77`；`service/impl/AuthServiceImpl.java:50-59`；`ui/UiTask.java:155-163`；`src/test/java/com/campus/lowcarbon/ApplicationSmokeTest.java:74-78`；`docs/UML类图，时序图/源码/发起意向→接受→完成流转时序图.puml:53`。
- 现象：`initiate` 对物品不存在、自己发布、非在售、重复意向四个分支直接抛出 `BusinessException`，没有写失败审计；`ReviewServiceImpl.submit` 的评分、状态、权限、重复评价失败都没有 `FAIL` 审计，只有成功审计；`AuthServiceImpl` 注册重名在审计之前抛出；`UiTask` 对 `AppException` 只弹窗，不写文件日志。接受、拒绝、完成、取消四类状态转换已经通过 `executeFlowAction` 捕获 `AppException` 并写 `FAIL`。
- 依据：SRS FR-T-06（M）“非法转换拒绝并记录日志”；FR-L-01、BR-11“关键操作和异常写日志”。
- 核实：逐分支读取源码；`ApplicationSmokeTest` 只断言 `FLOW_ACCEPT` 的 `FAIL` 记录，没有覆盖 `FLOW_INITIATE` 或 `REVIEW_SUBMIT`；时序图明确画出 `audit(FLOW_INITIATE, FAIL, 原因)`，`docs/UML一致性核对.md` 称调用链一致，与实际实现不符。
- 结论：保留为阻塞，范围从第 1 轮的“全部失败操作”缩小到“发起意向、评价、注册重名等未覆盖的失败操作”。

### 新增发现

| 编号 | 位置 | 发现 | 依据/证据 | 严重度 | 来源 |
|---|---|---|---|---|---|
| N2-01 | `service/impl/AdminServiceImpl.java:274-286` | 恢复流程先 `Files.move(temp, dbFile, REPLACE_EXISTING)`，再 `verifyDatabaseFile(dbFile)`；最终校验失败时旧库已经被替换，catch 只写失败审计并抛 `AppException` | FR-B-01、NFR-R-01；源码顺序确认；该分支没有测试 | 已确认缺陷（数据安全） | A-27 |
| N2-02 | `sql/schema.sql:162-174`；`db/SchemaInitializer.java:67-72`；`config/ConfigManager.java:30`；`README.md:137` | schema 先插入固定管理员，`ensureDefaultAdmin` 发现用户名存在就返回；新建库时 `admin.default.password` 不会生效，README 仍把它列为可覆盖项 | FR-U-07、README 契约；新建库的管理员口令来自 schema 的固定哈希 | 已确认缺陷 | A-35、C-14、S-D22 |
| N2-03 | `util/CsvExporter.java:29`；`ui/panel/StatsPanel.java:97-114` | 导出直接截断目标文件，写入中途失败会破坏原文件；保存对话框没有覆盖确认 | BR-10、FR-G-05；`newBufferedWriter` 默认截断，`JFileChooser` 没有确认步骤 | 已确认缺陷 | A-17、S-D07 |
| N2-04 | `util/Validator.java:133-146`；`service/impl/SearchServiceImpl.java:32-39` | `parseOptionalMoney` 只拒绝负值，`NaN`/`Infinity` 通过；服务层搜索不拒绝负值、NaN、Infinity | FR-S-02、BR-03；`Double.parseDouble("NaN")` 通过，NaN 会作为绑定参数送入 DAO | 已确认缺陷 | A-07、S-D15 |
| N2-05 | `pattern/DefaultCreditStrategy.java:25-35、63`；`service/impl/AuthServiceImpl.java:66` | 配置的 `credit.min`/`credit.max`/`credit.default` 没有夹到 0–100；越界配置会被数据库 `CHECK` 拒绝，评价事务回滚或注册失败 | FR-R-02、BR-07；默认配置不触发 | 已确认缺陷 | A-03、S-D10 |
| N2-06 | `dao/impl/JdbcItemDao.java:127-130`；`dao/impl/JdbcFlowRecordDao.java:90-95`；`dao/impl/JdbcUserDao.java:65-68` | 事务内状态与信用更新仍是无条件 `WHERE id = ?`，不检查影响行数；并发读改写可能覆盖 | NFR-R-01、BR-05；桌面单用户场景概率低 | 已确认缺陷 | A-04、S-D12 |
| N2-07 | `service/impl/RecommendServiceImpl.java:80-89`；`ui/panel/RecommendPanel.java:40-47` | 推荐只用收藏与已完成流转，没有浏览记录表或浏览事件；面板只有统一说明，没有逐条推荐理由 | FR-REC-01“基于浏览、收藏、成交”“推荐结果可解释”；全仓库没有浏览表 | 已确认缺陷（C 级部分实现） | A-22、A-25 |
| N2-08 | `service/impl/RecommendServiceImpl.java:55-77、120-131` | 对每条历史记录单独 `findById` 形成 N+1；候选集全量查回内存打分；标签按 `[,，、;；\s]+` 切分，入库只按 `[,，]` 切分 | NFR-P-01、FR-REC-01；1 万条数据下的推荐耗时未实测 | 建议 | A-23、A-24、A-26 |
| N2-09 | `service/impl/AdminServiceImpl.java:241-244、279-282`；`db/DatabaseManager.java:60-73` | 恢复只复制主库，不清理 `-journal`/`-wal`/`-shm`；校验只做 `integrity_check` 与 `user` 表存在性，不含其余 7 张表；临时文件名可预测 | FR-B-01、NFR-D-01；`AdminFrame.java:249-252` 对备份目标已有覆盖确认，A-30 中“备份目标无确认”的表述不成立 | 可能缺陷 | A-28、A-29、A-30（修正） |
| N2-10 | `service/impl/AbstractService.java:30-42`；`util/LogUtil.java:45-48、71-156`；`config/ConfigManager.java:79-87` | 审计在事务内 `publish(LOG)`，监听器可能看到最终回滚的日志；日志滚动零测试；`log.level=WARN` 会触发 `Level.parse` 异常；配置数值解析异常不含键名；原因换行可注入日志行 | FR-L-01、NFR-L-01、NFR-R-01 | 可能缺陷/建议 | A-31、A-32、A-33、A-34、A-36 |
| N2-11 | `pom.xml:78-112`；`docs/覆盖率报告/index.html`；`docs/测试报告.md:46-56` | `report` 执行没有 `<includes>`，归档页面是全项目 34.86%；文档把过滤后的 793/837（94.74%）作为该页面入口；门禁也没有纳入 DAO | NFR-T-01、AC-05；`pom.xml` 的 `check` 有 includes，`report` 没有 | 已确认缺陷（证据口径） | C-05、C-06 |
| N2-12 | `docs/测试报告.md:60、64`；`docs/界面美化进度.md:25、69`；`docs/静态分析报告/spotbugs.html:84` | HTML 写 6,452 行，文档写 6,448；文档把 61 条统一写成 `EI_EXPOSE_REP`，实际 11 条 `EI_EXPOSE_REP` 与 50 条 `EI_EXPOSE_REP2`；SpotBugs 只绑 `verify` 的 `spotbugs`，没有 `check` 或 `failOnError` | NFR-Q-01；报告总数 66 一致 | 已确认缺陷（文档）/建议（门禁） | C-07、C-08 |
| N2-13 | `src/test/java/com/campus/lowcarbon/TestSupport.java:20-45`；`ApplicationSmokeTest.java:104`；`AdminServiceTest.java:100`；`DefaultCreditStrategyTest.java:19-40` | `prepared` 只在 JVM 首次删除 `target/test-home`；单例未复位；固定用户名；测试用 `_smoke`/`_admin` 依赖 `_` 通配；信用策略测试只覆盖默认配置，文档却称覆盖“非法配置” | NFR-T-01、AC-05；并行执行会共享并删除同一个数据库 | 可能缺陷/建议 | C-01、C-02、C-04 |
| N2-14 | `scripts/start.bat:4、10-15` | 只检查 `java -version` 退出码，Java 8 也能通过；通配符循环取最后一个匹配 jar | NFR-Port-01、AC-06 | 已确认缺陷 | C-09、C-10、S-D28 |
| N2-15 | `dist/data/lowcarbon.db`；`dist/logs/app-0.log`；`README.md:30-31、60、114-137`；登录时序图 | `dist` 带 18:37 的旧库与日志，jar 为 22:26，`antrun` 不清理；README 仍写集成冒烟测试、`logs/app-0.log`、按 1 MB 保留 7 份、`sqlite3 lowcarbon.db`、`ui.font`、端口占用；登录时序图画“按角色直接打开 AdminFrame”，实际 `LoginFrame` 只打开 `MainFrame` | AC-06、AC-08、LAB 6；文件时间与源码确认 | 已确认缺陷（交付卫生/文档） | C-11、C-13、C-15、C-16、S-D27 |
| N2-16 | `.gitignore:1-13` | 缺 `config.properties`、根目录 `*.log`、`.project`、`.classpath`、`.settings/`；README 让用户在 jar 目录创建可含管理员口令的配置 | BR-01、NFR-S-01；误提交凭据风险 | 可能缺陷 | C-12、S-D26 |
| N2-17 | `ui/MainFrame.java:74、367-369`；`ui/panel/StatsPanel.java:54`；`ui/panel/ItemListPanel.java:44`；`ui/panel/admin/UserManagePanel.java:45-55` | `subscribe` 返回值仍丢弃，监听器持有已释放面板；每次打开后台都新建 `AdminFrame`；管理员状态下拉没有监听器 | 观察者生命周期、FR-G-04 | 可能缺陷/建议 | S-D06、S-D24 |
| N2-18 | `service/impl/SearchServiceImpl.java:46-76`；`util/FileUtil.java:51-57`；`util/CsvExporter.java:56-65`；`dao/impl/JdbcItemDao.java:166-175` | 服务层仍信任传入的 `userId`；图片路径没有目录包含校验；CSV 没有公式前缀转义；LIKE 通配符未转义 | FR-U-03、NFR-S-01、FR-S-02；当前界面没有越权路径，路径穿越需篡改数据库 | 建议 | S-D13、S-D16、S-D17、S-D14 |
| N2-19 | `app/Main.java:24-45`；`db/DatabaseManager.java:28-36`；各 DAO | 启动失败统一包装成“初始化 SQLite 驱动失败”；死代码与 `ConfigDao`/`app_config` 第二套配置源仍在 | NFR-M-01、NFR-R-01；清单见 A-14 | 建议 | S-D20、A-14 |
| N2-20 | `service/impl/StatsServiceImpl.java:43-45、80、102-103`；`ui/panel/StatsPanel.java:54` | 个人成交/交换只算卖方，买方完成的记录不计；界面只写“成交数按已完成流转记录计”，没有写卖方口径 | FR-ST-01、BR-09；H04 待人工决定 | 可能缺陷（口径） | S-D11、A-18、Q-01 |

### 坏味道

第 1 轮合并的坏味道仍然存在：死代码与 `app_config` 第二套配置源、`DaoFactory` 硬编码装配的 Middle Man、关键字 `%` 包裹与原因校验的重复代码、`AdminServiceImpl` 与 `JdbcItemDao` 的 Divergent Change、`StatsServiceImpl.build` 的 Data Clumps、`FlowTableModel(boolean)` 与 `StatsPanel(context, boolean)` 的 Mysterious Name。新增功能没有引入新的结构性问题，推荐服务与备份恢复的分层位置基本合理。

## Spec

### 第 1 轮缺失与部分项处置

| 编号 | 第 1 轮判定 | 本轮判定 | 证据 |
|---|---|---|---|
| NFR-Q-01 静态分析 | 缺失 | 已实现 | `pom.xml` 配置 SpotBugs 4.8.6，绑定 `verify`，`effort=Max`、`threshold=Medium`，HTML 报告 66 条；未进入默认 `package` 构建，也没有失败门禁，见 N2-12。 |
| FR-B-01 数据备份恢复 | 缺失 | 已实现 | `AdminServiceImpl` 使用 `VACUUM INTO`、临时文件、完整性检查、恢复前校验、两次确认与恢复后回登录页；`AdminServiceTest.backupAndRestoreRoundTrip` 覆盖往返。残留 N2-01、N2-09。 |
| FR-REC-01 智能推荐 | 缺失 | 部分实现 | 收藏权重 1、完成权重 2、分类 ×3、标签 ×2、排除本人与历史、TopN 1–50；缺浏览信号与逐条解释。 |
| FR-U-03 角色权限 | 部分 | 已实现 | 管理员读接口全部 `requireAdmin`，`StatsServiceImpl.platform` 校验，`AdminFrame` 构造器守卫；普通用户界面路径仍不存在。S-D13 的纵深防御缺口保留。 |
| FR-T-06 状态机校验与日志 | 部分 | 已实现（核心） | 接受、拒绝、完成、取消的失败已写 `FAIL` 审计；发起意向与评价的早期失败仍未记录。 |
| FR-S-03 排序 | 部分 | 已实现 | 表头数值列按数值类型排序；下拉排序仍走 `ItemSort` 白名单。 |
| FR-R-04 默认信用规则 | 部分 | 已实现 | 阈值、增减分、窗口与上下限均从配置读取；自定义配置测试与文档仍缺。 |
| FR-A-06 操作日志查看 | 部分 | 已实现 | 关键词、用户、起止时间与条数限制均可筛选。 |
| FR-ST-01 个人统计 | 已实现（口径待定） | 部分实现 | 成交/交换只按卖方统计，买方完成记录不计；界面未注明口径，H04 待人工决定。 |
| FR-L-01 关键操作日志 | 部分 | 部分实现 | 成功操作与更多失败分支有日志；评价失败、注册重名、发起意向早期失败仍不写审计；`UiTask` 对 `AppException` 不写文件日志。 |
| FR-G-04 事件驱动与耗时提示 | 部分 | 已实现 | `UiTask` 统一后台任务、等待光标、忙碌状态与失败弹窗。 |
| FR-G-05 界面规范 | 部分 | 已实现 | `FlowStatus` 中文化，违规下架增加二次确认；界面未做真实点击走查。 |
| FR-ST-05 CSV 导出 | 已实现 | 已实现 | UTF-8 BOM、转义、路径选择与异常提示齐全；目标文件截断风险见 N2-03。 |
| NFR-S-01 安全 | 部分 | 部分实现 | 管理员读接口鉴权已补；图片路径穿越、CSV 公式注入、LIKE 通配符仍未修复。 |
| AC-05 测试质量 | 部分 | 已实现 | 49 个用例全部通过，覆盖率 94.74%；测试隔离、覆盖率归档口径与文档描述有缺口。 |
| AC-06 打包部署 | 部分/待验证 | 已实现 | 本轮 JRE 17 首次建库与管理员登录通过；`dist` 残留旧运行数据，`start.bat` 健壮性不足。 |
| AC-07 设计质量 | 部分 | 已实现 | 九张 UML 与源文件、重构说明、分层与模式、SpotBugs 报告齐全；登录时序图与代码不一致。 |
| AC-08 交付物 | 部分 | 部分实现 | 源码、脚本、Jar、部署说明、测试报告存在；小组工作记录、分工说明、PPT、视频缺失，课程设计报告未整合。 |
| LAB 1 课程设计报告 | 部分 | 部分实现 | `docs/` 有分散材料，没有覆盖全部章节的整合报告。 |
| LAB 6 部署使用说明 | 部分 | 部分实现 | README 仍有日志、数据库路径、管理员口令、`ui.font` 与端口占用的过期说明。 |
| LAB 7 小组工作记录 | 缺失 | 缺失 | 没有提交记录截图、次数统计与分工说明；`git log` 只有一个提交、一个作者。 |
| LAB 8 演示 PPT 和视频 | 缺失 | 缺失 | 全仓库没有 `.pptx`、`.ppt`、`.mp4` 等演示文件。 |

### 判定统计

- 核心业务 40 条：39 条已实现（其中 FR-ST-01 为卖方口径、待人工确认），1 条部分实现（FR-REC-01），0 条缺失，0 条实现错误。
- 统计后台与交付 49 条：39 条已实现、8 条部分实现、2 条缺失（LAB 7、LAB 8）。部分项为 FR-ST-01、FR-L-01、FR-REC-01、BR-11、NFR-S-01、AC-08、LAB 1、LAB 6。
- 交付证据核对 9 行（Q-50 至 Q-58）：测试与覆盖率数字、SpotBugs 总数、性能原始输出、UML 文件基本自洽；偏差集中在 SpotBugs 行数与告警类型、JRE 17 证据链、README 与 `dist`。
- 新 Spec 阻塞：0 项。残余集中在 FR-ST-01 口径、FR-L-01/BR-11 失败日志、FR-REC-01 浏览信号、NFR-S-01 安全加固与 AC-08/LAB 6/7/8 交付物。

## 核实与深入检查

- **派发与回执**：Standards A、Standards C、Spec A、Spec B 四路返回完整结果；Standards B 运行约 45 分钟无输出，停止后由主代理完成界面复核。没有子代理写文件，没有唯一写入者冲突。
- **S-B01 核实**：主代理逐分支读 `FlowServiceImpl.initiate`、`executeFlowAction`、`ReviewServiceImpl.submit`、`AuthServiceImpl.register` 与 `UiTask.showFailure`，确认接受、拒绝、完成、取消已覆盖，发起意向与评价未覆盖；`ApplicationSmokeTest` 只查 `FLOW_ACCEPT` 的 `FAIL` 行；时序图画出 `FLOW_INITIATE` 失败审计，与代码不一致。保留阻塞。
- **S-B02 核实**：`AdminItemPanel.java:119-124` 在原因输入非空后调用 `UiSupport.confirm`，提示包含物品名称与“进行中流转将被取消”。第 1 轮阻塞已修复。
- **S-B03 核实**：全仓检索 `UiTask` 调用点，登录、注册、检索、收藏、意向、流转、统计、CSV、图片、用户与类别管理均走后台任务；`StatsPanel` 的刷新与导出、`FlowPanel` 的加载与五种动作、`ItemDetailDialog` 的图片与收藏都在 `UiTask` 内。未发现事件回调中残留的同步服务调用。
- **S-B04 核实**：`AdminServiceImpl` 的公开方法逐一调用 `requireAdmin`，`StatsServiceImpl.platform` 也校验；`AdminFrame` 构造器对非管理员抛 `BusinessException`；测试覆盖 12 个方法的非管理员拒绝。
- **N2-01 核实**：`AdminServiceImpl.restoreDatabase` 的顺序是校验源文件、复制临时文件、校验临时文件、`Files.move(..., REPLACE_EXISTING)`、再校验目标文件；最终校验失败时旧库已被替换，catch 只写失败审计。确认。
- **N2-02 核实**：`schema.sql` 用固定盐与哈希插入 `admin`，`ensureDefaultAdmin` 先查用户名，存在即返回；新建库实测管理员来自 schema。确认 `config.properties` 的 `admin.default.password` 在首次建库时无效。
- **N2-03 核实**：`CsvExporter.exportStats` 直接 `Files.newBufferedWriter(target, UTF_8)`；`StatsPanel.exportCsv` 的 `JFileChooser` 没有覆盖确认。确认。
- **N2-04 核实**：`Validator.parseOptionalMoney` 只判断 `value < 0`，`Double.parseDouble("NaN")` 与 `"Infinity"` 都能通过；`SearchServiceImpl.search` 只校验 `min > max`。确认。
- **N2-11 核实**：`pom.xml` 的 `report` 执行没有 `<includes>`，`check-core-coverage` 有；本轮 `target/site/jacoco/index.html` 全项目为 34.86%，过滤后的 `jacoco.csv` 为 94.74%。确认口径不一致。
- **N2-14 核实**：`scripts/start.bat` 只执行 `java -version >nul 2>&1` 并检查退出码；通配符循环覆盖 `JAR` 变量，最终取最后一个匹配项。确认。
- **N2-15 核实**：`dist/data/lowcarbon.db` 与 `dist/logs/app-0.log` 时间为 18:37，jar 为 22:26；`antrun` 只 `mkdir`/`copy`；`README.md` 的测试、日志、数据库路径与配置说明仍与实现不一致；登录时序图写“按角色打开 MainFrame / AdminFrame”，`LoginFrame` 实际只创建 `MainFrame`。确认。
- **对子代理结论的修正**：A-30 称“备份目标已存在时直接覆盖，没有二次确认”，与 `AdminFrame.java:249-252` 不符，该确认存在；保留的只是临时文件 `.tmp` 的无提示删除/覆盖。A-27、A-35、A-17、A-07、A-03、A-04、A-22 经主代理读源码确认。
- **本轮复跑**：22:25 `clean test` 49 个用例全部通过；22:26 `package` 成功；22:26 JRE 17 首次建库与管理员登录通过。覆盖率过滤后仍为 793/837（94.74%）。重建后 jar 哈希变为 `91ddf688...`，`docs/测试报告.md` 仍记录旧的 `0d115005...`，这是证据链需要同步的地方，不是代码回归。
- **已复核并排除的误报**：`UiSupport.selected` 使用 `convertRowIndexToModel`，排序后不会选错行；DAO 查询与更新使用 try-with-resources，唯一失败路径是 `DatabaseManager` 的 PRAGMA 连接泄漏；评价与信用更新、完成与物品状态、接受与锁定、违规下架与取消流转都在事务内；SQL 全部使用 `PreparedStatement`，`orderBy` 走 `ItemSort` 白名单。

## 待验证与人工决定

### 待验证

1. **界面真实点击走查**：违规下架的二次确认、恢复数据库的两次确认、表头数值排序、分类下拉刷新、推荐面板、日志筛选、错误弹窗。当前只有源码与静态截图，Robot 截屏在该环境为黑屏。
2. **JRE 17 证据链**：`first-run-jar`/`first-run-bat` 中的 jar 哈希是 `ab995061...`，不是当前 `dist` 的哈希；`final-run` 有当前构建的建库与登录记录，但测试报告没有列入证据表，也没有保留启动 jar 的路径。本轮新产物哈希为 `91ddf688...`，报告仍写 `0d115005...`，需要统一。
3. **SpotBugs**：本轮未在 `package` 阶段重跑；报告来自 20:40 的 `verify` 执行，插件坐标在本机显示为掩码；文档的 6,448 行与 HTML 的 6,452 行需要以 HTML 为准统一。
4. **性能**：本轮未复测；1 万条数据的推荐 N+1 与全量扫描没有耗时数据；JRE 17/NTFS 下的绝对耗时未测。
5. **恢复并发与 Windows 文件锁**：恢复时其他连接占用数据库、旁文件回放、最终校验失败的实际表现未实测。
6. **日志滚动**：跨天切换、单日 1 MB×5、7 天清理与 UTF-8 中文写入没有自动化或运行验证。
7. **自定义配置**：`admin.default.password` 修复后首次建库、`credit.min/max` 越界、`log.level=WARN`、非法数值配置的实际提示未验证。
8. **测试并行**：启用 JUnit 并行执行时，固定用户名与共享 `target/test-home` 是否冲突未验证。
9. **交付物**：LAB 7 的提交记录截图、次数统计、分工说明，LAB 8 的 PPT 与视频，LAB 1 的整合报告均未见。
10. **个人统计口径**：本人成交数是否包含买入，仍需产品确认。

### 人工决定

| 编号 | 问题 | 影响与建议 |
|---|---|---|
| H04 | FR-ST-01“本人成交数”按卖方还是买卖双方 | 当前按卖方，与“本人发布数”口径一致；若课程要求“本人参与”，需改统计 SQL 并补测试。 |
| H07 | BR-10“导出失败不得破坏原数据”是否包含目标 CSV 文件 | 当前只保证数据库不被修改，目标文件会被截断；建议改为临时文件加原子替换，或明确口径。 |
| H06 | 默认管理员明文口令是否保留 | 当前 README、schema 注释与配置默认值含同一口令，且首次登录不强制改密；课程演示可接受，交付前建议移除明文并改为首次启动生成或强制改密。 |
| H11 | S-B01 残余失败审计是否按阻塞处理 | 接受、拒绝、完成、取消已覆盖；发起意向、评价、注册重名仍未记录。若课程按 FR-L-01 严格验收，保留阻塞；若只要求状态转换日志，可降级为已确认缺陷。 |
| H12 | AC-08/LAB 7/8 是否属于本轮范围 | 工作记录、分工、PPT、视频缺失，影响课程交付；代码审查无法补齐，需要小组提供材料。 |
| H13 | N2-01 恢复顺序是否立即修 | 建议先把当前库备份到同目录临时文件，校验新文件通过后再替换，失败时恢复旧库；该分支当前无测试。 |
| H14 | NFR-S-01 的路径穿越、CSV 公式、LIKE 通配是否按阻塞处理 | 三者当前都需要篡改数据库、管理员恶意分类名或特定关键词才能触发，风险低于权限绕过；建议至少修 CSV 公式前缀与图片目录包含校验。 |
| H15 | 覆盖率门禁是否纳入 DAO、SpotBugs 是否加失败门禁 | NFR-T-01 明确要求覆盖 DAO，当前门禁未纳入；SpotBugs 只在 `verify` 生成报告，普通 `package` 不执行。建议纳入并补测试。 |
| H16 | README 与 `dist` 的清理是否在交付前完成 | `dist` 带旧库与日志，README 有过期说明；建议交付前清理 `dist/data`、`dist/logs` 并同步文档。 |
| H17 | 测试隔离是否修到可并行 | 当前串行可过；若课程要求并行或增加测试类，需要复位单例、清理系统属性并去掉固定用户名。 |

## 后续入口

- **修复顺序**：先补 S-B01 残余失败审计（发起意向、评价、注册重名）与 `UiTask` 的 `AppException` 文件日志；再修 N2-01 恢复顺序、N2-02 管理员口令配置、N2-03 CSV 原子写入、N2-04 NaN/Infinity、N2-05 信用上下限夹取；随后处理 N2-11/N2-12 证据口径、N2-14 启动脚本、N2-15 `dist` 与 README。
- **回归测试建议**：新增 `FLOW_INITIATE`、`REVIEW_SUBMIT`、注册重名的失败审计断言；新增恢复最终校验失败时旧库仍可用的用例；新增 CSV 覆盖失败、NaN/Infinity 筛选、自定义信用配置、`credit.min/max` 越界、`log.level=WARN` 的用例；为测试隔离增加单例复位与 `@AfterAll` 清理。
- **打包验证**：修复后重新执行 `mvn -B -Dmaven.repo.local=/tmp/lowcarbon-m2 clean test`、`package` 与 JRE 17 首次运行；重新计算 jar 哈希并更新 `docs/测试报告.md` 的证据表，把 `final-run` 与本轮新产物列入。
- **下一轮入口**：提供本报告与修复差异，按编号复验；只重查受变化影响的结论，原处置理由与适用前提仍有效时直接承接。下一轮由调用者启动，不自动重审；最终交付由人工确认放行。

## 计数

- **Standards 轴**：复核第 1 轮 32 项，已修复 10 项、部分修复 6 项、未修复 16 项、回归 0 项；新增 20 组，其中含已确认缺陷 11 组、可能缺陷 6 组、建议 3 组。最严重项：S-B01 残余失败审计、N2-01 恢复顺序、N2-02 管理员默认口令配置无效。
- **Spec 轴**：两片合计 89 行判定（核心业务 40、统计后台与交付 49），按编号去重后核心 39 条已实现、1 条部分实现，交付 39 条已实现、8 条部分实现、2 条缺失；新 Spec 阻塞 0 项。最严重项：FR-L-01/BR-11 失败日志不完整、AC-08/LAB 7/8 缺失、FR-REC-01 部分实现。
- 两轴不跨轴排名；合并后的已确认阻塞项为 1 项（S-B01，范围缩小），新增已确认缺陷 11 组，可能缺陷 6 组，建议 3 组，待验证 10 项，人工决定 10 项。

---

# 第 3 轮复验（2026-12-10）

- **复验结论：第 2 轮遗留的四项已处理。** N2-07、N2-09、N2-17 关闭；N2-13 以显式串行执行、去除 LIKE 通配依赖、补齐信用配置用例处理，单例复位仍未实现，开启并行前需要补。
- **复验范围**：只复核 N2-07、N2-09、N2-13、N2-17 与交付物 2/3/4/5；不重审第 2 轮全量结论。H12 的 LAB 7/8 工作记录、PPT 与视频不在代码审查范围，仍需小组提供。
- **N2-07 关闭**：新增 `item_view` 表、`ItemViewDao` 与 `JdbcItemViewDao`；`ItemDetailDialog` 构造时统一调用 `SearchService.recordView`，所有详情入口都会记录浏览。推荐分数改为收藏 1 分、完成流转 2 分、浏览按次数计 1 分且单物品上限 3 分，分类权重 ×3、标签权重 ×2。`Recommendation` 携带得分与理由，理由按最强来源写「你浏览过／收藏过／成交过同类物品「分类」」并列出匹配标签；`RecommendTableModel` 新增「推荐理由」列。`RecommendServiceTest` 覆盖收藏、完成、浏览排序、逐条理由、重复浏览提升权重、排除历史、空历史与下架候选。
- **N2-09 关闭**：`DatabaseManager.verifyDatabaseFile` 在 `integrity_check` 后核对 9 张必需表，再执行 `foreign_key_check`；新增 `checkpoint()` 在替换前执行 `PRAGMA wal_checkpoint(TRUNCATE)`。备份临时名改为 UUID；恢复临时文件与安全副本改用 `Files.createTempFile` 随机名；替换与回滚前都删除 `-wal`、`-shm`、`-journal` 旁路文件。`AdminServiceTest` 新增「缺表备份被拒绝且当前库仍可用」断言。
- **N2-13 处理**：新增 `src/test/resources/junit-platform.properties` 显式关闭并行；`TestSupport` 注明用例共用 SQLite 文件且串行执行；`AdminServiceTest`、`ApplicationSmokeTest` 的用户名去掉 `_`，搜索词不再依赖 LIKE 通配；`DefaultCreditStrategy` 支持注入包私有 `Rule`，用例覆盖自定义阈值与增减分、越界夹取、非法上下限与非法阈值。
- **N2-17 关闭**：新增 `DataChangeBinder`，按 `DISPLAYABILITY_CHANGED` 订阅与退订，10 个业务与管理面板全部改用；`MainFrame` 保存总线订阅并在窗口关闭时关闭，`AdminFrame` 缓存复用并在再次打开时刷新；`UserManagePanel` 的状态下拉增加监听，切换后立即重新加载。
- **运行证据**：2026-12-10 09:38 `mvn -B -Dmaven.repo.local=/tmp/lowcarbon-m2 clean test` 运行 14 个测试类、58 个用例，`Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`；JaCoCo 门禁通过，行覆盖 916/971（94.34%），指令 4308/4539（94.91%）。09:39 `mvn package` 成功，`dist/lowcarbon-campus-1.0.0.jar` SHA-256 为 `596494320798404abae0901f3e6d35ef17b92a9fffc4cd52760cf291beff6f28`。09:40 用 Temurin JRE 17 从全新目录启动该 jar，自动建库（118,784 字节），登录校验返回 `ADMIN_LOGIN=OK`；09:49 在 `dist` 副本目录内直接运行 jar（等价双击），在 jar 同目录建库并再次返回 `ADMIN_LOGIN=OK`。09:42 在 JDK 21 下重跑 SpotBugs，68 条告警（1 高、67 中）；`DefaultCreditStrategy` 改为 `final` 后其 `CT_CONSTRUCTOR_THROW` 已消除，剩余 1 条在 `AdminFrame`。
- **仍待验证**：界面真实点击走查、Windows NTFS 下的性能、恢复并发与 Windows 文件锁、日志滚动、启用 JUnit 并行后的单例隔离；H12 的 LAB 7/8 材料。

---

# 第 4 轮复验（2026-12-10）

- **复验结论：不通过。** 第 3 轮记录的四项处置都已落到代码（N2-13 按显式串行处理，单例复位未实现），但复验确认 3 项阻塞：卖方成交信号在推荐中被过滤掉、恢复数据库的失败路径可能删除唯一旧库副本、详情对话框在 Swing 事件调度线程同步写浏览记录。另有推荐页不随浏览刷新、管理后台复用残留、旧备份兼容性与文档/证据链问题。仓库当前只跟踪 `README.md` 初始提交，源码尚未入库；本结论对应磁盘上的工作区快照。
- **复验范围：** 只复核 N2-07、N2-09、N2-13、N2-17 与交付物 2/3/4/5；不重审第 2 轮全量结论，历史结论仍按原报告承接。H12 的 LAB 7/8 工作记录、PPT 与视频不在代码审查范围。
- **审查状态：** `HEAD` 为 `b8c9fc5`（Initial commit，仅跟踪 `README.md`）；`src/`、`sql/`、`scripts/`、`docs/`、`code-review/`、`pom.xml` 与 `.gitignore` 均未跟踪，`README.md` 有未提交修改。因此本轮不能按提交差异复核，结论基于磁盘快照；快照（`pom.xml`、`README.md`、`.gitignore`、`src/`、`sql/`、`scripts/`，共 138 个文件）排序后 SHA-256 为 `8b778f574fe6f0664b433275241af4bbf5a06c380efc12ef98c07d095ae9d339`。本轮未修改源码、SQL 与文档，只新增本报告与 `.tmp` 下的验证脚本和输出；`mvn package` 重建了 `target` 与 `dist` 的 Jar，产物哈希随构建时间变化。未提交、未推送。

## 第 3 轮四项复验

| 编号 | 第 3 轮记录 | 本轮判定 | 依据 |
|---|---|---|---|
| N2-07 推荐与浏览 | 已关闭 | **部分，保留阻塞** | 浏览表、DAO、推荐理由与界面列都已落地；卖方成交信号被 `ownerId == userId` 过滤，详情入口仍在事件调度线程同步写库，浏览后推荐页不自动刷新。 |
| N2-09 恢复校验 | 已关闭 | **不通过，保留阻塞** | 9 张表校验、随机临时名与旁路清理都已加入；检查点未检查 `busy` 结果，旁路删除失败被静默忽略，回滚失败后安全副本仍会被 `finally` 删除。 |
| N2-13 测试隔离 | 已处理，单例复位未实现 | **关闭（按记录范围）** | `junit-platform.properties` 显式关闭并行；测试用户名与搜索词不再依赖 `_` 通配；信用策略的自定义、越界与非法阈值都有真实断言。单例复位仍未实现，开启并行前需要补。 |
| N2-17 订阅生命周期 | 已关闭 | **部分** | `DataChangeBinder` 与 `MainFrame` 总线释放已落地；`AdminFrame` 复用后状态标签不再注册，重开时只刷新当前页签，其余页签保持旧数据。 |

## 已确认阻塞

### R4-B01 卖方成交信号在推荐中被过滤

- 位置：`src/main/java/com/campus/lowcarbon/service/impl/RecommendServiceImpl.java:93-94、106-109`。
- 现象：`collectProfile` 同时收集买方与卖方的已完成流转，但遍历历史物品时统一执行 `historyItem.getOwnerId() == userId` 跳过。卖方成交的物品，所有者必然是卖方本人，因此卖方侧的完成记录全部被跳过；买方成交的物品所有者是对方，才会进入推荐画像。
- 实测：`alice` 发布数码物品并卖给 `bob`，`carol` 发布同分类同标签候选；`recommend(alice)` 返回 0 条，`recommend(bob)` 返回 1 条。结果保存在 `C:\ZYS\Workspace\.tmp\seller-check\result.txt`，复现类是 `.tmp/seller-check/SellerSignalCheck.java`。
- 依据：SRS FR-REC-01 要求推荐依据包含成交历史；`docs/代码重构说明.md:101` 与 `docs/界面美化进度.md:54` 都写明“完成流转计 2 分”，没有限定买方。
- 影响：只通过卖出完成流转的用户得不到任何成交信号；课程演示如果只走买方视角，现有测试不会暴露。
- 修法：历史画像只对浏览与收藏跳过本人发布的物品，成交来源不按当前所有者跳过；候选集仍按 `candidate.getOwnerId() == userId` 排除本人物品。补一个卖方成交用例，断言同分类候选进入结果且理由为“你成交过同类物品”。

### R4-B02 恢复数据库的失败路径可能删除唯一旧库副本

- 位置：`src/main/java/com/campus/lowcarbon/service/impl/AdminServiceImpl.java:294-305、311-322、325-339`；`src/main/java/com/campus/lowcarbon/db/DatabaseManager.java:67-74`。
- 现象一：替换后复检失败，回滚 `Files.move(safety, dbFile)` 如果抛出 `IOException`，该异常直接穿出内部 `catch`，`safety` 仍非空，外层 `finally` 执行 `deleteQuietly(safety)`，唯一旧库副本被删除，而当前文件已经是新库。
- 现象二：`Files.move(temp, dbFile)` 自身失败时不会进入回滚分支，外层 `catch (IOException)` 只写失败审计，`finally` 同样删除 `safety`；如果目标文件已被部分替换，旧库只剩这个副本。
- 现象三：`DatabaseManager.checkpoint()` 执行 `PRAGMA wal_checkpoint(TRUNCATE)` 但不读取返回的 `busy`。实测在另一个连接持有读事务时返回 `(1, 3, 3)`，`-wal` 仍为 12,392 字节；随后 `deleteSidecars` 用 `deleteQuietly` 只记录日志，替换主库后旧预写日志可能被回放。测试脚本与输出在 `C:\ZYS\Workspace\.tmp\checkpoint_busy.py`、`checkpoint_busy.txt`（SQLite 3.46.1，应用内置版本在本机输出中被掩码）。
- 依据：SRS FR-B-01、NFR-D-01；第 3 轮 N2-09 的修复目标就是“替换失败时旧库仍可用”，当前实现没有覆盖回滚自身失败与旧预写日志残留。
- 修法：检查点返回 `busy != 0` 时抛错并停止替换；旁路文件删除失败时抛错并停止替换；回滚移动前把 `safety` 从 `finally` 的清理范围移出，回滚成功后再删除，回滚失败时保留副本并在异常信息中给出路径；补“另一个连接持有读事务时恢复被拒绝且当前库仍可用”的真实 SQLite 用例。

### R4-B03 详情对话框在事件调度线程同步写浏览记录

- 位置：`src/main/java/com/campus/lowcarbon/ui/dialog/ItemDetailDialog.java:49`；`src/main/java/com/campus/lowcarbon/service/impl/SearchServiceImpl.java:106-114`；入口包括 `ItemActions.java:22`、`FavoritePanel.java:89`、`MyItemPanel.java:160`、`AdminItemPanel.java:109`。
- 现象：构造器在 Swing 事件调度线程直接调用 `recordView`，内部先 `itemDao.findById` 再 `itemViewDao.record`，两次数据库操作都没有走 `UiTask`。数据库被其他连接占用时，`busy_timeout` 最长 5 秒，详情窗口会在这段时间内打不开；如果抛出异常，构造器在 `buildUi` 之前中断，`Main` 的默认未捕获异常处理器只写日志，界面没有提示。
- 依据：S-B03 已修复的约定是“数据库与文件操作走 `UiTask`，事件调度线程只保留控件读写与参数校验”；FR-G-04 要求耗时操作有提示。同文件的 `loadImage`、`loadFavoriteState` 都已走 `UiTask`，本处是同类回归。
- 修法：把 `recordView` 放进现有的 `loadFavoriteState` 后台任务，或另起一个 `UiTask.runVoid`；浏览记录失败不应阻断详情展示。补验证时至少检查详情打开不直接在事件调度线程执行数据库调用，或在真实数据库锁场景下确认界面不冻结、异常可见。

## 其他已确认问题

| 编号 | 位置 | 现象 | 判据/影响 | 级别 |
|---|---|---|---|---|
| R4-D01 | `RecommendPanel.java:33-37、71-80`；`SearchServiceImpl.java:106-114` | 浏览记录不发布 `DataChangeBus` 事件，推荐页只订阅 `ITEM`/`FLOW` 并在构造时加载；用户查看详情后切到“为你推荐”，看到的仍是旧结果，需要手动刷新。 | FR-REC-01 的浏览信号在界面上不即时生效；属于功能新鲜度问题。 | 主要 |
| R4-D02 | `AdminFrame.java:62、79、320-321`；`UiTask.java:39-48`；`MainFrame.java:379-387` | `UiTask.bindStatus` 在 `windowClosed` 移除状态标签，`AdminFrame` 被缓存后再次打开不会重新注册，忙碌文案不再显示；`WINDOW_OPENED` 对同一窗口实例只在首次显示时投递。`AdminFrame.refresh()` 实际刷新全部页签，`refreshCurrentTab()` 才只刷新当前页签。 | N2-17 的窗口复用修复引入的界面生命周期残留；不影响数据正确性。 | 次要 |
| R4-D03 | `DatabaseManager.java:24-26、92-96` | 恢复校验强制要求 9 张表；上一版本的 8 表备份会被拒绝，而启动建库可以自动补 `item_view`。 | 版本兼容与恢复范围需要产品确认；不是当前版本新库的缺陷。 | 次要 |
| R4-D04 | `src/test/java/com/campus/lowcarbon/service/RecommendServiceTest.java:113-129` | 只比较 3 次浏览与 1 次浏览，没有断言第 4 次及以上不再增加；删除 `RecommendServiceImpl.java:97` 的 `Math.min` 后现有用例仍会通过。五个详情入口是否都写入浏览记录也没有测试。 | NFR-T-01、AC-05；测试没有锁住“单物品浏览权重上限 3”的行为。 | 次要 |
| R4-D05 | `docs/代码重构说明.md:82`；`docs/界面美化进度.md:97`；`README.md:53`；`MainFrame.java:284`；`docs/UML一致性核对.md:5`；`docs/测试报告.md:5` | 文档仍写“八个 JDBC DAO”（实际 9 个）、把 61 条实体存取器统一写成 `EI_EXPOSE_REP`（实际 11 条 `EI_EXPOSE_REP` 与 50 条 `EI_EXPOSE_REP2`）、README 目录树只列冒烟测试、推荐页签副标题漏“浏览”、UML 核对结论未反映第 3 轮新增类；“仅 JRE 17 环境可完成”容易被读成只能使用 JRE 17。 | 交付文档与当前实现不一致；不影响运行。 | 次要 |
| R4-D06 | `docs/测试报告.md:92-95、112`；`docs/界面美化进度.md:59、99` | 第 3 轮证据只留下建库日志，没有保存 `ADMIN_LOGIN=OK` 的标准输出；本轮重新打包后 `dist` Jar 的 SHA-256 变为 `8d8df28cabbc64238e8730f313d1b97334beb143d37e02b94caa34be5ad033a5`，文档仍记录 `596494320798404abae0901f3e6d35ef17b92a9fffc4cd52760cf291beff6f28`。 | 证据链与产物哈希需要统一；本轮已把新的标准输出保存到 `.tmp/round4-run.txt` 与 `.tmp/round4-dist-run.txt`。 | 次要 |
| R4-D07 | `RecommendServiceImpl.java:39`；`util/Validator.java:58` | 入库只按 `[,，]` 切分标签，推荐按 `[,，、;；\s]+` 切分；单标签含空格、顿号或分号时，推荐会把它拆成多个标签，理由与入库语义不一致。 | 承接 N2-08；边界输入下匹配与解释会漂移。 | 建议 |

## 核实与深入检查

- **两轴来源**：Standards 轴与 Spec 轴各自使用独立上下文并行审查，均已完成并返回完整发现；主代理逐条读源码复核，合并重复项，保留来源与证据。Standards 轴确认恢复阻塞、事件调度线程回归、推荐刷新、旧备份兼容、管理后台复用残留与文档问题；Spec 轴另行确认卖方成交信号丢失，并复核实测数量、SQL、Jar 与 README。
- **卖方信号**：除源码路径外，用真实服务链路复现。`SellerSignalCheck` 走 `SchemaInitializer`、`AppContext`、发布、发起、接受、完成、推荐，结果 `SELLER_RESULT_SIZE=0`、`BUYER_RESULT_SIZE=1`，没有使用 mock 或预置业务假数据。
- **恢复失败路径**：主代理读 `restoreDatabase` 的 `try/catch/finally`，确认回滚移动失败时 `safety` 不会被置空，`finally` 仍会删除；确认 `Files.move(temp, dbFile)` 失败也不会回滚。另用两个真实 SQLite 连接验证检查点在活跃读事务下返回 `busy=1` 并保留 `-wal`。
- **事件调度线程**：读 `ItemDetailDialog` 与 `SearchServiceImpl.recordView`，确认 `findById` 与 upsert 均在构造器调用栈内；同文件其余数据库与图片读取都已走 `UiTask`。
- **本轮运行**：
  - 10:05–10:06 执行 `mvn -B -Dmaven.repo.local=/tmp/lowcarbon-m2 clean test`，14 个测试类、58 个用例，`Failures: 0, Errors: 0, Skipped: 0`，JaCoCo 门禁通过，`BUILD SUCCESS`。
  - 10:07 执行同参数 `package`，58 个用例再次全部通过，`BUILD SUCCESS`；`dist/lowcarbon-campus-1.0.0.jar` 为 14,898,678 字节，SHA-256 为 `8d8df28cabbc64238e8730f313d1b97334beb143d37e02b94caa34be5ad033a5`。
  - 10:08 用 Temurin JRE 17 从全新目录启动新 Jar，自动建库 118,784 字节，`ADMIN_LOGIN=OK`；标准输出保存在 `.tmp/round4-run.txt`。
  - 10:09 在 `dist` 副本目录内直接运行 Jar（等价双击），同样建库 118,784 字节并返回 `ADMIN_LOGIN=OK`；标准输出保存在 `.tmp/round4-dist-run.txt`。
- **静态核对**：`sql/schema.sql` 与 `dist/sql/schema.sql` 哈希一致；`README.md` 与 `dist/README.md` 哈希一致（`6b2434c761c4d4c7842c1d7074041bec0956b8df6273932d17340095b4332525`）；`dist` 只含 Jar、README、启动脚本与 SQL，没有运行数据。
- **未重跑的检查**：本轮未重新执行 SpotBugs `verify`；源码未改，沿用第 3 轮 68 条告警（1 高、67 中）的记录。覆盖率报告也未重新归档，文档中的 916/971 与 4308/4539 仍是第 3 轮数据。

## 待验证与人工决定

### 待验证

1. **Windows 文件锁下的恢复回滚**：在目标库被另一个进程或连接占用时，`Files.move` 的具体失败形态、旧库副本是否仍可读、恢复后旧预写日志是否回放。本轮验证的是 SQLite 检查点返回与源码路径，没有在 Windows 上实际制造回滚移动失败。
2. **界面真实点击走查**：详情打开是否卡顿、浏览后推荐页刷新、管理后台关闭再打开的状态栏与其余页签、恢复数据库两次确认与失败提示。Robot 截屏在该环境为黑屏，仍需人工或可用的图形会话。
3. **旧备份兼容范围**：课程验收是否要求恢复上一版本的 8 表备份；如果要求，需要加结构升级或明确声明版本限制。
4. **JUnit 并行隔离**：当前显式串行；开启并行后固定用户名、共享 `target/test-home` 与单例是否冲突仍未验证。
5. **修复后的 SpotBugs 与覆盖率**：修改推荐、恢复与详情对话框后需要重新跑 `verify` 与覆盖率门禁，确认没有新增告警或覆盖率下降。
6. **LAB 7/8 材料**：提交记录截图、次数统计、分工说明、PPT 与视频仍未见，属于小组交付材料，不在代码修复范围。

### 人工决定

| 编号 | 问题 | 影响与建议 |
|---|---|---|
| H18 | 三个阻塞是否在提交前全部修掉 | 建议全部修掉再提交。卖方信号影响推荐正确性，恢复路径影响数据安全，详情同步写库影响界面响应与异常可见性；三者都能在现有结构内小范围修复。 |
| H19 | 旧版本 8 表备份是否继续支持 | 若课程只使用当前版本生成的备份，可以在 README 写明“备份需由同一版本生成”；若要求跨版本恢复，需要在恢复后执行建库升级并补测试。 |
| H20 | 推荐页刷新方式 | 可以在 `recordView` 成功后发布 `VIEW` 事件，或让主界面在页签选中时刷新当前页；前者实时，后者改动更小。 |
| H21 | 管理后台复用还是重建 | 保留缓存时需要在每次显示（`componentShown`）重新注册状态标签并刷新全部页签；重建更简单，但会回到每次打开新建窗口的路径。 |
| H22 | 产物哈希与证据保存方式 | 当前构建每次都会改变 Jar 哈希。建议修完代码后只做一次最终构建，再统一更新文档哈希，并把 `ADMIN_LOGIN=OK` 的标准输出与命令一起留档；若要稳定哈希，需要另做可复现构建配置。 |

## 后续入口

- **修复顺序**：先修 R4-B01 卖方信号并补用例；再修 R4-B02 恢复失败路径（检查点 `busy`、旁路删除失败、回滚副本保留）并补真实 SQLite 并发用例；随后修 R4-B03 详情浏览记录走 `UiTask`；最后处理推荐页刷新、管理后台复用、旧备份兼容与文档/证据链。
- **回归测试建议**：新增卖方成交推荐断言；新增 10 次浏览与 3 次浏览得分相等的断言；新增“持有读事务时恢复被拒绝且当前库仍可用”的断言；新增恢复失败后旧库仍可打开的断言；为管理后台关闭再打开补界面或源码级检查。
- **打包验证**：修复后重新执行 `mvn -B -Dmaven.repo.local=/tmp/lowcarbon-m2 clean test`、同参数 `package` 与 JRE 17 首次启动；重新计算 Jar 哈希，更新 `docs/测试报告.md` 与 `docs/界面美化进度.md`，把 `.tmp/round4-*` 的新输出列入证据表或改指向最终构建的输出。
- **提交注意**：当前 `HEAD` 只有 `README.md` 初始提交；`src/`、`sql/`、`scripts/`、`docs/`、`code-review/`、`pom.xml` 与 `.gitignore` 都是未跟踪状态，`README.md` 有未提交修改，首次提交需要显式加入全部交付文件。`.gitignore` 第 2 行忽略 `dist/`，Jar 不会随普通 `git add` 进入仓库；如果课程要求仓库内含可运行 Jar，需要单独附包或显式加入，并在提交说明中写清。`docs/覆盖率报告`、`docs/静态分析报告` 与 `code-review/` 目前也未跟踪，提交前需要选择保留范围。
- **下一轮入口**：提供本报告与修复差异，按 R4 编号复验；只重查受变化影响的结论，原处置理由与适用前提仍有效时直接承接。下一轮由调用者启动，不自动重审；最终交付由人工确认放行。

## 计数

- **Standards 轴**：1 项阻塞（恢复回滚删除安全副本）、2 项主要（事件调度线程回归、推荐页不刷新）、2 项次要（旧备份不兼容、管理后台复用残留）、1 项建议（文档/文案）；另确认 `docs/代码重构说明.md` 的 DAO 数量错误。
- **Spec 轴**：2 项主要（卖方成交信号丢失、事件调度线程回归）、1 项次要（恢复失败路径）、1 项次要测试缺口（浏览权重上限）、2 项建议（README 测试目录、标签分隔符）；另列证据缺口与旧备份兼容待决定。
- 两轴不跨轴排名。合并去重后，本轮确认阻塞 3 项、主要 1 项、次要 5 项、建议 1 项；待验证 6 项、人工决定 5 项。最严重项是卖方成交信号丢失与恢复失败可能删除唯一旧库副本。

## 第 4 轮修复记录（2026-12-10）

按本轮报告的编号逐项处理，修改均在当前工作区完成，未提交、未推送。

| 编号 | 处置 | 证据 |
|---|---|---|
| R4-B01 卖方成交信号 | 已修复。`RecommendServiceImpl.collectProfile` 只对浏览与收藏按物品所有者过滤，成交来源不再过滤；卖方成交物品进入画像。新增卖方完整链路用例，断言同类候选被推荐且理由为「你成交过同类物品」。 | `RecommendServiceTest.sellerCompletedFlowContributesToRecommendation`；62 个用例全过。 |
| R4-B02 恢复失败路径 | 已修复。`checkpoint()` 读取 busy 列，非零抛出并中止替换；旁路文件删除失败直接抛出；`restoreDatabase` 在替换前把安全副本移出 `finally` 清理范围，替换失败与复检失败都尝试回滚，回滚失败保留副本并给出路径。新增真实 WAL 并发用例。 | `AdminServiceTest.restoreStopsWhenCheckpointCannotTruncate`；测试中 `busy=1`，恢复被拒且当前库仍可查询。 |
| R4-B03 详情同步写浏览 | 已修复。`ItemDetailDialog.recordView` 移入 `UiTask`，事件调度线程不再执行数据库写入。 | 源码复核；`mvn clean test` 通过。 |
| R4-D01 推荐页不刷新 | 已修复。`DataChangeBus.Topic` 增加 `VIEW`，`SearchServiceImpl.recordView` 写成功后发布，`RecommendPanel` 订阅 `ITEM`、`VIEW`、`FLOW`。 | `SearchServiceTest.recordingViewPublishesViewTopic`。 |
| R4-D02 管理后台复用残留 | 已修复。`UiTask.bindStatus` 改为在 `componentShown` 时重新注册状态标签，并保存 `currentStatus`，`dispose` 后重新显示不会丢失忙碌文案；`AdminFrame.refresh()` 刷新全部页签；`MainFrame.openAdmin()` 对复用窗口先显示再刷新。 | `ComponentShownCheck` 验证 `dispose` 后重新显示再次触发；五个详情入口已真实点击。 |
| R4-D03 旧版本 8 表备份 | 已修复。`SchemaInitializer.upgrade(Path)` 对备份临时文件执行当前 `schema.sql`，补建 `item_view` 并保留已有数据；`restoreDatabase` 先按 8 张核心表校验旧备份，升级后按 9 张表复检。 | `AdminServiceTest.restoreUpgradesLegacyBackupWithoutItemView`；`README.md` 与 `docs/代码重构说明.md` 已同步。 |
| R4-D04 浏览权重上限测试 | 已修复测试缺口。新增 10 次浏览与 3 次浏览得分相等的断言，删除 `Math.min` 后该用例会失败。五个详情入口已真实点击，`item_view` 写入与入口一一对应。 | `RecommendServiceTest.viewWeightCapsAtThreePerItem`，断言得分为 9；走查记录见 `C:\ZYS\Workspace\.tmp\ui-walk-entries-20261210.txt`。 |
| R4-D05 文档与文案 | 已修复。README 测试目录改为 14 个测试类与 `TestSupport`，补充备份版本限制；DAO 数量改为九个；推荐页签副标题补「浏览」；UML 核对结论改为第 2 轮基线并列出第 3 轮差距；测试报告措辞与计数同步。 | `README.md`、`docs/代码重构说明.md`、`docs/界面美化进度.md`、`docs/UML一致性核对.md`、`docs/测试报告.md`、`MainFrame.java:284`。 |
| R4-D06 证据与哈希 | 已修复。最终构建后统一记录 Jar 哈希；JRE 17 两次启动的标准输出保存到 `.tmp/round5-run.txt` 与 `.tmp/round5-dist-run.txt`。 | 见下方复验结果。 |
| R4-D07 标签切分 | 已修复。`Validator.splitTags` 作为唯一分隔入口，`RecommendServiceImpl` 复用并转小写；新增顿号、分号、空格切分断言。 | `ValidatorTest`、`RecommendServiceTest`。 |

复验结果：

- 2026-12-10 10:36 `mvn -B -Dmaven.repo.local=/tmp/lowcarbon-m2 clean test`：14 个测试类、62 个用例，`Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`；JaCoCo 门禁通过，行覆盖 927/994（93.26%），指令 4311/4573（94.27%），最低单类 `UserServiceImpl` 5/6（83.33%）。
- 2026-12-10 10:40 同参数 `package`：62 个用例再次全过，`BUILD SUCCESS`；`dist/lowcarbon-campus-1.0.0.jar` 为 14,899,674 字节，SHA-256 为 `62f5ea9b27cbfed87b9ee32b47e246ea3f4072aca8708dc7ceee90ccc1407d4a`。
- 2026-12-10 10:42 JDK 21 下执行 `spotbugs:spotbugs`：分析 6857 行、138 个类，68 条告警（1 高、67 中），类型分布与第 3 轮一致；报告归档到 `docs/静态分析报告/spotbugs.html`。
- 2026-12-10 10:43 用 Temurin JRE 17 从全新目录启动最终 Jar：自动建库 118,784 字节，`ADMIN_LOGIN=OK`。同一分钟在 `dist` 副本目录内直接启动：同样建库并返回 `ADMIN_LOGIN=OK`。
- 资源一致性：`README.md` 与 `dist/README.md` 的 SHA-256 同为 `d974f53326bb12e8fa4829b9b0ab2499749f3729d6635436522bfd0eae578de1`；`sql/schema.sql` 与 `dist/sql/schema.sql` 同为 `c66e66a48d427257a4275baff49a239e6ad8506deae97d4795865a8fb4db4462`。

第 5 轮收尾复验（2026-12-10）：

- R4-D03 已关闭：8 表旧备份先按核心表校验，再由 `SchemaInitializer.upgrade` 补建 `item_view`，随后按 9 张表复检；新增用例通过。
- Windows 文件锁已实测：数据库设为只读后恢复被拒绝，保留 1 份旧库安全副本，原库仍可查询；解除只读后恢复成功；输出在 `.tmp/restore-lock-check-20261210.txt`。
- 五个详情入口已真实点击：物品市场、我的物品、我的收藏、为你推荐与管理员后台物品监管均写入 `item_view`；记录在 `.tmp/ui-walk-entries-20261210.txt`。
- JUnit 并行隔离已评估：用例共用同一个 SQLite 文件与应用单例，依赖固定用户名、全库计数与恢复时替换文件，保留串行执行，原因写入 `src/test/resources/junit-platform.properties`。
- 仍未关闭：管理后台关闭再打开的状态栏与页签刷新、恢复数据库两次确认与失败提示，仍需人工界面点击；LAB 7/8 材料不在代码修复范围。

复验结果（第 5 轮最终构建）：

- 2026-12-10 11:17 `mvn -B -Dmaven.repo.local=/tmp/lowcarbon-m2 clean test`：14 个测试类、63 个用例，`Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`；JaCoCo 门禁通过，行覆盖 928/995（93.27%），指令 4313/4575（94.27%），最低单类 `UserServiceImpl` 5/6（83.33%）。
- 2026-12-10 11:19 同参数 `package`：63 个用例再次全过，`BUILD SUCCESS`；`dist/lowcarbon-campus-1.0.0.jar` 为 14,900,923 字节，SHA-256 为 `e5f208a6727be8aeffabfaab14e97dc7afd656d1ec8d8cfb65d808c941c46e29`。
- 2026-12-10 11:21 JDK 21 下执行 `spotbugs:spotbugs`：分析 6886 行、139 个类，68 条告警（1 高、67 中），类型分布与第 4 轮一致；报告归档到 `docs/静态分析报告/spotbugs.html`。
- 2026-12-10 11:20 用 Temurin JRE 17 从全新目录启动最终 Jar：自动建库 118,784 字节，`ADMIN_LOGIN=OK`；同一分钟在 `dist` 副本目录内直接启动，同样建库并返回 `ADMIN_LOGIN=OK`；输出在 `.tmp/round6-run.txt` 与 `.tmp/round6-dist-run.txt`。

结论：第 4 轮的 3 项阻塞与 R4-D01 至 R4-D07 均已修复并有回归用例、真实运行或界面点击证据；第 5 轮收尾复验完成，建议关闭本轮，剩余人工界面点击由交付前走查覆盖。
